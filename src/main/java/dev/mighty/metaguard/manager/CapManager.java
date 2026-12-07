package dev.mighty.metaguard.manager;

import dev.mighty.metaguard.config.CheckMode;
import dev.mighty.metaguard.config.ExcessAction;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.Perms;
import dev.mighty.metaguard.util.SchedulerUtil;
import dev.mighty.metaguard.util.Text;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts capped items (including inside bundles and shulker boxes) and removes extras.
 * All inventory work runs on the player's own thread (Folia-safe).
 */
public final class CapManager {

    /** Player inventory slots in removal order: storage, then hotbar, then armor, then offhand last. */
    private static final int[] REMOVAL_ORDER = buildRemovalOrder();
    private static final int MAX_DEPTH = 4;

    private final Settings settings;
    private final Messages messages;
    private final RuleCheck rules;
    private final Set<UUID> pending = ConcurrentHashMap.newKeySet();

    public CapManager(Settings settings, Messages messages, RuleCheck rules) {
        this.settings = settings;
        this.messages = messages;
        this.rules = rules;
    }

    private static int[] buildRemovalOrder() {
        int[] order = new int[41];
        int i = 0;
        for (int slot = 35; slot >= 9; slot--) {
            order[i++] = slot;
        }
        for (int slot = 8; slot >= 0; slot--) {
            order[i++] = slot;
        }
        for (int slot = 36; slot <= 39; slot++) {
            order[i++] = slot;
        }
        order[i] = 40;
        return order;
    }

    public boolean isExempt(Player player) {
        return !settings.capsEnabled() || rules.exempt(player, Perms.Category.CAPS);
    }

    /** True in STRICT mode (check on every inventory change). False in ON_HIT mode. */
    public boolean strict() {
        return settings.capCheckMode() == CheckMode.STRICT;
    }

    // =====================================================================
    // Counting
    // =====================================================================

    /** How many of this material the player carries (inventory, armor, offhand, cursor, containers). */
    public int count(Player player, Material material) {
        int total = 0;
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot <= 40; slot++) {
            total += countIn(inventory.getItem(slot), material, 0);
        }
        total += countIn(player.getItemOnCursor(), material, 0);
        return total;
    }

    /** How many of this material are in a stack, counting bundle/shulker contents if enabled. */
    public int countIn(ItemStack stack, Material material, int depth) {
        if (stack == null || stack.getType().isAir() || depth > MAX_DEPTH) {
            return 0;
        }
        int total = stack.getType() == material ? stack.getAmount() : 0;
        if (!stack.hasItemMeta()) {
            return total;
        }
        ItemMeta meta = stack.getItemMeta();
        if (settings.countBundleContents() && meta instanceof BundleMeta bundle) {
            for (ItemStack inner : bundle.getItems()) {
                total += countIn(inner, material, depth + 1);
            }
        } else if (settings.countShulkerContents() && Tag.SHULKER_BOXES.isTagged(stack.getType())
                && meta instanceof BlockStateMeta stateMeta && stateMeta.hasBlockState()
                && stateMeta.getBlockState() instanceof ShulkerBox box) {
            for (ItemStack inner : box.getInventory().getContents()) {
                total += countIn(inner, material, depth + 1);
            }
        }
        return total;
    }

    // =====================================================================
    // Enforcement
    // =====================================================================

    /** Checks the player's inventory on the next tick (only one check queued at a time). */
    public void scheduleEnforce(Player player, Inventory returnTo) {
        if (settings.activeCaps().isEmpty()) {
            return;
        }
        UUID uuid = player.getUniqueId();
        if (!pending.add(uuid)) {
            return;
        }
        boolean scheduled = SchedulerUtil.runForEntityLater(player, 1L, () -> {
            pending.remove(uuid);
            if (player.isOnline()) {
                enforce(player, returnTo);
            }
        });
        if (!scheduled) {
            pending.remove(uuid);
        }
    }

    /** Removes items over each cap. Must run on the player's thread. */
    public void enforce(Player player, Inventory returnTo) {
        if (isExempt(player)) {
            return;
        }
        Map<Material, Integer> active = settings.activeCaps();
        for (Map.Entry<Material, Integer> entry : active.entrySet()) {
            Material material = entry.getKey();
            int limit = entry.getValue();
            int have = count(player, material);
            if (have <= limit) {
                continue;
            }
            List<ItemStack> removed = new ArrayList<>();
            int[] left = {have - limit};
            removeExcess(player, material, left, removed);
            if (!removed.isEmpty()) {
                deliver(player, material, limit, removed, returnTo);
            }
        }
    }

    private void removeExcess(Player player, Material material, int[] left, List<ItemStack> removed) {
        PlayerInventory inventory = player.getInventory();

        // 1) The item on the cursor (usually what was just grabbed).
        ItemStack cursor = player.getItemOnCursor();
        if (cursor.getType() == material) {
            player.setItemOnCursor(takeLoose(cursor, left, removed));
        }

        // 2) Loose stacks in the inventory.
        for (int slot : REMOVAL_ORDER) {
            if (left[0] <= 0) {
                return;
            }
            ItemStack stack = inventory.getItem(slot);
            if (stack != null && stack.getType() == material) {
                inventory.setItem(slot, takeLoose(stack, left, removed));
            }
        }

        // 3) Inside bundles / shulker boxes.
        for (int slot : REMOVAL_ORDER) {
            if (left[0] <= 0) {
                return;
            }
            ItemStack stack = inventory.getItem(slot);
            ItemStack changed = stripInside(stack, material, left, removed, 0);
            if (changed != stack) {
                inventory.setItem(slot, changed);
            }
        }
        if (left[0] > 0) {
            ItemStack cursorNow = player.getItemOnCursor();
            ItemStack changed = stripInside(cursorNow, material, left, removed, 0);
            if (changed != cursorNow) {
                player.setItemOnCursor(changed);
            }
        }
    }

    /** Takes up to left[0] from a loose stack. Returns what stays in the slot (null if empty). */
    private ItemStack takeLoose(ItemStack stack, int[] left, List<ItemStack> removed) {
        int take = Math.min(left[0], stack.getAmount());
        if (take <= 0) {
            return stack;
        }
        ItemStack taken = stack.clone();
        taken.setAmount(take);
        removed.add(taken);
        left[0] -= take;
        int remaining = stack.getAmount() - take;
        if (remaining <= 0) {
            return null;
        }
        ItemStack kept = stack.clone();
        kept.setAmount(remaining);
        return kept;
    }

    /**
     * Removes the material from inside a bundle or shulker box.
     * Returns a new stack if something changed, or the same instance if nothing did.
     */
    private ItemStack stripInside(ItemStack stack, Material material, int[] left, List<ItemStack> removed, int depth) {
        if (stack == null || stack.getType().isAir() || left[0] <= 0 || depth > MAX_DEPTH || !stack.hasItemMeta()) {
            return stack;
        }
        ItemMeta meta = stack.getItemMeta();
        int before = left[0];

        if (settings.countBundleContents() && meta instanceof BundleMeta bundle) {
            List<ItemStack> items = new ArrayList<>();
            for (ItemStack inner : bundle.getItems()) {
                items.add(inner == null ? null : inner.clone());
            }
            for (int i = items.size() - 1; i >= 0 && left[0] > 0; i--) {
                ItemStack inner = items.get(i);
                if (inner == null) {
                    continue;
                }
                ItemStack result = inner.getType() == material
                        ? takeLoose(inner, left, removed)
                        : stripInside(inner, material, left, removed, depth + 1);
                if (result == null) {
                    items.remove(i);
                } else {
                    items.set(i, result);
                }
            }
            if (left[0] == before) {
                return stack;
            }
            items.removeIf(java.util.Objects::isNull);
            bundle.setItems(items);
            ItemStack copy = stack.clone();
            copy.setItemMeta(bundle);
            return copy;
        }

        if (settings.countShulkerContents() && Tag.SHULKER_BOXES.isTagged(stack.getType())
                && meta instanceof BlockStateMeta stateMeta && stateMeta.hasBlockState()
                && stateMeta.getBlockState() instanceof ShulkerBox box) {
            Inventory boxInventory = box.getInventory();
            for (int i = boxInventory.getSize() - 1; i >= 0 && left[0] > 0; i--) {
                ItemStack inner = boxInventory.getItem(i);
                if (inner == null || inner.getType().isAir()) {
                    continue;
                }
                ItemStack result = inner.getType() == material
                        ? takeLoose(inner, left, removed)
                        : stripInside(inner, material, left, removed, depth + 1);
                if (result != inner) {
                    boxInventory.setItem(i, result);
                }
            }
            if (left[0] == before) {
                return stack;
            }
            stateMeta.setBlockState(box);
            ItemStack copy = stack.clone();
            copy.setItemMeta(stateMeta);
            return copy;
        }
        return stack;
    }

    /** Puts removed items back into an open container, then drops or deletes the rest. */
    private void deliver(Player player, Material material, int limit, List<ItemStack> removed, Inventory returnTo) {
        List<ItemStack> leftovers = removed;
        if (returnTo != null) {
            Map<Integer, ItemStack> notStored = returnTo.addItem(removed.toArray(new ItemStack[0]));
            leftovers = new ArrayList<>(notStored.values());
        }

        String key;
        if (leftovers.isEmpty()) {
            key = "cap-excess-returned";
        } else if (settings.excessAction() == ExcessAction.DROP) {
            Location location = player.getLocation();
            for (ItemStack stack : leftovers) {
                Item dropped = player.getWorld().dropItem(location, stack);
                dropped.setPickupDelay(40);
            }
            key = "cap-excess-dropped";
        } else {
            key = "cap-excess-deleted";
        }
        messages.sendThrottled(player, key, 1500L,
                Messages.item(Text.pretty(material)), Messages.value("limit", limit));
    }

    public void clear(UUID uuid) {
        pending.remove(uuid);
    }
}

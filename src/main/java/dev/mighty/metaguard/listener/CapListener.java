package dev.mighty.metaguard.listener;

import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.gui.Menu;
import dev.mighty.metaguard.manager.CapManager;
import dev.mighty.metaguard.util.Attackers;
import dev.mighty.metaguard.util.Text;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/** Enforces item caps on pickup, inventory clicks/drags, crafting and hand swaps. */
public final class CapListener implements Listener {

    private static final Sound PICKUP_SOUND = Sound.sound(
            net.kyori.adventure.key.Key.key("minecraft", "entity.item.pickup"), Sound.Source.PLAYER, 0.2f, 1.4f);

    private final Settings settings;
    private final Messages messages;
    private final CapManager caps;

    public CapListener(Settings settings, Messages messages, CapManager caps) {
        this.settings = settings;
        this.messages = messages;
        this.caps = caps;
    }

    // ---------------------------------------------------------------- pickup

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!caps.strict() || !(event.getEntity() instanceof Player player) || caps.isExempt(player)) {
            return;
        }
        Map<Material, Integer> active = settings.activeCaps();
        if (active.isEmpty()) {
            return;
        }
        Item itemEntity = event.getItem();
        ItemStack stack = itemEntity.getItemStack();
        Material type = stack.getType();

        Integer limit = active.get(type);
        if (limit != null) {
            int room = limit - caps.count(player, type);
            if (room <= 0) {
                event.setCancelled(true);
                notifyFull(player, type, limit);
                return;
            }
            if (stack.getAmount() > room) {
                // Pick up only what fits under the cap; leave the rest on the ground.
                event.setCancelled(true);
                ItemStack give = stack.clone();
                give.setAmount(room);
                int notAdded = 0;
                for (ItemStack left : player.getInventory().addItem(give).values()) {
                    notAdded += left.getAmount();
                }
                int added = room - notAdded;
                if (added > 0) {
                    ItemStack rest = stack.clone();
                    rest.setAmount(stack.getAmount() - added);
                    itemEntity.setItemStack(rest);
                    player.playSound(PICKUP_SOUND);
                }
                notifyFull(player, type, limit);
            }
            return;
        }

        // A bundle or shulker box that holds capped items.
        for (Map.Entry<Material, Integer> entry : active.entrySet()) {
            int inside = caps.countIn(stack, entry.getKey(), 0);
            if (inside > 0 && caps.count(player, entry.getKey()) + inside > entry.getValue()) {
                event.setCancelled(true);
                notifyFull(player, entry.getKey(), entry.getValue());
                return;
            }
        }
    }

    private void notifyFull(Player player, Material type, int limit) {
        messages.sendThrottled(player, "cap-full", 3000L,
                Messages.item(Text.pretty(type)), Messages.value("limit", limit));
    }

    // ---------------------------------------------------------------- crafting

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!caps.strict() || !(event.getWhoClicked() instanceof Player player) || caps.isExempt(player)) {
            return;
        }
        ItemStack result = event.getRecipe().getResult();
        Integer limit = settings.activeCaps().get(result.getType());
        if (limit == null) {
            return;
        }
        if (caps.count(player, result.getType()) + result.getAmount() > limit) {
            event.setCancelled(true);
            notifyFull(player, result.getType(), limit);
        }
    }

    // ---------------------------------------------------------------- inventory moves

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        schedule(event.getWhoClicked(), event.getInventory());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        schedule(event.getWhoClicked(), event.getInventory());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        schedule(event.getPlayer(), null);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        schedule(event.getPlayer(), null);
    }

    private void schedule(HumanEntity who, Inventory top) {
        if (caps.strict() && who instanceof Player player && !caps.isExempt(player)) {
            caps.scheduleEnforce(player, storageContainer(top));
        }
    }

    // ---------------------------------------------------------------- ON_HIT mode

    /** ON_HIT mode: extra capped items drop only when a player gets hit by another player. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPvpHit(EntityDamageByEntityEvent event) {
        if (caps.strict() || !(event.getEntity() instanceof Player victim) || caps.isExempt(victim)) {
            return;
        }
        Player attacker = Attackers.resolve(event.getDamager());
        if (attacker != null && !attacker.equals(victim)) {
            caps.enforce(victim, null);
        }
    }

    /** Only real storage containers get extra items back. Everything else: drop/delete. */
    private static Inventory storageContainer(Inventory top) {
        if (top == null || top.getHolder(false) instanceof Menu) {
            return null;
        }
        return switch (top.getType()) {
            case CHEST, BARREL, SHULKER_BOX, ENDER_CHEST, HOPPER, DISPENSER, DROPPER -> top;
            default -> null;
        };
    }
}

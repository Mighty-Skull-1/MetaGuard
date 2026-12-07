package dev.mighty.metaguard.listener;

import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.manager.BanManager;
import dev.mighty.metaguard.util.SchedulerUtil;
import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDispenseArmorEvent;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.inventory.SmithItemEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Blocks crafting, equipping and using banned items, plus crystal and anchor rules. */
public final class BanListener implements Listener {

    private final Messages messages;
    private final BanManager bans;

    public BanListener(Messages messages, BanManager bans) {
        this.messages = messages;
        this.bans = bans;
    }

    // =====================================================================
    // Crafting
    // =====================================================================

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        ItemStack result = event.getInventory().getResult();
        if (bans.isBannedItem(result) && anyViewerRestricted(event.getViewers())) {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        ItemStack result = event.getRecipe().getResult();
        if (event.getWhoClicked() instanceof Player player && bans.isBannedItem(result) && !bans.isExempt(player)) {
            event.setCancelled(true);
            bans.notifyBanned(player, result.getType());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareSmithing(PrepareSmithingEvent event) {
        if (bans.isBannedItem(event.getResult()) && anyViewerRestricted(event.getViewers())) {
            event.setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSmith(SmithItemEvent event) {
        ItemStack result = event.getInventory().getResult();
        if (event.getWhoClicked() instanceof Player player && bans.isBannedItem(result) && !bans.isExempt(player)) {
            event.setCancelled(true);
            bans.notifyBanned(player, result.getType());
        }
    }

    /** Auto-crafter blocks (no player involved): always blocked. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (bans.isBannedItem(event.getResult())) {
            event.setCancelled(true);
        }
    }

    private boolean anyViewerRestricted(List<HumanEntity> viewers) {
        for (HumanEntity viewer : viewers) {
            if (viewer instanceof Player player && !bans.isExempt(player)) {
                return true;
            }
        }
        return false;
    }

    // =====================================================================
    // Using
    // =====================================================================

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Action action = event.getAction();
        Block clicked = event.getClickedBlock();

        // Respawn anchors outside the Nether.
        if (action == Action.RIGHT_CLICK_BLOCK && clicked != null && clicked.getType() == Material.RESPAWN_ANCHOR
                && bans.anchorsBanned()
                && clicked.getWorld().getEnvironment() != World.Environment.NETHER
                && !bans.isExempt(player)) {
            event.setCancelled(true);
            messages.sendThrottled(player, "anchor-banned");
            return;
        }

        ItemStack item = event.getItem();
        if (item == null || event.useItemInHand() == Event.Result.DENY) {
            return;
        }

        // End crystals.
        if (item.getType() == Material.END_CRYSTAL && action == Action.RIGHT_CLICK_BLOCK
                && bans.crystalsBanned() && !bans.isDragonRespawnSpot(clicked) && !bans.isExempt(player)) {
            event.setUseItemInHand(Event.Result.DENY);
            messages.sendThrottled(player, "crystal-banned");
            return;
        }

        // Banned items (also stops right-click armor equipping and TNT minecart placing).
        if (bans.isBannedItem(item) && !bans.isExempt(player)) {
            event.setUseItemInHand(Event.Result.DENY);
            if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
                bans.notifyBanned(player, item.getType());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        if (bans.isBannedItem(event.getItem()) && !bans.isExempt(event.getPlayer())) {
            event.setCancelled(true);
            bans.notifyBanned(event.getPlayer(), event.getItem().getType());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(EntityPlaceEvent event) {
        Player player = event.getPlayer();
        if (player == null || bans.isExempt(player)) {
            return;
        }
        if (event.getEntity() instanceof EnderCrystal) {
            if (bans.crystalsBanned() && !bans.isDragonRespawnSpot(event.getBlock())) {
                event.setCancelled(true);
                messages.sendThrottled(player, "crystal-banned");
            }
        } else if (event.getEntity() instanceof ExplosiveMinecart && bans.isBannedItem(Material.TNT_MINECART)) {
            event.setCancelled(true);
            bans.notifyBanned(player, Material.TNT_MINECART);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        // Crystal explosions never hurt players while crystals are banned.
        if (event.getDamager() instanceof EnderCrystal) {
            if (bans.crystalsBanned() && event.getEntity() instanceof Player victim && !bans.isExempt(victim)) {
                event.setCancelled(true);
            }
            return;
        }
        // Hitting with a banned weapon/tool.
        if (event.getDamager() instanceof Player attacker) {
            ItemStack hand = attacker.getInventory().getItemInMainHand();
            if (bans.isBannedItem(hand) && !bans.isExempt(attacker)) {
                event.setCancelled(true);
                bans.notifyBanned(attacker, hand.getType());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player) || bans.isExempt(player)) {
            return;
        }
        ItemStack ammo = event.getConsumable();
        ItemStack bow = event.getBow();
        ItemStack banned = bans.isBannedItem(ammo) ? ammo : bans.isBannedItem(bow) ? bow : null;
        if (banned != null) {
            event.setCancelled(true);
            player.updateInventory(); // keep the client in sync (the arrow is not used up)
            bans.notifyBanned(player, banned.getType());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (bans.isBannedItem(hand) && !bans.isExempt(player)) {
            event.setCancelled(true);
            bans.notifyBanned(player, hand.getType());
        }
    }

    // =====================================================================
    // Equipping
    // =====================================================================

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArmorClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || bans.isExempt(player)) {
            return;
        }
        // Putting an item straight into an armor slot.
        if (event.getSlotType() == InventoryType.SlotType.ARMOR) {
            ItemStack incoming = event.getClick() == ClickType.NUMBER_KEY
                    ? player.getInventory().getItem(event.getHotbarButton())
                    : event.getCursor();
            if (bans.isBannedItem(incoming)) {
                event.setCancelled(true);
                bans.notifyBanned(player, incoming.getType());
            }
            return;
        }
        // Shift-clicking armor in the player's own inventory equips it.
        if (event.isShiftClick() && event.getInventory().getType() == InventoryType.CRAFTING) {
            ItemStack current = event.getCurrentItem();
            if (bans.isBannedItem(current) && isArmorSlot(current.getType().getEquipmentSlot())) {
                event.setCancelled(true);
                bans.notifyBanned(player, current.getType());
            }
        }
    }

    private static boolean isArmorSlot(EquipmentSlot slot) {
        return slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST
                || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDispenseArmor(BlockDispenseArmorEvent event) {
        if (event.getTargetEntity() instanceof Player player && bans.isBannedItem(event.getItem()) && !bans.isExempt(player)) {
            event.setCancelled(true);
        }
    }

    /** Catch-all: if banned armor ends up equipped any other way, take it off next tick. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onArmorChange(PlayerArmorChangeEvent event) {
        if (bans.isBannedItem(event.getNewItem())) {
            Player player = event.getPlayer();
            SchedulerUtil.runForEntityLater(player, 1L, () -> bans.stripBannedArmor(player));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        SchedulerUtil.runForEntityLater(player, 2L, () -> bans.stripBannedArmor(player));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        SchedulerUtil.runForEntityLater(player, 2L, () -> bans.stripBannedArmor(player));
    }
}

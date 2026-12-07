package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.util.Perms;
import dev.mighty.metaguard.util.SchedulerUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

/**
 * Protects every MetaGuard menu. Clicks in the menu are always cancelled.
 * Clicks in the player's own inventory are allowed (to pick an item onto the cursor),
 * except moves that could push items into the menu or pull items out of it.
 */
public final class MenuListener implements Listener {

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getInventory();
        if (!(top.getHolder(false) instanceof Menu menu)) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            event.setCancelled(true);
            return;
        }
        Inventory clicked = event.getClickedInventory();
        if (clicked != null && clicked.getHolder(false) == menu) {
            event.setCancelled(true);
            if (menu.adminOnly() && !player.hasPermission(Perms.ADMIN)) {
                SchedulerUtil.runForEntity(player, player::closeInventory);
                return;
            }
            menu.handleClick(event);
            return;
        }
        // Bottom inventory: block anything that could move items across.
        InventoryAction action = event.getAction();
        if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY
                || action == InventoryAction.COLLECT_TO_CURSOR
                || event.getClick() == ClickType.DOUBLE_CLICK) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getInventory();
        if (!(top.getHolder(false) instanceof Menu)) {
            return;
        }
        int topSize = top.getSize();
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < topSize) {
                event.setCancelled(true);
                return;
            }
        }
    }
}

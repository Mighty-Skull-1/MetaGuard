package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.util.ItemBuilder;
import dev.mighty.metaguard.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Comparator;
import java.util.List;

/** Custom banned items list. Click a slot with an item to add it; click a banned item to remove it. */
public final class CustomBansMenu extends PaginatedMenu<Material> {

    public CustomBansMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>MetaGuard <gray>» <dark_gray>Custom Bans");
    }

    @Override
    protected List<Material> entries() {
        return plugin.settings().customBans().stream().sorted(Comparator.comparing(Material::name)).toList();
    }

    @Override
    protected ItemStack render(Material material) {
        return new ItemBuilder(material)
                .name("<red>" + Text.pretty(material))
                .lore("<gray>This item can't be crafted,")
                .lore("<gray>equipped or used.")
                .blank()
                .lore("<yellow>Click to unban")
                .glow(true)
                .build();
    }

    @Override
    protected ItemStack emptyIcon() {
        return new ItemBuilder(Material.PAPER)
                .name("<gray>No custom bans yet")
                .lore("<gray>Pick up any item from your")
                .lore("<gray>inventory and click an empty slot.")
                .build();
    }

    @Override
    protected void onEntryClick(Material material, InventoryClickEvent event) {
        toggle(material);
    }

    @Override
    protected void onEmptyClick(InventoryClickEvent event) {
        ItemStack cursor = event.getCursor();
        if (cursor != null && !cursor.getType().isAir()) {
            toggle(cursor.getType());
        }
    }

    private void toggle(Material material) {
        boolean nowBanned = plugin.settings().toggleCustomBan(material);
        plugin.messages().send(viewer, nowBanned ? "gui-ban-added" : "gui-ban-removed",
                Messages.item(Text.pretty(material)));
        if (nowBanned) {
            playSuccess();
        }
        saveAndRefresh();
    }

    @Override
    protected Menu previousMenu() {
        return new BansMenu(plugin, viewer);
    }

    @Override
    protected void drawExtras() {
        set(51, new ItemBuilder(Material.HOPPER)
                .name("<green>Ban / unban an item")
                .lore("<gray>Pick up an item from your inventory")
                .lore("<gray>and click here, or hold it in your")
                .lore("<gray>main hand and click here.")
                .blank()
                .lore("<gray>Already banned? This unbans it.")
                .build(), e -> {
            ItemStack held = heldItem(e);
            if (held == null) {
                plugin.messages().send(viewer, "gui-hold-item");
                playError();
                return;
            }
            toggle(held.getType());
        });
    }
}

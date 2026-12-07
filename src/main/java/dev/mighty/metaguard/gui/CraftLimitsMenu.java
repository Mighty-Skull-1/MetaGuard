package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.ItemBuilder;
import dev.mighty.metaguard.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Editor for server-wide craft limits. */
public final class CraftLimitsMenu extends PaginatedMenu<Map.Entry<Material, Integer>> {

    public CraftLimitsMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>MetaGuard <gray>» <dark_gray>Craft Limits");
    }

    @Override
    protected List<Map.Entry<Material, Integer>> entries() {
        return new ArrayList<>(plugin.settings().globalCraftLimits().entrySet());
    }

    @Override
    protected ItemStack render(Map.Entry<Material, Integer> entry) {
        Material material = entry.getKey();
        int crafted = plugin.data().crafted(material);
        return new ItemBuilder(material)
                .name("<gold>" + Text.pretty(material))
                .lore("<gray>Server limit: <white>" + entry.getValue())
                .lore("<gray>Crafted so far: <white>" + crafted)
                .blank()
                .lore("<yellow>Left-click <gray>» +1")
                .lore("<yellow>Right-click <gray>» -1")
                .lore("<yellow>Shift + right-click <gray>» Reset crafted count")
                .lore("<red>Ctrl + Q <gray>» Remove limit")
                .glow(crafted >= entry.getValue())
                .build();
    }

    @Override
    protected ItemStack emptyIcon() {
        return new ItemBuilder(Material.PAPER)
                .name("<gray>No craft limits yet")
                .lore("<gray>Pick up an item from your inventory")
                .lore("<gray>and click an empty slot to add one.")
                .build();
    }

    @Override
    protected void onEntryClick(Map.Entry<Material, Integer> entry, InventoryClickEvent event) {
        Settings s = plugin.settings();
        Material material = entry.getKey();
        int limit = s.globalCraftLimit(material);
        ClickType click = event.getClick();
        if (click == ClickType.CONTROL_DROP) {
            s.setGlobalCraftLimit(material, -1);
        } else if (click == ClickType.SHIFT_RIGHT) {
            plugin.data().reset(material);
            playSuccess();
            redraw();
            return;
        } else if (click == ClickType.LEFT) {
            s.setGlobalCraftLimit(material, limit + 1);
        } else if (click == ClickType.RIGHT) {
            s.setGlobalCraftLimit(material, Math.max(0, limit - 1));
        } else {
            return;
        }
        saveAndRefresh();
    }

    @Override
    protected void onEmptyClick(InventoryClickEvent event) {
        ItemStack cursor = event.getCursor();
        if (cursor != null && !cursor.getType().isAir()) {
            add(cursor.getType());
        }
    }

    private void add(Material material) {
        Settings s = plugin.settings();
        if (s.globalCraftLimit(material) < 0) {
            s.setGlobalCraftLimit(material, 1);
            playSuccess();
            saveAndRefresh();
        }
    }

    @Override
    protected Menu previousMenu() {
        return new UtilitiesMenu(plugin, viewer);
    }

    @Override
    protected void drawExtras() {
        set(51, new ItemBuilder(Material.HOPPER)
                .name("<green>Add a craft limit")
                .lore("<gray>Pick up an item and click here,")
                .lore("<gray>or hold it in your main hand.")
                .build(), e -> {
            ItemStack held = heldItem(e);
            if (held == null) {
                plugin.messages().send(viewer, "gui-hold-item");
                playError();
                return;
            }
            add(held.getType());
        });
    }
}

package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.EnchantUtil;
import dev.mighty.metaguard.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Max level per enchantment. 0 = not allowed. */
public final class EnchantCapsMenu extends PaginatedMenu<Enchantment> {

    public EnchantCapsMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>MetaGuard <gray>» <dark_gray>Enchant Caps");
    }

    @Override
    protected List<Enchantment> entries() {
        return EnchantUtil.all();
    }

    @Override
    protected ItemStack render(Enchantment enchantment) {
        String key = EnchantUtil.keyOf(enchantment);
        int cap = plugin.settings().enchantCap(key);
        int vanillaMax = enchantment.getMaxLevel();
        String status;
        if (cap < 0) {
            status = "<gray>Max level: <green>No limit <dark_gray>(vanilla " + EnchantUtil.roman(vanillaMax) + ")";
        } else if (cap == 0) {
            status = "<gray>Max level: <red>0 (not allowed)";
        } else {
            status = "<gray>Max level: <white>" + EnchantUtil.roman(cap) + " <dark_gray>(vanilla " + EnchantUtil.roman(vanillaMax) + ")";
        }
        return new ItemBuilder(cap == 0 ? Material.BOOK : Material.ENCHANTED_BOOK)
                .name((cap == 0 ? "<red>" : cap > 0 ? "<yellow>" : "<aqua>") + EnchantUtil.pretty(enchantment))
                .lore("<dark_gray>" + key)
                .lore(status)
                .blank()
                .lore("<yellow>Left-click <gray>» +1")
                .lore("<yellow>Right-click <gray>» -1")
                .lore("<yellow>Shift-click <gray>» Set to 0 (ban)")
                .lore("<yellow>Q <gray>» No limit")
                .build();
    }

    @Override
    protected void onEntryClick(Enchantment enchantment, InventoryClickEvent event) {
        Settings s = plugin.settings();
        String key = EnchantUtil.keyOf(enchantment);
        int cap = s.enchantCap(key);
        int current = cap < 0 ? enchantment.getMaxLevel() : cap;
        ClickType click = event.getClick();
        if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
            s.setEnchantCap(key, -1);
        } else if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) {
            s.setEnchantCap(key, 0);
        } else if (click == ClickType.LEFT) {
            s.setEnchantCap(key, Math.min(Settings.MAX_ENCHANT_LEVEL, current + 1));
        } else if (click == ClickType.RIGHT) {
            s.setEnchantCap(key, Math.max(0, current - 1));
        } else {
            return;
        }
        if (!s.enchantCapsEnabled()) {
            s.setEnchantCapsEnabled(true);
        }
        saveAndRefresh();
    }

    @Override
    protected Menu previousMenu() {
        return new EnchantDamageMenu(plugin, viewer);
    }

    @Override
    protected void drawExtras() {
        Settings s = plugin.settings();
        set(47, new ItemBuilder(s.enchantCapsEnabled() ? Material.LIME_DYE : Material.GRAY_DYE)
                .name("<yellow>Enchant caps: " + state(s.enchantCapsEnabled()))
                .lore("<gray>Turn every enchant cap on or off.")
                .blank()
                .lore("<yellow>Click to toggle")
                .build(), e -> {
            s.setEnchantCapsEnabled(!s.enchantCapsEnabled());
            saveAndRefresh();
        });
    }
}

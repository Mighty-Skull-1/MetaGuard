package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.ItemBuilder;
import dev.mighty.metaguard.util.MaterialUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

/** Enchantment level caps and mace / explosion damage caps. */
public final class EnchantDamageMenu extends Menu {

    public EnchantDamageMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, 5, "<dark_gray>MetaGuard <gray>» <dark_gray>Enchant & Damage");
    }

    @Override
    protected void draw() {
        border();
        Settings s = plugin.settings();

        set(10, new ItemBuilder(Material.ENCHANTING_TABLE)
                .name("<light_purple>Enchant caps: " + state(s.enchantCapsEnabled()))
                .lore("<gray>Lowers enchantments above the max")
                .lore("<gray>level (or removes them if max is 0).")
                .blank()
                .lore("<yellow>Click to toggle")
                .glow(s.enchantCapsEnabled())
                .build(), e -> {
            s.setEnchantCapsEnabled(!s.enchantCapsEnabled());
            saveAndRefresh();
        });

        set(11, new ItemBuilder(Material.ENCHANTED_BOOK)
                .name("<light_purple>Edit enchant caps")
                .lore("<gray>Caps set: <white>" + s.enchantCaps().size())
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> new EnchantCapsMenu(plugin, viewer).open());

        Material maceIcon = MaterialUtil.resolveOr("MACE", Material.IRON_AXE);
        set(13, new ItemBuilder(maceIcon)
                .name("<red>Mace damage cap: " + state(s.maceCapEnabled()))
                .lore("<gray>Most damage one mace hit can do.")
                .lore("<gray>Nerfs the mace without banning it.")
                .blank()
                .lore("<yellow>Click to toggle")
                .glow(s.maceCapEnabled())
                .build(), e -> {
            s.setMaceCapEnabled(!s.maceCapEnabled());
            saveAndRefresh();
        });
        set(14, damageValue("Mace max damage", s.maceCap()), e -> {
            double step = damageStep(e);
            if (step != 0) {
                s.setMaceCap(s.maceCap() + step);
                saveAndRefresh();
            }
        });

        set(15, new ItemBuilder(Material.TNT)
                .name("<red>Explosion damage cap: " + state(s.explosionCapEnabled()))
                .lore("<gray>Most damage an End Crystal, Respawn")
                .lore("<gray>Anchor or TNT Minecart can do to a player.")
                .blank()
                .lore("<yellow>Click to toggle")
                .glow(s.explosionCapEnabled())
                .build(), e -> {
            s.setExplosionCapEnabled(!s.explosionCapEnabled());
            saveAndRefresh();
        });
        set(16, damageValue("Explosion max damage", s.explosionCap()), e -> {
            double step = damageStep(e);
            if (step != 0) {
                s.setExplosionCap(s.explosionCap() + step);
                saveAndRefresh();
            }
        });

        backButton(36, () -> new MainMenu(plugin, viewer));
        closeButton(40);
    }

    private static org.bukkit.inventory.ItemStack damageValue(String name, double value) {
        return new ItemBuilder(Material.CLOCK)
                .name("<yellow>" + name + ": <white>" + value)
                .lore("<gray>In half-hearts. 20.0 = full health.")
                .lore("<gray>That is <white>" + (value / 2.0) + " hearts<gray>.")
                .blank()
                .lore("<yellow>Left-click <gray>» +0.5")
                .lore("<yellow>Right-click <gray>» -0.5")
                .lore("<yellow>Shift-click <gray>» +2 / -2")
                .build();
    }

    private static double damageStep(InventoryClickEvent event) {
        return switch (event.getClick()) {
            case LEFT -> 0.5;
            case RIGHT -> -0.5;
            case SHIFT_LEFT -> 2.0;
            case SHIFT_RIGHT -> -2.0;
            default -> 0;
        };
    }
}

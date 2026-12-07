package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.CheckMode;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** SMP utilities: check mode, invisible kills, villager restock, explosion-proof items, global craft limits. */
public final class UtilitiesMenu extends Menu {

    public UtilitiesMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, 5, "<dark_gray>MetaGuard <gray>» <dark_gray>SMP Utilities");
    }

    @Override
    protected void draw() {
        border();
        Settings s = plugin.settings();

        boolean strict = s.capCheckMode() == CheckMode.STRICT;
        set(10, new ItemBuilder(strict ? Material.COMPARATOR : Material.IRON_SWORD)
                .name("<yellow>Item cap check mode: <white>" + s.capCheckMode().name())
                .lore("<gray>STRICT: checks on pickup, inventory")
                .lore("<gray>clicks, crafting and hand swaps.")
                .lore("<gray>ON_HIT: only drops extra items when")
                .lore("<gray>hit by another player.")
                .blank()
                .lore("<yellow>Click to switch")
                .build(), e -> {
            s.setCapCheckMode(s.capCheckMode().next());
            saveAndRefresh();
        });

        set(11, toggle(Material.FERMENTED_SPIDER_EYE, "Invisible kills", s.invisibleKills(),
                "Hides the killer's name in the death", "message if they were invisible."), e -> {
            s.setInvisibleKills(!s.invisibleKills());
            saveAndRefresh();
        });

        set(12, toggle(Material.EMERALD, "Instant villager restock", s.villagerRestock(),
                "Villagers restock every trade when", "opened, with no price increases."), e -> {
            s.setVillagerRestock(!s.villagerRestock());
            saveAndRefresh();
        });

        set(13, toggle(Material.OBSIDIAN, "Explosion-proof items", s.explosionProofItems(),
                "Dropped items can't be destroyed", "by crystals, TNT or anchors."), e -> {
            s.setExplosionProofItems(!s.explosionProofItems());
            saveAndRefresh();
        });

        set(15, toggle(Material.CRAFTING_TABLE, "Global craft limits", s.globalCraftLimitsEnabled(),
                "Server-wide limit on how many of an", "item can ever be crafted (e.g. 1 Mace)."), e -> {
            s.setGlobalCraftLimitsEnabled(!s.globalCraftLimitsEnabled());
            saveAndRefresh();
        });

        set(16, new ItemBuilder(Material.BOOKSHELF)
                .name("<gold>Edit global craft limits")
                .lore("<gray>Limits set: <white>" + s.globalCraftLimits().size())
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> new CraftLimitsMenu(plugin, viewer).open());

        backButton(36, () -> new MainMenu(plugin, viewer));
        closeButton(40);
    }

    private static org.bukkit.inventory.ItemStack toggle(Material icon, String name, boolean on, String line1, String line2) {
        return new ItemBuilder(icon)
                .name("<yellow>" + name + ": " + state(on))
                .lore("<gray>" + line1)
                .lore("<gray>" + line2)
                .blank()
                .lore("<yellow>Click to toggle")
                .glow(on)
                .build();
    }
}

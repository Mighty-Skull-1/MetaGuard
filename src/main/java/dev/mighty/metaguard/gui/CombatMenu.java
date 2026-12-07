package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Combat tagger settings and in-combat rules. */
public final class CombatMenu extends Menu {

    public CombatMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, 5, "<dark_gray>MetaGuard <gray>» <dark_gray>Combat");
    }

    @Override
    protected void draw() {
        border();
        Settings s = plugin.settings();

        set(10, new ItemBuilder(Material.IRON_SWORD)
                .name("<red>Combat tagger: " + state(s.combatEnabled()))
                .lore("<gray>Tags players who hit or get hit")
                .lore("<gray>by another player.")
                .blank()
                .lore("<yellow>Click to toggle")
                .glow(s.combatEnabled())
                .build(), e -> {
            s.setCombatEnabled(!s.combatEnabled());
            saveAndRefresh();
        });

        set(11, new ItemBuilder(Material.CLOCK)
                .name("<yellow>Tag duration: <white>" + s.combatSeconds() + "s")
                .lore("<gray>How long a combat tag lasts.")
                .blank()
                .lore("<yellow>Left-click <gray>» +1s")
                .lore("<yellow>Right-click <gray>» -1s")
                .lore("<yellow>Shift-click <gray>» +5s / -5s")
                .build(), e -> {
            int step = step(e);
            if (step != 0) {
                s.setCombatSeconds(s.combatSeconds() + step);
                saveAndRefresh();
            }
        });

        set(12, new ItemBuilder(Material.OAK_SIGN)
                .name("<yellow>Timer display: <white>" + s.combatDisplay().name())
                .lore("<gray>ACTIONBAR, BOSSBAR or NONE.")
                .blank()
                .lore("<yellow>Click to switch")
                .build(), e -> {
            s.setCombatDisplay(s.combatDisplay().next());
            saveAndRefresh();
        });

        set(14, rule(Material.ELYTRA, "Elytra gliding", s.combatBlockElytra(),
                "<gray>Stops gliding while in combat."), e -> {
            s.setCombatBlockElytra(!s.combatBlockElytra());
            saveAndRefresh();
        });

        set(15, rule(Material.FIREWORK_ROCKET, "Firework boosting", s.combatBlockFireworks(),
                "<gray>Stops rocket boosts while in combat."), e -> {
            s.setCombatBlockFireworks(!s.combatBlockFireworks());
            saveAndRefresh();
        });

        set(16, rule(Material.TRIDENT, "Riptide", s.combatBlockRiptide(),
                "<gray>Stops riptide tridents while in combat."), e -> {
            s.setCombatBlockRiptide(!s.combatBlockRiptide());
            saveAndRefresh();
        });

        backButton(36, () -> new MainMenu(plugin, viewer));
        closeButton(40);
    }

    private static org.bukkit.inventory.ItemStack rule(Material icon, String name, boolean blocked, String info) {
        return new ItemBuilder(icon)
                .name((blocked ? "<red>" : "<green>") + name + " in combat")
                .lore(blocked ? "<gray>Status: <red><bold>DISABLED IN COMBAT" : "<gray>Status: <green><bold>ALLOWED")
                .lore(info)
                .blank()
                .lore("<yellow>Click to toggle")
                .glow(blocked)
                .build();
    }
}

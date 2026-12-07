package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.CooldownType;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.ItemBuilder;
import dev.mighty.metaguard.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

/** Item cooldown editor. */
public final class CooldownsMenu extends Menu {

    private static final int[] SLOTS = {10, 11, 12, 14, 15, 16};

    public CooldownsMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, 5, "<dark_gray>MetaGuard <gray>» <dark_gray>Cooldowns");
    }

    @Override
    protected void draw() {
        border();
        Settings s = plugin.settings();

        CooldownType[] types = CooldownType.values();
        for (int i = 0; i < types.length && i < SLOTS.length; i++) {
            CooldownType type = types[i];
            int seconds = s.cooldown(type);
            ItemBuilder icon = new ItemBuilder(type.icon())
                    .name("<aqua>" + type.displayName())
                    .lore(seconds > 0 ? "<gray>Cooldown: <white>" + Text.seconds(seconds) : "<gray>Cooldown: <dark_gray>Off")
                    .blank()
                    .lore(extraInfo(type))
                    .lore("<yellow>Left-click <gray>» +1s")
                    .lore("<yellow>Right-click <gray>» -1s")
                    .lore("<yellow>Shift-click <gray>» +5s / -5s")
                    .lore("<yellow>Q <gray>» Turn off")
                    .glow(seconds > 0);
            if (type.material() == null) {
                icon.lore("<red>Not available on this server version.");
            }
            set(SLOTS[i], icon.build(), e -> {
                if (e.getClick() == ClickType.DROP || e.getClick() == ClickType.CONTROL_DROP) {
                    s.setCooldown(type, 0);
                } else {
                    int step = step(e);
                    if (step == 0) {
                        return;
                    }
                    s.setCooldown(type, s.cooldown(type) + step);
                }
                saveAndRefresh();
            });
        }

        set(22, new ItemBuilder(Material.NAME_TAG)
                .name("<yellow>Action bar countdown: " + state(s.cooldownActionBar()))
                .lore("<gray>Shows active cooldowns above")
                .lore("<gray>the hotbar.")
                .blank()
                .lore("<yellow>Click to toggle")
                .build(), e -> {
            s.setCooldownActionBar(!s.cooldownActionBar());
            saveAndRefresh();
        });

        backButton(36, () -> new MainMenu(plugin, viewer));
        closeButton(40);
    }

    private static String extraInfo(CooldownType type) {
        return switch (type) {
            case TOTEM -> "<gray>A totem on cooldown won't save you.";
            case MACE_SMASH -> "<gray>Blocks smash attacks while waiting.";
            case RIPTIDE -> "<gray>Also pauses normal trident throws.";
            default -> "<gray>Can't be used again until it ends.";
        };
    }
}

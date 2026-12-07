package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.preset.Preset;
import dev.mighty.metaguard.util.ItemBuilder;
import dev.mighty.metaguard.util.MaterialUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** "Are you sure?" screen before a preset is applied. */
public final class ConfirmMenu extends Menu {

    private final Preset preset;

    public ConfirmMenu(MetaGuard plugin, Player viewer, Preset preset) {
        super(plugin, viewer, 3, "<dark_gray>Apply <dark_purple>" + preset.displayName() + "<dark_gray>?");
        this.preset = preset;
    }

    @Override
    protected void draw() {
        border();

        set(11, new ItemBuilder(Material.LIME_CONCRETE)
                .name("<green><bold>Confirm")
                .lore("<gray>Apply <white>" + preset.displayName())
                .lore("<gray>and save it to config.yml.")
                .build(), e -> {
            plugin.presets().apply(preset);
            plugin.messages().send(viewer, "preset-applied", Messages.value("preset", preset.displayName()));
            playSuccess();
            new MainMenu(plugin, viewer).open();
        });

        set(13, new ItemBuilder(MaterialUtil.resolveOr(preset.iconName(), Material.PAPER))
                .name("<light_purple>" + preset.displayName())
                .lore(preset.summary())
                .build());

        set(15, new ItemBuilder(Material.RED_CONCRETE)
                .name("<red><bold>Cancel")
                .lore("<gray>Go back without changing anything.")
                .build(), e -> new PresetsMenu(plugin, viewer).open());
    }
}

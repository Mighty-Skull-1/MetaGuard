package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.preset.Preset;
import dev.mighty.metaguard.util.ItemBuilder;
import dev.mighty.metaguard.util.MaterialUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** One-click SMP presets. Each one asks for confirmation first. */
public final class PresetsMenu extends Menu {

    private static final int[] SLOTS = {19, 21, 23, 25};

    public PresetsMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, 5, "<dark_gray>MetaGuard <gray>» <dark_gray>Presets");
    }

    @Override
    protected void draw() {
        border();

        set(4, new ItemBuilder(Material.KNOWLEDGE_BOOK)
                .name("<light_purple>SMP Presets")
                .lore("<gray>A preset replaces your caps, bans,")
                .lore("<gray>cooldowns and combat rules.")
                .lore("<gray>Disabled worlds are kept.")
                .build());

        Preset[] presets = Preset.values();
        for (int i = 0; i < presets.length && i < SLOTS.length; i++) {
            Preset preset = presets[i];
            ItemBuilder icon = new ItemBuilder(MaterialUtil.resolveOr(preset.iconName(), Material.PAPER))
                    .name((preset == Preset.VANILLA ? "<green>" : "<light_purple>") + preset.displayName())
                    .lore(preset.summary())
                    .blank()
                    .lore("<yellow>Click to apply <gray>(asks to confirm)");
            set(SLOTS[i], icon.build(), e -> new ConfirmMenu(plugin, viewer, preset).open());
        }

        backButton(36, () -> new MainMenu(plugin, viewer));
        closeButton(40);
    }
}

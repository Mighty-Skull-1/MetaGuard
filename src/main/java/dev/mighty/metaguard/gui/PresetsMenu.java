package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.preset.Preset;
import dev.mighty.metaguard.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Built-in and custom presets.
 * Left-click: kit preview (with Apply button). Shift + left-click: apply straight away.
 */
public final class PresetsMenu extends PaginatedMenu<Preset> {

    public PresetsMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>MetaGuard <gray>» <dark_gray>Presets");
    }

    @Override
    protected List<Preset> entries() {
        List<Preset> list = new ArrayList<>(plugin.presets().builtIns());
        list.addAll(plugin.presets().customs());
        return list;
    }

    @Override
    protected ItemStack render(Preset preset) {
        boolean active = preset.key().equals(plugin.settings().activePreset());
        ItemBuilder builder = new ItemBuilder(preset.icon())
                .name((active ? "<green>" : "<light_purple>") + preset.displayName()
                        + (active ? " <dark_green>(active)" : ""))
                .lore("<dark_gray>/mg preset " + preset.key())
                .lore(preset.summary())
                .blank()
                .lore("<yellow>Left-click <gray>» Preview kit")
                .lore("<yellow>Shift + left-click <gray>» Apply now");
        if (!preset.builtIn()) {
            builder.lore("<red>Ctrl + Q <gray>» Delete this custom preset");
        }
        return builder.glow(active).build();
    }

    @Override
    protected void onEntryClick(Preset preset, InventoryClickEvent event) {
        ClickType click = event.getClick();
        if (click == ClickType.SHIFT_LEFT) {
            plugin.presets().apply(preset);
            plugin.messages().send(viewer, "preset-applied", Messages.value("preset", preset.displayName()));
            playSuccess();
            redraw();
        } else if (click == ClickType.CONTROL_DROP && !preset.builtIn()) {
            if (plugin.presets().deleteCustom(preset.key())) {
                plugin.messages().send(viewer, "preset-deleted", Messages.value("name", preset.key()));
            }
            redraw();
        } else if (click == ClickType.LEFT || click == ClickType.RIGHT) {
            KitPreviewMenu.forPreset(plugin, viewer, preset, () -> new PresetsMenu(plugin, viewer)).open();
        }
    }

    @Override
    protected Menu previousMenu() {
        return new MainMenu(plugin, viewer);
    }

    @Override
    protected void drawExtras() {
        Settings s = plugin.settings();

        set(46, new ItemBuilder(Material.WRITABLE_BOOK)
                .name("<yellow>Save your own preset")
                .lore("<gray>Set up the rules you want,")
                .lore("<gray>then type:")
                .lore("<white>/mg preset save <name>")
                .build());

        Preset vanilla = plugin.presets().vanilla();
        set(47, new ItemBuilder(vanilla.icon())
                .name("<green>Reset to Vanilla")
                .lore(vanilla.summary())
                .blank()
                .lore("<yellow>Click to reset <gray>(asks to confirm)")
                .build(), e -> new ConfirmMenu(plugin, viewer, "<dark_gray>Reset everything to vanilla?",
                new ItemBuilder(vanilla.icon()).name("<green>Reset to Vanilla").lore(vanilla.summary()).build(),
                "Clear every MetaGuard rule.",
                () -> {
                    plugin.presets().apply(vanilla);
                    plugin.messages().send(viewer, "preset-applied", Messages.value("preset", vanilla.displayName()));
                    new PresetsMenu(plugin, viewer).open();
                },
                () -> new PresetsMenu(plugin, viewer)).open());

        set(51, new ItemBuilder(Material.BELL)
                .name("<yellow>Announce preset changes: " + state(s.broadcastPresetSwitch()))
                .lore("<gray>Tell every player when the preset")
                .lore("<gray>changes, with a clickable /mg kit link.")
                .blank()
                .lore("<yellow>Click to toggle")
                .build(), e -> {
            s.setBroadcastPresetSwitch(!s.broadcastPresetSwitch());
            saveAndRefresh();
        });

        set(52, new ItemBuilder(Material.SPYGLASS)
                .name("<aqua>Preview the current rules")
                .lore("<gray>What players see with /mg kit.")
                .build(), e -> KitPreviewMenu.forActiveRules(plugin, viewer, () -> new PresetsMenu(plugin, viewer)).open());
    }
}

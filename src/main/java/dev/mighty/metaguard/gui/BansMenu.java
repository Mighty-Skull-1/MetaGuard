package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.BanType;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Item & mechanic ban toggles. */
public final class BansMenu extends Menu {

    private static final int[] TOGGLE_SLOTS = {10, 11, 12, 13, 14, 15};

    public BansMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, 5, "<dark_gray>MetaGuard <gray>» <dark_gray>Bans");
    }

    @Override
    protected void draw() {
        border();
        Settings s = plugin.settings();

        BanType[] types = BanType.values();
        for (int i = 0; i < types.length && i < TOGGLE_SLOTS.length; i++) {
            BanType type = types[i];
            boolean banned = s.isBanned(type);
            ItemBuilder icon = new ItemBuilder(type.icon())
                    .name((banned ? "<red>" : "<green>") + type.displayName())
                    .lore(banned ? "<gray>Status: <red><bold>BANNED" : "<gray>Status: <green><bold>ALLOWED")
                    .blank()
                    .lore(type.description())
                    .blank()
                    .lore("<yellow>Click to toggle")
                    .glow(banned);
            set(TOGGLE_SLOTS[i], icon.build(), e -> {
                s.setBanned(type, !s.isBanned(type));
                saveAndRefresh();
            });
        }

        set(16, new ItemBuilder(Material.CHEST)
                .name("<gold>Custom Banned Items")
                .lore("<gray>Ban any item you want.")
                .lore("<gray>Banned now: <white>" + s.customBans().size())
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> new CustomBansMenu(plugin, viewer).open());

        set(22, new ItemBuilder(Material.DRAGON_EGG)
                .name("<light_purple>Dragon respawn crystals: " + state(s.allowDragonRespawnCrystals()))
                .lore("<gray>When ON, end crystals can still be")
                .lore("<gray>placed on bedrock in The End, so")
                .lore("<gray>players can respawn the dragon.")
                .blank()
                .lore("<yellow>Click to toggle")
                .build(), e -> {
            s.setAllowDragonRespawnCrystals(!s.allowDragonRespawnCrystals());
            saveAndRefresh();
        });

        backButton(36, () -> new MainMenu(plugin, viewer));
        closeButton(40);
    }
}

package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** /metaguard main menu with the five sections. */
public final class MainMenu extends Menu {

    public MainMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, 5, "<dark_gray>MetaGuard <gray>» <dark_gray>Admin");
    }

    @Override
    protected void draw() {
        border();
        Settings s = plugin.settings();

        set(4, new ItemBuilder(Material.SHIELD)
                .name("<gradient:#ff5555:#ffaa00><bold>MetaGuard</bold></gradient>")
                .lore("<gray>SMP Item & PvP Meta Limiter")
                .lore("<gray>Version <white>" + plugin.getPluginMeta().getVersion())
                .blank()
                .lore("<gray>Every change saves to config.yml")
                .lore("<gray>straight away.")
                .build());

        set(19, new ItemBuilder(Material.TOTEM_OF_UNDYING)
                .name("<gold><bold>Item Caps")
                .lore("<gray>Limit how many of an item")
                .lore("<gray>a player can carry.")
                .blank()
                .lore("<gray>Status: " + state(s.capsEnabled()))
                .lore("<gray>Active caps: <white>" + s.activeCaps().size())
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> new CapsMenu(plugin, viewer).open());

        set(20, new ItemBuilder(Material.BARRIER)
                .name("<red><bold>Item & Mechanic Bans")
                .lore("<gray>Stop items from being crafted,")
                .lore("<gray>equipped or used.")
                .blank()
                .lore("<gray>Active bans: <white>" + s.activeBanCount())
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> new BansMenu(plugin, viewer).open());

        set(21, new ItemBuilder(Material.CLOCK)
                .name("<aqua><bold>Item Cooldowns")
                .lore("<gray>Add cooldowns to pearls, wind")
                .lore("<gray>charges, totems and more.")
                .blank()
                .lore("<gray>Active cooldowns: <white>" + s.activeCooldowns().size())
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> new CooldownsMenu(plugin, viewer).open());

        set(22, new ItemBuilder(Material.IRON_SWORD)
                .name("<red><bold>Combat Rules")
                .lore("<gray>Combat tagger and what players")
                .lore("<gray>can't do while in combat.")
                .blank()
                .lore("<gray>Combat tag: " + state(s.combatEnabled()))
                .lore("<gray>Duration: <white>" + s.combatSeconds() + "s")
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> new CombatMenu(plugin, viewer).open());

        set(25, new ItemBuilder(Material.KNOWLEDGE_BOOK)
                .name("<light_purple><bold>SMP Presets")
                .lore("<gray>9 ready-made SMP setups.")
                .lore("<gray>Preview the kit, then apply.")
                .blank()
                .lore("<gray>Active: <white>" + activeName())
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> new PresetsMenu(plugin, viewer).open());

        set(23, new ItemBuilder(Material.ENCHANTING_TABLE)
                .name("<light_purple><bold>Enchant & Damage Caps")
                .lore("<gray>Max enchant levels, mace damage")
                .lore("<gray>cap and explosion damage cap.")
                .blank()
                .lore("<gray>Enchant caps: " + state(s.enchantCapsEnabled()))
                .lore("<gray>Mace cap: " + state(s.maceCapEnabled()))
                .lore("<gray>Explosion cap: " + state(s.explosionCapEnabled()))
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> new EnchantDamageMenu(plugin, viewer).open());

        set(24, new ItemBuilder(Material.EMERALD)
                .name("<green><bold>SMP Utilities")
                .lore("<gray>Check mode, invisible kills, villager")
                .lore("<gray>restock, explosion-proof items and")
                .lore("<gray>server-wide craft limits.")
                .blank()
                .lore("<gray>Cap check mode: <white>" + s.capCheckMode().name())
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> new UtilitiesMenu(plugin, viewer).open());

        set(31, new ItemBuilder(Material.SPYGLASS)
                .name("<aqua><bold>Current Rules Overview")
                .lore("<gray>See all active rules and the")
                .lore("<gray>allowed gear on one screen.")
                .lore("<gray>Players see this with <white>/mg kit<gray>.")
                .blank()
                .lore("<yellow>Click to open")
                .build(), e -> KitPreviewMenu.forActiveRules(plugin, viewer, () -> new MainMenu(plugin, viewer)).open());

        set(36, new ItemBuilder(Material.COMPARATOR)
                .name("<yellow>Reload")
                .lore("<gray>Reload config.yml, messages.yml")
                .lore("<gray>and presets.yml from disk.")
                .build(), e -> {
            plugin.reloadAll();
            plugin.messages().send(viewer, "reloaded");
            playSuccess();
            redraw();
        });

        closeButton(40);
    }

    private String activeName() {
        dev.mighty.metaguard.preset.Preset active = plugin.presets().active();
        return active == null ? "none" : active.displayName();
    }
}

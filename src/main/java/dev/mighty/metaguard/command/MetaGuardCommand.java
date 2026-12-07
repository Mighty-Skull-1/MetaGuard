package dev.mighty.metaguard.command;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.BanType;
import dev.mighty.metaguard.config.CooldownType;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.gui.KitPreviewMenu;
import dev.mighty.metaguard.gui.MainMenu;
import dev.mighty.metaguard.preset.Preset;
import dev.mighty.metaguard.preset.PresetManager;
import dev.mighty.metaguard.util.EnchantUtil;
import dev.mighty.metaguard.util.Perms;
import dev.mighty.metaguard.util.Text;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

/**
 * /metaguard (alias /mg).
 * Everyone with metaguard.kit: /mg kit, /mg rules, /mg help.
 * Admins (metaguard.admin): menu, reload, preset, status.
 */
public final class MetaGuardCommand implements TabExecutor {

    private static final List<String> ADMIN_SUBCOMMANDS = List.of("kit", "rules", "preset", "status", "reload", "help");
    private static final List<String> PLAYER_SUBCOMMANDS = List.of("kit", "rules", "help");

    private final MetaGuard plugin;

    public MetaGuardCommand(MetaGuard plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Messages messages = plugin.messages();
        boolean admin = sender.hasPermission(Perms.ADMIN);

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sendHelp(sender, true);
                return true;
            }
            if (admin) {
                new MainMenu(plugin, player).open();
            } else if (player.hasPermission(Perms.KIT)) {
                KitPreviewMenu.forActiveRules(plugin, player, null).open();
            } else {
                messages.send(sender, "no-permission");
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "kit", "rules" -> {
                if (!(sender instanceof Player player)) {
                    messages.send(sender, "players-only");
                } else if (!player.hasPermission(Perms.KIT)) {
                    messages.send(sender, "no-permission");
                } else {
                    KitPreviewMenu.forActiveRules(plugin, player, null).open();
                }
                return true;
            }
            case "help" -> {
                sendHelp(sender, admin);
                return true;
            }
            default -> {
                // admin commands below
            }
        }

        if (!admin) {
            messages.send(sender, "no-permission");
            return true;
        }
        switch (sub) {
            case "reload" -> {
                plugin.reloadAll();
                messages.send(sender, "reloaded");
            }
            case "preset" -> handlePreset(sender, args);
            case "status" -> sendStatus(sender);
            default -> sendHelp(sender, true);
        }
        return true;
    }

    private void handlePreset(CommandSender sender, String[] args) {
        Messages messages = plugin.messages();
        PresetManager presets = plugin.presets();
        String list = String.join(", ", presets.keys());
        if (args.length < 2) {
            messages.send(sender, "preset-list", Messages.value("list", list));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("list")) {
            messages.send(sender, "preset-list", Messages.value("list", list));
            return;
        }
        if (action.equals("save")) {
            if (args.length < 3) {
                messages.send(sender, "preset-bad-name");
                return;
            }
            String name = args[2];
            switch (presets.saveCustom(name)) {
                case SAVED -> messages.send(sender, "preset-saved", Messages.value("preset", Preset.toKey(name)));
                case BAD_NAME -> messages.send(sender, "preset-bad-name");
                case RESERVED -> messages.send(sender, "preset-reserved", Messages.value("name", name));
                case ERROR -> messages.send(sender, "preset-save-error");
            }
            return;
        }
        if (action.equals("delete")) {
            String name = args.length >= 3 ? args[2] : "";
            if (presets.deleteCustom(name)) {
                messages.send(sender, "preset-deleted", Messages.value("name", name));
            } else {
                messages.send(sender, "preset-not-custom", Messages.value("name", name));
            }
            return;
        }
        Preset preset = presets.find(args[1]);
        if (preset == null) {
            messages.send(sender, "unknown-preset", Messages.value("name", args[1]), Messages.value("list", list));
            return;
        }
        presets.apply(preset);
        messages.send(sender, "preset-applied", Messages.value("preset", preset.displayName()));
    }

    private void sendHelp(CommandSender sender, boolean admin) {
        plugin.messages().sendList(sender, admin ? "help" : "help-player",
                Messages.value("version", plugin.getPluginMeta().getVersion()),
                Messages.value("list", String.join(", ", plugin.presets().keys())));
    }

    private void sendStatus(CommandSender sender) {
        Settings s = plugin.settings();
        Preset active = plugin.presets().active();

        sender.sendMessage(Text.mm("<gradient:#ff5555:#ffaa00><bold>MetaGuard Status</bold></gradient> <gray>(preset: <white>"
                + (active == null ? "none" : active.displayName()) + "<gray>)"));

        Map<Material, Integer> caps = s.activeCaps();
        StringJoiner capText = new StringJoiner("<gray>, ");
        caps.forEach((material, limit) -> capText.add("<white>" + Text.pretty(material) + " <yellow>" + limit));
        sender.sendMessage(Text.mm("<gold>Item caps " + Text.onOff(s.capsEnabled()) + " <gray>[" + s.capCheckMode().name() + "]: "
                + (caps.isEmpty() ? "<dark_gray>none" : capText.toString())));

        List<String> banNames = new ArrayList<>();
        for (BanType type : BanType.values()) {
            if (s.isBanned(type)) {
                banNames.add(type.displayName());
            }
        }
        s.customBans().stream().map(Text::pretty).sorted().forEach(banNames::add);
        sender.sendMessage(Text.mm("<red>Bans<gray>: "
                + (banNames.isEmpty() ? "<dark_gray>none" : "<white>" + String.join("<gray>, <white>", banNames))));

        Map<CooldownType, Integer> cooldowns = s.activeCooldowns();
        StringJoiner cdText = new StringJoiner("<gray>, ");
        cooldowns.forEach((type, seconds) -> cdText.add("<white>" + type.displayName() + " <yellow>" + Text.seconds(seconds)));
        sender.sendMessage(Text.mm("<aqua>Cooldowns<gray>: " + (cooldowns.isEmpty() ? "<dark_gray>none" : cdText.toString())));

        List<String> rules = new ArrayList<>();
        if (s.combatBlockElytra()) {
            rules.add("no elytra");
        }
        if (s.combatBlockFireworks()) {
            rules.add("no fireworks");
        }
        if (s.combatBlockRiptide()) {
            rules.add("no riptide");
        }
        sender.sendMessage(Text.mm("<red>Combat " + Text.onOff(s.combatEnabled())
                + "<gray> (" + s.combatSeconds() + "s, " + s.combatDisplay().name() + ")"
                + (rules.isEmpty() ? "" : "<gray>: <white>" + String.join("<gray>, <white>", rules))));

        Map<String, Integer> enchantCaps = s.enchantCaps();
        StringJoiner enchantText = new StringJoiner("<gray>, ");
        enchantCaps.forEach((key, level) -> enchantText.add("<white>" + EnchantUtil.pretty(key) + " <yellow>" + level));
        sender.sendMessage(Text.mm("<light_purple>Enchant caps " + Text.onOff(s.enchantCapsEnabled()) + "<gray>: "
                + (enchantCaps.isEmpty() ? "<dark_gray>none" : enchantText.toString())));

        sender.sendMessage(Text.mm("<red>Damage caps<gray>: mace " + (s.maceCapEnabled() ? "<white>" + s.maceCap() : "<dark_gray>off")
                + "<gray>, explosions " + (s.explosionCapEnabled() ? "<white>" + s.explosionCap() : "<dark_gray>off")));

        sender.sendMessage(Text.mm("<green>Utilities<gray>: invisible kills " + Text.onOff(s.invisibleKills())
                + "<gray>, villager restock " + Text.onOff(s.villagerRestock())
                + "<gray>, explosion-proof items " + Text.onOff(s.explosionProofItems())));

        Map<Material, Integer> craftLimits = s.globalCraftLimits();
        StringJoiner craftText = new StringJoiner("<gray>, ");
        craftLimits.forEach((material, limit) -> craftText.add("<white>" + Text.pretty(material) + " <yellow>"
                + plugin.data().crafted(material) + "/" + limit));
        sender.sendMessage(Text.mm("<gold>Craft limits " + Text.onOff(s.globalCraftLimitsEnabled()) + "<gray>: "
                + (craftLimits.isEmpty() ? "<dark_gray>none" : craftText.toString())));

        sender.sendMessage(Text.mm("<gray>Disabled worlds: "
                + (s.disabledWorlds().isEmpty() ? "<dark_gray>none" : "<white>" + String.join(", ", s.disabledWorlds()))));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        boolean admin = sender.hasPermission(Perms.ADMIN);
        if (args.length == 1) {
            if (admin) {
                return filter(ADMIN_SUBCOMMANDS, args[0]);
            }
            return sender.hasPermission(Perms.KIT) ? filter(PLAYER_SUBCOMMANDS, args[0]) : List.of();
        }
        if (!admin || !args[0].equalsIgnoreCase("preset")) {
            return List.of();
        }
        if (args.length == 2) {
            List<String> options = new ArrayList<>(plugin.presets().keys());
            options.add("save");
            options.add("delete");
            options.add("list");
            return filter(options, args[1]);
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("delete")) {
            return filter(plugin.presets().customs().stream().map(Preset::key).toList(), args[2]);
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("save")) {
            return List.of("<name>");
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String typed) {
        String lower = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(lower)).toList();
    }
}

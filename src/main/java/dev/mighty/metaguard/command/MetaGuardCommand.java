package dev.mighty.metaguard.command;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.BanType;
import dev.mighty.metaguard.config.CooldownType;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.gui.MainMenu;
import dev.mighty.metaguard.preset.Preset;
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

/** /metaguard (alias /mg): menu, reload, preset, status, help. */
public final class MetaGuardCommand implements TabExecutor {

    private static final List<String> SUBCOMMANDS = List.of("reload", "preset", "status", "help");

    private final MetaGuard plugin;

    public MetaGuardCommand(MetaGuard plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Messages messages = plugin.messages();
        if (!sender.hasPermission(Perms.ADMIN)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            if (sender instanceof Player player) {
                new MainMenu(plugin, player).open();
            } else {
                messages.send(sender, "players-only");
            }
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                plugin.reloadAll();
                messages.send(sender, "reloaded");
            }
            case "preset" -> {
                if (args.length < 2) {
                    messages.send(sender, "unknown-preset",
                            Messages.value("name", "?"), Messages.value("list", String.join(", ", Preset.keys())));
                    return true;
                }
                Preset preset = Preset.fromKey(args[1]);
                if (preset == null) {
                    messages.send(sender, "unknown-preset",
                            Messages.value("name", args[1]), Messages.value("list", String.join(", ", Preset.keys())));
                    return true;
                }
                plugin.presets().apply(preset);
                messages.send(sender, "preset-applied", Messages.value("preset", preset.displayName()));
            }
            case "status" -> sendStatus(sender);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        plugin.messages().sendList(sender, "help",
                Messages.value("version", plugin.getPluginMeta().getVersion()),
                Messages.value("list", String.join(", ", Preset.keys())));
    }

    private void sendStatus(CommandSender sender) {
        Settings s = plugin.settings();

        sender.sendMessage(Text.mm("<gradient:#ff5555:#ffaa00><bold>MetaGuard Status</bold></gradient>"));

        // Caps
        Map<Material, Integer> caps = s.activeCaps();
        StringJoiner capText = new StringJoiner("<gray>, ");
        caps.forEach((material, limit) -> capText.add("<white>" + Text.pretty(material) + " <yellow>" + limit));
        sender.sendMessage(Text.mm("<gold>Item caps " + Text.onOff(s.capsEnabled()) + "<gray>: "
                + (caps.isEmpty() ? "<dark_gray>none" : capText.toString())));

        // Bans
        List<String> banNames = new ArrayList<>();
        for (BanType type : BanType.values()) {
            if (s.isBanned(type)) {
                banNames.add(type.displayName());
            }
        }
        s.customBans().stream().map(Text::pretty).sorted().forEach(banNames::add);
        sender.sendMessage(Text.mm("<red>Bans<gray>: "
                + (banNames.isEmpty() ? "<dark_gray>none" : "<white>" + String.join("<gray>, <white>", banNames))));

        // Cooldowns
        Map<CooldownType, Integer> cooldowns = s.activeCooldowns();
        StringJoiner cdText = new StringJoiner("<gray>, ");
        cooldowns.forEach((type, seconds) -> cdText.add("<white>" + type.displayName() + " <yellow>" + Text.seconds(seconds)));
        sender.sendMessage(Text.mm("<aqua>Cooldowns<gray>: " + (cooldowns.isEmpty() ? "<dark_gray>none" : cdText.toString())));

        // Combat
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

        // Worlds
        sender.sendMessage(Text.mm("<gray>Disabled worlds: "
                + (s.disabledWorlds().isEmpty() ? "<dark_gray>none" : "<white>" + String.join(", ", s.disabledWorlds()))));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(Perms.ADMIN)) {
            return List.of();
        }
        if (args.length == 1) {
            return filter(SUBCOMMANDS, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("preset")) {
            return filter(Preset.keys(), args[1]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String typed) {
        String lower = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(lower)).toList();
    }
}

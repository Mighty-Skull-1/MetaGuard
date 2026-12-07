package dev.mighty.metaguard;

import dev.mighty.metaguard.command.MetaGuardCommand;
import dev.mighty.metaguard.config.ConfigManager;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.gui.Menu;
import dev.mighty.metaguard.gui.MenuListener;
import dev.mighty.metaguard.listener.BanListener;
import dev.mighty.metaguard.listener.CapListener;
import dev.mighty.metaguard.listener.CombatListener;
import dev.mighty.metaguard.listener.CooldownListener;
import dev.mighty.metaguard.listener.PlayerConnectionListener;
import dev.mighty.metaguard.manager.BanManager;
import dev.mighty.metaguard.manager.CapManager;
import dev.mighty.metaguard.manager.CombatManager;
import dev.mighty.metaguard.manager.CooldownManager;
import dev.mighty.metaguard.manager.HudManager;
import dev.mighty.metaguard.manager.RuleCheck;
import dev.mighty.metaguard.preset.PresetManager;
import dev.mighty.metaguard.util.SchedulerUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/** MetaGuard - lightweight, GUI-driven SMP Item & PvP Meta Limiter. */
public final class MetaGuard extends JavaPlugin {

    private Settings settings;
    private ConfigManager configManager;
    private Messages messages;
    private CapManager capManager;
    private BanManager banManager;
    private CooldownManager cooldownManager;
    private CombatManager combatManager;
    private HudManager hudManager;
    private PresetManager presetManager;

    @Override
    public void onEnable() {
        SchedulerUtil.init(this);

        settings = new Settings();
        configManager = new ConfigManager(this, settings);
        configManager.load();
        messages = new Messages(this);
        messages.load();

        RuleCheck rules = new RuleCheck(settings);
        capManager = new CapManager(settings, messages, rules);
        banManager = new BanManager(settings, messages, rules);
        cooldownManager = new CooldownManager(settings, messages, rules);
        combatManager = new CombatManager(settings, messages, rules);
        hudManager = new HudManager(settings, messages, combatManager, cooldownManager, capManager);
        presetManager = new PresetManager(settings, configManager);

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new MenuListener(), this);
        pm.registerEvents(new CapListener(settings, messages, capManager), this);
        pm.registerEvents(new BanListener(messages, banManager), this);
        pm.registerEvents(new CooldownListener(messages, cooldownManager), this);
        pm.registerEvents(new CombatListener(messages, combatManager), this);
        pm.registerEvents(new PlayerConnectionListener(messages, hudManager, capManager, banManager,
                combatManager, cooldownManager), this);

        PluginCommand command = getCommand("metaguard");
        if (command != null) {
            MetaGuardCommand executor = new MetaGuardCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        // Support /reload and late loading: start tasks for players already online.
        for (Player player : Bukkit.getOnlinePlayers()) {
            SchedulerUtil.runForEntity(player, () -> hudManager.start(player));
        }

        getLogger().info("MetaGuard enabled" + (SchedulerUtil.isFolia() ? " (Folia mode)." : "."));
    }

    @Override
    public void onDisable() {
        if (hudManager != null) {
            if (!SchedulerUtil.isFolia()) {
                // Paper/Purpur: we are on the main thread, so close menus and hide boss bars directly.
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu) {
                        player.closeInventory();
                    }
                }
                hudManager.hideAll(Bukkit.getOnlinePlayers());
            }
            hudManager.stopAll();
        }
        if (combatManager != null) {
            combatManager.clearAll();
        }
        if (cooldownManager != null) {
            cooldownManager.clearAll();
        }
        SchedulerUtil.cancelAll();
    }

    /** Reloads config.yml and messages.yml. */
    public void reloadAll() {
        configManager.load();
        messages.load();
    }

    public Settings settings() {
        return settings;
    }

    public ConfigManager configManager() {
        return configManager;
    }

    public Messages messages() {
        return messages;
    }

    public CapManager caps() {
        return capManager;
    }

    public BanManager bans() {
        return banManager;
    }

    public CooldownManager cooldowns() {
        return cooldownManager;
    }

    public CombatManager combat() {
        return combatManager;
    }

    public PresetManager presets() {
        return presetManager;
    }
}

package dev.mighty.metaguard.manager;

import dev.mighty.metaguard.config.CombatDisplay;
import dev.mighty.metaguard.config.CooldownType;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.SchedulerUtil;
import dev.mighty.metaguard.util.Text;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One small repeating task per online player (on the player's own thread).
 * Shows the combat timer / cooldowns, ends combat tags and runs periodic cap checks.
 */
public final class HudManager {

    private static final long PERIOD_TICKS = 10L;

    private final Settings settings;
    private final Messages messages;
    private final CombatManager combat;
    private final CooldownManager cooldowns;
    private final CapManager caps;

    private final Map<UUID, ScheduledTask> tasks = new ConcurrentHashMap<>();
    private final Map<UUID, BossBar> bossBars = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> capTicks = new ConcurrentHashMap<>();
    private final Set<UUID> showingActionBar = ConcurrentHashMap.newKeySet();

    public HudManager(Settings settings, Messages messages, CombatManager combat,
                      CooldownManager cooldowns, CapManager caps) {
        this.settings = settings;
        this.messages = messages;
        this.combat = combat;
        this.cooldowns = cooldowns;
        this.caps = caps;
    }

    public void start(Player player) {
        stop(player);
        ScheduledTask task = SchedulerUtil.runForEntityTimer(player, PERIOD_TICKS, PERIOD_TICKS, scheduled -> tick(player));
        if (task != null) {
            tasks.put(player.getUniqueId(), task);
        }
    }

    /** Stops the player's task and removes their boss bar. */
    public void stop(Player player) {
        UUID uuid = player.getUniqueId();
        BossBar bar = bossBars.remove(uuid);
        if (bar != null) {
            player.hideBossBar(bar);
        }
        cleanup(uuid);
    }

    private void cleanup(UUID uuid) {
        ScheduledTask task = tasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
        bossBars.remove(uuid);
        capTicks.remove(uuid);
        showingActionBar.remove(uuid);
    }

    public void stopAll() {
        for (UUID uuid : List.copyOf(tasks.keySet())) {
            cleanup(uuid);
        }
        bossBars.clear();
    }

    /** Hides every boss bar for online players (used on disable). */
    public void hideAll(Iterable<? extends Player> players) {
        for (Player player : players) {
            BossBar bar = bossBars.remove(player.getUniqueId());
            if (bar != null) {
                player.hideBossBar(bar);
            }
        }
    }

    private void tick(Player player) {
        if (!player.isOnline()) {
            return;
        }
        UUID uuid = player.getUniqueId();

        // End combat tags that ran out.
        if (combat.hasExpiredTag(uuid)) {
            boolean announce = settings.combatEnabled();
            combat.untag(uuid);
            if (announce) {
                messages.send(player, "combat-leave");
            }
        }
        long combatLeft = combat.remainingMillis(uuid);
        CombatDisplay display = settings.combatDisplay();

        // Action bar: combat timer + cooldowns.
        List<Component> parts = new ArrayList<>();
        if (combatLeft > 0 && display == CombatDisplay.ACTIONBAR) {
            parts.add(messages.get("actionbar-combat", Messages.value("time", Text.time(combatLeft))));
        }
        if (settings.cooldownActionBar()) {
            for (Map.Entry<CooldownType, Long> entry : cooldowns.active(player).entrySet()) {
                parts.add(messages.get("actionbar-cooldown",
                        Messages.item(entry.getKey().shortName()),
                        Messages.value("time", Text.time(entry.getValue()))));
            }
        }
        if (!parts.isEmpty()) {
            player.sendActionBar(Component.join(JoinConfiguration.separator(messages.get("actionbar-separator")), parts));
            showingActionBar.add(uuid);
        } else if (showingActionBar.remove(uuid)) {
            player.sendActionBar(Component.empty());
        }

        // Boss bar: combat timer.
        if (combatLeft > 0 && display == CombatDisplay.BOSSBAR) {
            float progress = Math.max(0f, Math.min(1f, combatLeft / (settings.combatSeconds() * 1000f)));
            Component name = messages.get("bossbar-combat", Messages.value("time", Text.time(combatLeft)));
            BossBar bar = bossBars.get(uuid);
            if (bar == null) {
                bar = BossBar.bossBar(name, progress, BossBar.Color.RED, BossBar.Overlay.PROGRESS);
                bossBars.put(uuid, bar);
                player.showBossBar(bar);
            } else {
                bar.name(name);
                bar.progress(progress);
            }
        } else {
            BossBar bar = bossBars.remove(uuid);
            if (bar != null) {
                player.hideBossBar(bar);
            }
        }

        // Periodic inventory check for caps.
        int interval = settings.capCheckSeconds();
        if (interval > 0 && caps.strict()) {
            int ticks = capTicks.merge(uuid, 1, Integer::sum);
            if (ticks * PERIOD_TICKS >= interval * 20L) {
                capTicks.put(uuid, 0);
                caps.enforce(player, null);
            }
        }
    }
}

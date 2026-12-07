package dev.mighty.metaguard.listener;

import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.manager.BanManager;
import dev.mighty.metaguard.manager.CapManager;
import dev.mighty.metaguard.manager.CombatManager;
import dev.mighty.metaguard.manager.CooldownManager;
import dev.mighty.metaguard.manager.EnchantManager;
import dev.mighty.metaguard.manager.HudManager;
import dev.mighty.metaguard.util.SchedulerUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

/** Starts per-player tasks on join and frees every bit of player state on quit. */
public final class PlayerConnectionListener implements Listener {

    private final Messages messages;
    private final HudManager hud;
    private final CapManager caps;
    private final BanManager bans;
    private final CombatManager combat;
    private final CooldownManager cooldowns;
    private final EnchantManager enchants;

    public PlayerConnectionListener(Messages messages, HudManager hud, CapManager caps, BanManager bans,
                                    CombatManager combat, CooldownManager cooldowns, EnchantManager enchants) {
        this.messages = messages;
        this.hud = hud;
        this.caps = caps;
        this.bans = bans;
        this.combat = combat;
        this.cooldowns = cooldowns;
        this.enchants = enchants;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        hud.start(player);
        SchedulerUtil.runForEntityLater(player, 20L, () -> {
            if (player.isOnline()) {
                bans.stripBannedArmor(player);
                enchants.clampAll(player);
                if (caps.strict()) {
                    caps.enforce(player, null);
                }
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        hud.stop(player);
        combat.untag(uuid);
        cooldowns.clear(uuid);
        caps.clear(uuid);
        messages.clear(uuid);
    }
}

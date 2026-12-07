package dev.mighty.metaguard.manager;

import dev.mighty.metaguard.config.CooldownType;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.Perms;
import dev.mighty.metaguard.util.SchedulerUtil;
import dev.mighty.metaguard.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks MetaGuard cooldowns and mirrors them onto the vanilla item cooldown
 * overlay with Player#setCooldown(Material, int).
 */
public final class CooldownManager {

    private final Settings settings;
    private final Messages messages;
    private final RuleCheck rules;
    private final Map<UUID, Map<CooldownType, Long>> expiries = new ConcurrentHashMap<>();

    public CooldownManager(Settings settings, Messages messages, RuleCheck rules) {
        this.settings = settings;
        this.messages = messages;
        this.rules = rules;
    }

    public boolean isExempt(Player player) {
        return rules.exempt(player, Perms.Category.COOLDOWNS);
    }

    /** True if this cooldown is set (more than 0 seconds) and the player is not exempt. */
    public boolean applies(Player player, CooldownType type) {
        return settings.cooldown(type) > 0 && !isExempt(player);
    }

    public long remainingMillis(Player player, CooldownType type) {
        Map<CooldownType, Long> map = expiries.get(player.getUniqueId());
        if (map == null) {
            return 0L;
        }
        Long expiry = map.get(type);
        if (expiry == null) {
            return 0L;
        }
        long left = expiry - System.currentTimeMillis();
        if (left <= 0) {
            map.remove(type);
            return 0L;
        }
        return left;
    }

    public boolean isOnCooldown(Player player, CooldownType type) {
        return remainingMillis(player, type) > 0;
    }

    /**
     * Starts a cooldown. The vanilla overlay is set one tick later so it is not
     * overwritten by vanilla's own short cooldown (e.g. ender pearls).
     */
    public void start(Player player, CooldownType type) {
        int seconds = settings.cooldown(type);
        if (seconds <= 0) {
            return;
        }
        long expiry = System.currentTimeMillis() + seconds * 1000L;
        expiries.computeIfAbsent(player.getUniqueId(), id -> new ConcurrentHashMap<>()).put(type, expiry);
        Material material = type.material();
        if (material != null) {
            SchedulerUtil.runForEntityLater(player, 1L, () -> {
                long left = remainingMillis(player, type);
                if (left > 0) {
                    player.setCooldown(material, (int) Math.max(1L, left / 50L));
                }
            });
        }
    }

    /** Re-applies the vanilla overlay (e.g. after vanilla reset it). */
    public void resync(Player player, CooldownType type) {
        Material material = type.material();
        long left = remainingMillis(player, type);
        if (material != null && left > 0) {
            player.setCooldown(material, (int) Math.max(1L, left / 50L));
        }
    }

    public void notifyCooldown(Player player, CooldownType type) {
        messages.sendThrottled(player, "cooldown-active", 1000L,
                Messages.item(type.displayName()), Messages.value("time", Text.time(remainingMillis(player, type))));
    }

    /** Active cooldowns for the action bar, in display order. */
    public Map<CooldownType, Long> active(Player player) {
        Map<CooldownType, Long> out = new EnumMap<>(CooldownType.class);
        if (!expiries.containsKey(player.getUniqueId())) {
            return out;
        }
        for (CooldownType type : CooldownType.values()) {
            long left = remainingMillis(player, type);
            if (left > 0) {
                out.put(type, left);
            }
        }
        return out;
    }

    public void clear(UUID uuid) {
        expiries.remove(uuid);
    }

    public void clearAll() {
        expiries.clear();
    }
}

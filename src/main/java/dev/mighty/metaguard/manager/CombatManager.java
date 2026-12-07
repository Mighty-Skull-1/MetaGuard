package dev.mighty.metaguard.manager;

import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.Perms;
import dev.mighty.metaguard.util.SchedulerUtil;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Lightweight combat tagger. */
public final class CombatManager {

    private final Settings settings;
    private final Messages messages;
    private final RuleCheck rules;
    private final Map<UUID, Long> tags = new ConcurrentHashMap<>();

    public CombatManager(Settings settings, Messages messages, RuleCheck rules) {
        this.settings = settings;
        this.messages = messages;
        this.rules = rules;
    }

    public boolean isExempt(Player player) {
        return !settings.combatEnabled() || rules.exempt(player, Perms.Category.COMBAT);
    }

    /** Tags (or re-tags) a player. Safe to call from any thread. */
    public void tag(Player player) {
        if (isExempt(player)) {
            return;
        }
        boolean wasTagged = isTagged(player);
        tags.put(player.getUniqueId(), System.currentTimeMillis() + settings.combatSeconds() * 1000L);
        if (wasTagged) {
            return;
        }
        messages.send(player, "combat-enter");
        if (settings.combatBlockElytra()) {
            // Gliding state belongs to the player's thread.
            SchedulerUtil.runForEntity(player, () -> {
                if (player.isGliding()) {
                    player.setGliding(false);
                    messages.sendThrottled(player, "combat-elytra");
                }
            });
        }
    }

    public boolean isTagged(Player player) {
        return remainingMillis(player.getUniqueId()) > 0;
    }

    public long remainingMillis(UUID uuid) {
        if (!settings.combatEnabled()) {
            return 0L;
        }
        Long expiry = tags.get(uuid);
        return expiry == null ? 0L : Math.max(0L, expiry - System.currentTimeMillis());
    }

    /** True if the player has a tag entry that has now run out (used to send "left combat"). */
    public boolean hasExpiredTag(UUID uuid) {
        Long expiry = tags.get(uuid);
        return expiry != null && (expiry <= System.currentTimeMillis() || !settings.combatEnabled());
    }

    /** Whether this rule should stop the player right now. */
    public boolean blocksElytra(Player player) {
        return settings.combatBlockElytra() && isTagged(player) && !isExempt(player);
    }

    public boolean blocksFireworks(Player player) {
        return settings.combatBlockFireworks() && isTagged(player) && !isExempt(player);
    }

    public boolean blocksRiptide(Player player) {
        return settings.combatBlockRiptide() && isTagged(player) && !isExempt(player);
    }

    public void untag(UUID uuid) {
        tags.remove(uuid);
    }

    public void clearAll() {
        tags.clear();
    }
}

package dev.mighty.metaguard.manager;

import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.Perms;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

/** Decides whether a rule category applies to a player right now. */
public final class RuleCheck {

    private final Settings settings;

    public RuleCheck(Settings settings) {
        this.settings = settings;
    }

    /** True when the player should ignore rules of this category. */
    public boolean exempt(Player player, Perms.Category category) {
        if (settings.isWorldDisabled(player.getWorld())) {
            return true;
        }
        if (settings.ignoreCreativeAndSpectator()) {
            GameMode mode = player.getGameMode();
            if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
                return true;
            }
        }
        return Perms.bypasses(player, category);
    }
}

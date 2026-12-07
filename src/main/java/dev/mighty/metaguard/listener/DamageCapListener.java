package dev.mighty.metaguard.listener;

import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.manager.RuleCheck;
import dev.mighty.metaguard.util.MaterialUtil;
import dev.mighty.metaguard.util.Perms;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

/** Hard caps on mace damage and on crystal / anchor / TNT minecart explosion damage to players. */
public final class DamageCapListener implements Listener {

    private final Settings settings;
    private final RuleCheck rules;
    private final Material mace = MaterialUtil.resolve("MACE");

    public DamageCapListener(Settings settings, RuleCheck rules) {
        this.settings = settings;
        this.rules = rules;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim) || rules.exempt(victim, Perms.Category.DAMAGE)) {
            return;
        }
        Entity damager = event.getDamager();
        if (settings.maceCapEnabled() && mace != null && damager instanceof Player attacker
                && attacker.getInventory().getItemInMainHand().getType() == mace) {
            capFinalDamage(event, settings.maceCap());
            return;
        }
        if (settings.explosionCapEnabled() && (damager instanceof EnderCrystal || damager instanceof ExplosiveMinecart)) {
            capFinalDamage(event, settings.explosionCap());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockDamage(EntityDamageByBlockEvent event) {
        if (!settings.explosionCapEnabled() || !(event.getEntity() instanceof Player victim)
                || rules.exempt(victim, Perms.Category.DAMAGE)) {
            return;
        }
        BlockState state = event.getDamagerBlockState();
        if (state != null && state.getType() == Material.RESPAWN_ANCHOR) {
            capFinalDamage(event, settings.explosionCap());
        }
    }

    /**
     * Scales the base damage so the final damage (after armor, enchants and effects) is at most {@code max}.
     * Uses only setDamage(double); the deprecated damage modifier API is not touched.
     */
    static void capFinalDamage(EntityDamageEvent event, double max) {
        double finalDamage = event.getFinalDamage();
        if (finalDamage <= max || finalDamage <= 0) {
            return;
        }
        event.setDamage(event.getDamage() * (max / finalDamage));
    }
}

package dev.mighty.metaguard.listener;

import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.manager.CombatManager;
import org.bukkit.Material;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/** Tags players in PvP and applies the in-combat rules (elytra, fireworks, riptide). */
public final class CombatListener implements Listener {

    private final Messages messages;
    private final CombatManager combat;

    public CombatListener(Messages messages, CombatManager combat) {
        this.messages = messages;
        this.combat = combat;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPvp(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Player attacker = resolveAttacker(event.getDamager());
        if (attacker == null || attacker.equals(victim)) {
            return;
        }
        combat.tag(victim);
        combat.tag(attacker);
    }

    /** Finds the player behind a hit: direct, projectile, TNT or lingering potion cloud. */
    private static Player resolveAttacker(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        if (damager instanceof TNTPrimed tnt && tnt.getSource() instanceof Player source) {
            return source;
        }
        if (damager instanceof AreaEffectCloud cloud && cloud.getSource() instanceof Player source) {
            return source;
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent event) {
        if (event.isGliding() && event.getEntity() instanceof Player player && combat.blocksElytra(player)) {
            event.setCancelled(true);
            messages.sendThrottled(player, "combat-elytra");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBoost(PlayerElytraBoostEvent event) {
        Player player = event.getPlayer();
        if (combat.blocksFireworks(player)) {
            event.setShouldConsume(false);
            event.setCancelled(true);
            messages.sendThrottled(player, "combat-firework");
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null) {
            return;
        }
        if (item.getType() == Material.FIREWORK_ROCKET && player.isGliding() && combat.blocksFireworks(player)) {
            event.setUseItemInHand(Event.Result.DENY);
            messages.sendThrottled(player, "combat-firework");
            return;
        }
        if (CooldownListener.isRiptideTrident(item) && combat.blocksRiptide(player)) {
            event.setUseItemInHand(Event.Result.DENY);
            messages.sendThrottled(player, "combat-riptide");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        combat.untag(event.getEntity().getUniqueId());
    }
}

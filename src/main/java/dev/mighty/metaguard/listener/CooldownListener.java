package dev.mighty.metaguard.listener;

import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import dev.mighty.metaguard.config.CooldownType;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.manager.CooldownManager;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerRiptideEvent;
import org.bukkit.inventory.ItemStack;

/** Ender pearl, wind charge, chorus fruit, totem, mace smash and riptide cooldowns. */
public final class CooldownListener implements Listener {

    /** Fall distance needed for a mace hit to count as a smash attack (vanilla value). */
    private static final float SMASH_FALL_DISTANCE = 1.5f;

    private final Messages messages;
    private final CooldownManager cooldowns;

    public CooldownListener(Messages messages, CooldownManager cooldowns) {
        this.messages = messages;
        this.cooldowns = cooldowns;
    }

    private static CooldownType projectileType(Material material) {
        if (material == null) {
            return null;
        }
        if (material == CooldownType.ENDER_PEARL.material()) {
            return CooldownType.ENDER_PEARL;
        }
        if (material == CooldownType.WIND_CHARGE.material()) {
            return CooldownType.WIND_CHARGE;
        }
        return null;
    }

    // ---------------------------------------------------------------- pearls & wind charges

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLaunchCheck(PlayerLaunchProjectileEvent event) {
        CooldownType type = projectileType(event.getItemStack().getType());
        Player player = event.getPlayer();
        if (type != null && cooldowns.applies(player, type) && cooldowns.isOnCooldown(player, type)) {
            event.setShouldConsume(false);
            event.setCancelled(true);
            cooldowns.resync(player, type);
            cooldowns.notifyCooldown(player, type);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunched(PlayerLaunchProjectileEvent event) {
        CooldownType type = projectileType(event.getItemStack().getType());
        if (type != null && cooldowns.applies(event.getPlayer(), type)) {
            cooldowns.start(event.getPlayer(), type);
        }
    }

    // ---------------------------------------------------------------- chorus fruit

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEatCheck(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        if (event.getItem().getType() == Material.CHORUS_FRUIT
                && cooldowns.applies(player, CooldownType.CHORUS_FRUIT)
                && cooldowns.isOnCooldown(player, CooldownType.CHORUS_FRUIT)) {
            event.setCancelled(true);
            cooldowns.resync(player, CooldownType.CHORUS_FRUIT);
            cooldowns.notifyCooldown(player, CooldownType.CHORUS_FRUIT);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEaten(PlayerItemConsumeEvent event) {
        if (event.getItem().getType() == Material.CHORUS_FRUIT
                && cooldowns.applies(event.getPlayer(), CooldownType.CHORUS_FRUIT)) {
            cooldowns.start(event.getPlayer(), CooldownType.CHORUS_FRUIT);
        }
    }

    // ---------------------------------------------------------------- totems

    /** A totem on cooldown does not save the player. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onResurrectCheck(EntityResurrectEvent event) {
        if (event.isCancelled() || !(event.getEntity() instanceof Player player)) {
            return; // cancelled = no totem in hand anyway
        }
        if (cooldowns.applies(player, CooldownType.TOTEM) && cooldowns.isOnCooldown(player, CooldownType.TOTEM)) {
            event.setCancelled(true);
            messages.send(player, "totem-cooldown");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onResurrected(EntityResurrectEvent event) {
        if (event.getEntity() instanceof Player player && cooldowns.applies(player, CooldownType.TOTEM)) {
            cooldowns.start(player, CooldownType.TOTEM);
        }
    }

    // ---------------------------------------------------------------- mace smash

    private static boolean isSmash(Player attacker) {
        Material mace = CooldownType.MACE_SMASH.material();
        return mace != null
                && attacker.getInventory().getItemInMainHand().getType() == mace
                && attacker.getFallDistance() > SMASH_FALL_DISTANCE;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSmashCheck(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker && isSmash(attacker)
                && cooldowns.applies(attacker, CooldownType.MACE_SMASH)
                && cooldowns.isOnCooldown(attacker, CooldownType.MACE_SMASH)) {
            event.setCancelled(true);
            cooldowns.notifyCooldown(attacker, CooldownType.MACE_SMASH);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSmashed(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker && isSmash(attacker)
                && cooldowns.applies(attacker, CooldownType.MACE_SMASH)) {
            cooldowns.start(attacker, CooldownType.MACE_SMASH);
        }
    }

    // ---------------------------------------------------------------- riptide

    static boolean isRiptideTrident(ItemStack item) {
        return item != null && item.getType() == Material.TRIDENT && item.getEnchantmentLevel(Enchantment.RIPTIDE) > 0;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRiptideCheck(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        if (isRiptideTrident(event.getItem())
                && cooldowns.applies(player, CooldownType.RIPTIDE)
                && cooldowns.isOnCooldown(player, CooldownType.RIPTIDE)) {
            event.setUseItemInHand(Event.Result.DENY);
            cooldowns.resync(player, CooldownType.RIPTIDE);
            cooldowns.notifyCooldown(player, CooldownType.RIPTIDE);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRiptide(PlayerRiptideEvent event) {
        if (cooldowns.applies(event.getPlayer(), CooldownType.RIPTIDE)) {
            cooldowns.start(event.getPlayer(), CooldownType.RIPTIDE);
        }
    }
}

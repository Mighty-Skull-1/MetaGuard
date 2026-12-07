package dev.mighty.metaguard.listener;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.manager.EnchantManager;
import dev.mighty.metaguard.util.EnchantUtil;
import dev.mighty.metaguard.util.SchedulerUtil;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Enforces enchantment level caps when items are equipped, held, made or used to attack. */
public final class EnchantListener implements Listener {

    private final Settings settings;
    private final EnchantManager enchants;

    public EnchantListener(Settings settings, EnchantManager enchants) {
        this.settings = settings;
        this.enchants = enchants;
    }

    // ---------------------------------------------------------------- equipping / holding

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArmorChange(PlayerArmorChangeEvent event) {
        Player player = event.getPlayer();
        if (!enchants.isExempt(player)) {
            SchedulerUtil.runForEntityLater(player, 1L, () -> enchants.clampEquipped(player));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        if (!enchants.isExempt(player)) {
            int slot = event.getNewSlot();
            SchedulerUtil.runForEntityLater(player, 1L, () -> enchants.clampSlot(player, slot));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!enchants.isExempt(player)) {
            SchedulerUtil.runForEntityLater(player, 1L, () -> enchants.clampEquipped(player));
        }
    }

    // ---------------------------------------------------------------- attacking

    /** A hit made with an over-capped weapon does no damage; the weapon is lowered straight away. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker) || enchants.isExempt(attacker)) {
            return;
        }
        int slot = attacker.getInventory().getHeldItemSlot();
        ItemStack hand = attacker.getInventory().getItem(slot);
        List<EnchantManager.Change> changes = new ArrayList<>();
        ItemStack fixed = enchants.clamp(hand, changes);
        if (fixed != hand) {
            event.setCancelled(true);
            attacker.getInventory().setItem(slot, fixed);
            enchants.notify(attacker, fixed, changes);
        }
    }

    // ---------------------------------------------------------------- making items

    @EventHandler(priority = EventPriority.HIGH)
    public void onAnvil(PrepareAnvilEvent event) {
        if (anyRestricted(event.getViewers())) {
            ItemStack result = event.getResult();
            ItemStack fixed = enchants.clamp(result, new ArrayList<>());
            if (fixed != result) {
                event.setResult(fixed);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSmithing(PrepareSmithingEvent event) {
        if (anyRestricted(event.getViewers())) {
            ItemStack result = event.getResult();
            ItemStack fixed = enchants.clamp(result, new ArrayList<>());
            if (fixed != result) {
                event.setResult(fixed);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnchantTable(EnchantItemEvent event) {
        if (enchants.isExempt(event.getEnchanter())) {
            return;
        }
        Map<Enchantment, Integer> toAdd = event.getEnchantsToAdd();
        Iterator<Map.Entry<Enchantment, Integer>> it = toAdd.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Enchantment, Integer> entry = it.next();
            int cap = settings.enchantCap(EnchantUtil.keyOf(entry.getKey()));
            if (cap == 0) {
                it.remove();
            } else if (cap > 0 && entry.getValue() > cap) {
                entry.setValue(cap);
            }
        }
        if (toAdd.isEmpty()) {
            event.setCancelled(true);
        }
    }

    private boolean anyRestricted(List<HumanEntity> viewers) {
        for (HumanEntity viewer : viewers) {
            if (viewer instanceof Player player && !enchants.isExempt(player)) {
                return true;
            }
        }
        return false;
    }
}

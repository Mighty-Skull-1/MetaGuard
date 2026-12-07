package dev.mighty.metaguard.listener;

import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.Text;
import io.papermc.paper.event.player.PlayerTradeEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

/** Invisible kills, instant villager restock and explosion-proof dropped items. */
public final class UtilityListener implements Listener {

    private final Settings settings;
    private final Messages messages;

    public UtilityListener(Settings settings, Messages messages) {
        this.settings = settings;
        this.messages = messages;
    }

    // ---------------------------------------------------------------- invisible kills

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        if (!settings.invisibleKills()) {
            return;
        }
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        Component message = event.deathMessage();
        if (killer == null || message == null || !killer.hasPotionEffect(PotionEffectType.INVISIBILITY)
                || settings.isWorldDisabled(victim.getWorld())) {
            return;
        }
        Component hidden = Text.mm(messages.raw("invisible-killer"));
        event.deathMessage(hideName(message, killer, hidden));
    }

    /** Swaps the killer's name for the hidden text, in translation arguments and in plain text. */
    private static Component hideName(Component message, Player killer, Component hidden) {
        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
        String name = killer.getName();
        String displayName = plain.serialize(killer.displayName());
        Component result = message;
        if (message instanceof TranslatableComponent translatable) {
            List<TranslationArgument> args = new ArrayList<>();
            for (TranslationArgument arg : translatable.arguments()) {
                String text = plain.serialize(arg.asComponent());
                args.add(text.equals(name) || text.equals(displayName) ? TranslationArgument.component(hidden) : arg);
            }
            result = translatable.arguments(args);
        }
        return result.replaceText(TextReplacementConfig.builder().matchLiteral(name).replacement(hidden).build());
    }

    // ---------------------------------------------------------------- villagers

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onVillagerOpen(PlayerInteractEntityEvent event) {
        if (!settings.villagerRestock() || !(event.getRightClicked() instanceof Villager villager)
                || settings.isWorldDisabled(villager.getWorld())) {
            return;
        }
        List<MerchantRecipe> restocked = new ArrayList<>();
        for (MerchantRecipe recipe : villager.getRecipes()) {
            recipe.setUses(0);
            recipe.setDemand(0);
            restocked.add(recipe);
        }
        villager.setRecipes(restocked);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTrade(PlayerTradeEvent event) {
        if (settings.villagerRestock() && event.getVillager() instanceof Villager) {
            event.setIncreaseTradeUses(false);
        }
    }

    // ---------------------------------------------------------------- explosion-proof items

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemDamage(EntityDamageEvent event) {
        if (!settings.explosionProofItems() || !(event.getEntity() instanceof Item item)
                || settings.isWorldDisabled(item.getWorld())) {
            return;
        }
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION || cause == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION) {
            event.setCancelled(true);
        }
    }
}

package dev.mighty.metaguard.listener;

import dev.mighty.metaguard.config.DataStore;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.manager.RuleCheck;
import dev.mighty.metaguard.util.Perms;
import dev.mighty.metaguard.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.inventory.SmithItemEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Server-wide craft limits (e.g. only 1 Mace can ever be crafted). Counts live in data.yml. */
public final class CraftLimitListener implements Listener {

    private final Settings settings;
    private final Messages messages;
    private final DataStore data;
    private final RuleCheck rules;

    public CraftLimitListener(Settings settings, Messages messages, DataStore data, RuleCheck rules) {
        this.settings = settings;
        this.messages = messages;
        this.data = data;
        this.rules = rules;
    }

    private int limitFor(ItemStack result) {
        if (!settings.globalCraftLimitsEnabled() || result == null || result.getType().isAir()) {
            return -1;
        }
        return settings.globalCraftLimit(result.getType());
    }

    private boolean exhausted(Material material, int limit) {
        return data.crafted(material) >= limit;
    }

    // ---------------------------------------------------------------- hide results that can't be made

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        ItemStack result = event.getInventory().getResult();
        int limit = limitFor(result);
        if (limit >= 0 && exhausted(result.getType(), limit) && anyRestricted(event.getViewers())) {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareSmithing(PrepareSmithingEvent event) {
        ItemStack result = event.getResult();
        int limit = limitFor(result);
        if (limit >= 0 && exhausted(result.getType(), limit) && anyRestricted(event.getViewers())) {
            event.setResult(null);
        }
    }

    // ---------------------------------------------------------------- count real crafts

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        handle(event, event.getRecipe().getResult());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSmith(SmithItemEvent event) {
        handle(event, event.getInventory().getResult());
    }

    private void handle(InventoryClickEvent event, ItemStack result) {
        int limit = limitFor(result);
        if (limit < 0 || !(event.getWhoClicked() instanceof Player player) || rules.exempt(player, Perms.Category.CAPS)) {
            return;
        }
        Material type = result.getType();
        if (event.isShiftClick()) {
            event.setCancelled(true);
            messages.sendThrottled(player, "craft-limit-one-at-a-time", Messages.item(Text.pretty(type)));
            return;
        }
        if (!data.tryReserve(type, result.getAmount(), limit)) {
            event.setCancelled(true);
            messages.sendThrottled(player, "craft-limit-reached",
                    Messages.item(Text.pretty(type)), Messages.value("limit", limit));
        }
    }

    /** Auto-crafter blocks count too. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        ItemStack result = event.getResult();
        int limit = limitFor(result);
        if (limit >= 0 && !data.tryReserve(result.getType(), result.getAmount(), limit)) {
            event.setCancelled(true);
        }
    }

    private boolean anyRestricted(List<HumanEntity> viewers) {
        for (HumanEntity viewer : viewers) {
            if (viewer instanceof Player player && !rules.exempt(player, Perms.Category.CAPS)) {
                return true;
            }
        }
        return false;
    }
}

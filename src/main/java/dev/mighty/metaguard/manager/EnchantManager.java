package dev.mighty.metaguard.manager;

import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.EnchantUtil;
import dev.mighty.metaguard.util.Perms;
import dev.mighty.metaguard.util.Text;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Lowers (or removes) enchantments above the configured level caps. */
public final class EnchantManager {

    private final Settings settings;
    private final Messages messages;
    private final RuleCheck rules;

    public EnchantManager(Settings settings, Messages messages, RuleCheck rules) {
        this.settings = settings;
        this.messages = messages;
        this.rules = rules;
    }

    public boolean active() {
        return settings.enchantCapsEnabled() && !settings.enchantCaps().isEmpty();
    }

    public boolean isExempt(Player player) {
        return !active() || rules.exempt(player, Perms.Category.ENCHANTS);
    }

    /** One change made by {@link #clamp}. newLevel 0 = removed. */
    public record Change(String enchantKey, int newLevel) {
    }

    /**
     * Returns a copy of the stack with every enchantment (and stored book enchantment) at or under its cap,
     * or the same instance if nothing had to change. Changes are added to {@code changes}.
     */
    public ItemStack clamp(ItemStack stack, List<Change> changes) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta() || !active()) {
            return stack;
        }
        ItemMeta meta = stack.getItemMeta();
        boolean changed = false;

        for (Map.Entry<Enchantment, Integer> entry : meta.getEnchants().entrySet()) {
            String key = EnchantUtil.keyOf(entry.getKey());
            int cap = settings.enchantCap(key);
            if (cap >= 0 && entry.getValue() > cap) {
                meta.removeEnchant(entry.getKey());
                if (cap > 0) {
                    meta.addEnchant(entry.getKey(), cap, true);
                }
                changes.add(new Change(key, cap));
                changed = true;
            }
        }
        if (meta instanceof EnchantmentStorageMeta book) {
            for (Map.Entry<Enchantment, Integer> entry : book.getStoredEnchants().entrySet()) {
                String key = EnchantUtil.keyOf(entry.getKey());
                int cap = settings.enchantCap(key);
                if (cap >= 0 && entry.getValue() > cap) {
                    book.removeStoredEnchant(entry.getKey());
                    if (cap > 0) {
                        book.addStoredEnchant(entry.getKey(), cap, true);
                    }
                    changes.add(new Change(key, cap));
                    changed = true;
                }
            }
        }
        if (!changed) {
            return stack;
        }
        ItemStack copy = stack.clone();
        copy.setItemMeta(meta);
        return copy;
    }

    /** Clamps one inventory slot. Must run on the player's thread. */
    public void clampSlot(Player player, int slot) {
        if (isExempt(player)) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        ItemStack stack = inventory.getItem(slot);
        List<Change> changes = new ArrayList<>();
        ItemStack result = clamp(stack, changes);
        if (result != stack) {
            inventory.setItem(slot, result);
            notify(player, result, changes);
        }
    }

    /** Clamps the armor slots, both hands. Must run on the player's thread. */
    public void clampEquipped(Player player) {
        if (isExempt(player)) {
            return;
        }
        clampSlot(player, player.getInventory().getHeldItemSlot());
        for (int slot = 36; slot <= 40; slot++) {
            clampSlot(player, slot);
        }
    }

    /** Clamps every slot of the player's inventory. Must run on the player's thread. */
    public void clampAll(Player player) {
        if (isExempt(player)) {
            return;
        }
        for (int slot = 0; slot <= 40; slot++) {
            clampSlot(player, slot);
        }
    }

    public void notify(Player player, ItemStack item, List<Change> changes) {
        if (changes.isEmpty()) {
            return;
        }
        Change first = changes.get(0);
        String key = first.newLevel() > 0 ? "enchant-lowered" : "enchant-removed";
        player.sendActionBar(Text.mm(messages.raw(key),
                Messages.item(Text.pretty(item.getType())),
                Messages.value("enchant", EnchantUtil.pretty(first.enchantKey())),
                Messages.value("level", EnchantUtil.roman(first.newLevel()))));
    }
}

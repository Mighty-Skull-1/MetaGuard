package dev.mighty.metaguard.manager;

import dev.mighty.metaguard.config.BanType;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.Perms;
import dev.mighty.metaguard.util.Text;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Answers "is this banned?" and strips banned armor. */
public final class BanManager {

    private final Settings settings;
    private final Messages messages;
    private final RuleCheck rules;

    public BanManager(Settings settings, Messages messages, RuleCheck rules) {
        this.settings = settings;
        this.messages = messages;
        this.rules = rules;
    }

    public boolean isExempt(Player player) {
        return rules.exempt(player, Perms.Category.BANS);
    }

    /** True if the item can't be crafted, equipped or used. */
    public boolean isBannedItem(ItemStack stack) {
        return stack != null && !stack.getType().isAir() && settings.bannedItems().contains(stack.getType());
    }

    public boolean isBannedItem(Material material) {
        return material != null && settings.bannedItems().contains(material);
    }

    public boolean crystalsBanned() {
        return settings.isBanned(BanType.END_CRYSTALS);
    }

    public boolean anchorsBanned() {
        return settings.isBanned(BanType.RESPAWN_ANCHORS);
    }

    /** True when an end crystal may still go here to respawn the dragon. */
    public boolean isDragonRespawnSpot(Block clicked) {
        return settings.allowDragonRespawnCrystals()
                && clicked != null
                && clicked.getWorld().getEnvironment() == World.Environment.THE_END
                && clicked.getType() == Material.BEDROCK;
    }

    public void notifyBanned(Player player, Material material) {
        messages.sendThrottled(player, "item-banned", Messages.item(Text.pretty(material)));
    }

    /** Takes banned armor off the player. Must run on the player's thread. */
    public void stripBannedArmor(Player player) {
        if (isExempt(player)) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        ItemStack[] armor = inventory.getArmorContents();
        List<ItemStack> taken = new ArrayList<>();
        for (int i = 0; i < armor.length; i++) {
            if (isBannedItem(armor[i])) {
                taken.add(armor[i]);
                armor[i] = null;
            }
        }
        if (taken.isEmpty()) {
            return;
        }
        inventory.setArmorContents(armor);
        Map<Integer, ItemStack> leftovers = inventory.addItem(taken.toArray(new ItemStack[0]));
        for (ItemStack leftover : leftovers.values()) {
            player.getWorld().dropItem(player.getLocation(), leftover);
        }
        for (ItemStack stack : taken) {
            messages.sendThrottled(player, "armor-removed", 500L, Messages.item(Text.pretty(stack.getType())));
        }
    }
}

package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.BanType;
import dev.mighty.metaguard.config.CooldownType;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.preset.Preset;
import dev.mighty.metaguard.preset.PresetProfile;
import dev.mighty.metaguard.util.EnchantUtil;
import dev.mighty.metaguard.util.ItemBuilder;
import dev.mighty.metaguard.util.MaterialUtil;
import dev.mighty.metaguard.util.Text;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Read-only 54-slot preview of the gear and rules a preset allows.
 * Row 1: info + armor + offhand. Row 2: rule panes. Row 3: PvP hotbar.
 * Row 4: extra consumables. Row 5: banned items. Row 6: navigation.
 */
public final class KitPreviewMenu extends Menu {

    private static final String BANNED_LINE = "<red><bold>✖ BANNED in this preset";

    private final PresetProfile profile;
    private final String presetName;
    private final List<String> summary;
    private final Material offhandIcon;
    private final Material presetIcon;
    private final Preset preset;
    private final boolean adminMode;
    private final Supplier<Menu> back;

    /** Admin preview of a preset (with Back and Apply buttons). */
    public static KitPreviewMenu forPreset(MetaGuard plugin, Player viewer, Preset preset, Supplier<Menu> back) {
        return new KitPreviewMenu(plugin, viewer, preset.profile(), preset.displayName(), preset.summary(),
                preset.offhand(), preset.icon(), preset, true, back);
    }

    /** Read-only preview of the rules the server is using right now. */
    public static KitPreviewMenu forActiveRules(MetaGuard plugin, Player viewer, Supplier<Menu> back) {
        Preset active = plugin.presets().active();
        PresetProfile live = PresetProfile.capture(plugin.settings());
        String name = active != null ? active.displayName() : "Server Rules";
        List<String> summary = active != null
                ? List.of("<gray>Active preset: <white>" + active.displayName(), "<gray>Shows the live server rules.")
                : List.of("<gray>Shows the live server rules.");
        Material offhand = active != null ? active.offhand() : Material.TOTEM_OF_UNDYING;
        Material icon = active != null ? active.icon() : Material.SHIELD;
        return new KitPreviewMenu(plugin, viewer, live, name, summary, offhand, icon, null, false, back);
    }

    private KitPreviewMenu(MetaGuard plugin, Player viewer, PresetProfile profile, String presetName,
                           List<String> summary, Material offhandIcon, Material presetIcon, Preset preset,
                           boolean adminMode, Supplier<Menu> back) {
        super(plugin, viewer, 6, "<dark_gray>Kit Preview <gray>» <dark_gray>" + presetName);
        this.profile = profile;
        this.presetName = presetName;
        this.summary = summary;
        this.offhandIcon = offhandIcon;
        this.presetIcon = presetIcon;
        this.preset = preset;
        this.adminMode = adminMode;
        this.back = back;
    }

    @Override
    protected boolean adminOnly() {
        return adminMode;
    }

    @Override
    protected void draw() {
        ItemStack pane = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
        for (int slot = 0; slot < size(); slot++) {
            set(slot, pane);
        }
        List<ItemStack> banned = new ArrayList<>();
        drawInfoAndArmor();
        drawRules();
        drawHotbar(banned);
        drawExtras(banned);
        drawBanned(banned);
        drawNavigation();
    }

    // =====================================================================
    // Row 1: info, armor, offhand
    // =====================================================================

    private void drawInfoAndArmor() {
        ItemBuilder info = new ItemBuilder(presetIcon)
                .name("<gold><bold>" + presetName)
                .lore(summary)
                .blank()
                .lore("<gray>Item caps checked: <white>" + plugin.settings().capCheckMode().name())
                .lore("<dark_gray>Read-only preview");
        set(0, info.glow(true).build());

        boolean netheriteBanned = profile.bans.contains(BanType.NETHERITE);
        String tier = netheriteBanned ? "DIAMOND" : "NETHERITE";
        set(2, armor(tier + "_HELMET", "Helmet", "protection", "unbreaking", "mending", "respiration", "aqua_affinity"));
        set(3, armor(tier + "_CHESTPLATE", "Chestplate", "protection", "unbreaking", "mending", "thorns"));
        set(4, armor(tier + "_LEGGINGS", "Leggings", "protection", "blast_protection", "swift_sneak", "unbreaking", "mending"));
        set(5, armor(tier + "_BOOTS", "Boots", "protection", "feather_falling", "depth_strider", "soul_speed", "unbreaking", "mending"));

        Material offhand = offhandIcon;
        if (offhand == Material.TOTEM_OF_UNDYING && profile.capFor(Material.TOTEM_OF_UNDYING) == 0) {
            offhand = Material.SHIELD;
        }
        set(7, consumable(offhand, "Offhand"));
    }

    private ItemStack armor(String materialName, String slotName, String... enchantKeys) {
        Material material = MaterialUtil.resolveOr(materialName, Material.IRON_CHESTPLATE);
        String tierName = materialName.startsWith("DIAMOND") ? "Diamond" : "Netherite";
        ItemBuilder builder = new ItemBuilder(material)
                .name("<aqua>" + slotName + " <gray>(max: <white>" + tierName + "<gray>)")
                .lore("<gray>Best allowed enchantments:");
        builder.lore(enchantLines(enchantKeys));
        return builder.glow(true).build();
    }

    /** "Sharpness: V", "Protection: III (capped)" or "✖ Thorns: banned" for each known enchantment. */
    private List<String> enchantLines(String... keys) {
        List<String> lines = new ArrayList<>();
        for (String key : keys) {
            Enchantment enchantment = EnchantUtil.byKey(key);
            if (enchantment == null) {
                continue;
            }
            int vanillaMax = enchantment.getMaxLevel();
            int cap = profile.enchantCapFor(key);
            String name = EnchantUtil.pretty(key);
            if (cap == 0) {
                lines.add("<red>✖ " + name + ": banned");
            } else if (cap > 0 && cap < vanillaMax) {
                lines.add("<yellow>" + name + ": <white>" + EnchantUtil.roman(cap) + " <dark_gray>(capped)");
            } else {
                lines.add("<gray>" + name + ": <white>" + EnchantUtil.roman(vanillaMax));
            }
        }
        return lines;
    }

    // =====================================================================
    // Row 2: rules
    // =====================================================================

    private void drawRules() {
        set(9, rule(profile.combatEnabled, "Combat Tag",
                profile.combatEnabled ? "<white>" + profile.combatSeconds + "s" : "<gray>Off"));
        set(10, rule(profile.combatEnabled && profile.blockElytra, "Elytra in Combat",
                profile.combatEnabled && profile.blockElytra ? "<red>Locked" : "<green>Allowed"));
        set(11, rule(profile.combatEnabled && profile.blockFireworks, "Firework Boost in Combat",
                profile.combatEnabled && profile.blockFireworks ? "<red>Locked" : "<green>Allowed"));
        set(12, rule(profile.combatEnabled && profile.blockRiptide, "Riptide in Combat",
                profile.combatEnabled && profile.blockRiptide ? "<red>Locked" : "<green>Allowed"));
        set(13, rule(profile.maceCapEnabled, "Mace Damage Cap",
                profile.maceCapEnabled ? "<white>" + profile.maceCap + " damage" : "<gray>Off"));
        set(14, rule(profile.explosionCapEnabled, "Explosion Damage Cap",
                profile.explosionCapEnabled ? "<white>" + profile.explosionCap + " damage" : "<gray>Off"));
        set(15, rule(profile.invisibleKills, "Invisible Kills",
                profile.invisibleKills ? "<white>Killer name hidden" : "<gray>Off"));
        set(16, rule(profile.explosionProofItems, "Explosion-Proof Items",
                profile.explosionProofItems ? "<white>Loot survives explosions" : "<gray>Off"));
        set(17, rule(profile.villagerRestock, "Villager Restock",
                profile.villagerRestock ? "<white>Instant, no price rises" : "<gray>Off"));
    }

    private static ItemStack rule(boolean on, String name, String value) {
        return new ItemBuilder(on ? Material.LIME_STAINED_GLASS_PANE : Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                .name((on ? "<green>" : "<gray>") + name)
                .lore("<gray>Now: " + value)
                .build();
    }

    // =====================================================================
    // Row 3: PvP hotbar
    // =====================================================================

    private void drawHotbar(List<ItemStack> banned) {
        boolean netheriteBanned = profile.bans.contains(BanType.NETHERITE);
        String tier = netheriteBanned ? "DIAMOND" : "NETHERITE";

        set(18, weapon(tier + "_SWORD", "Sword", banned, "sharpness", "fire_aspect", "knockback", "looting", "sweeping_edge", "unbreaking", "mending"));
        set(19, weapon(tier + "_AXE", "Axe", banned, "sharpness", "efficiency", "unbreaking", "mending"));

        Material mace = MaterialUtil.resolve("MACE");
        if (mace != null && !profile.isItemBanned(mace)) {
            set(20, weapon("MACE", "Mace", banned, "density", "breach", "wind_burst", "unbreaking", "mending"));
        } else {
            if (mace != null) {
                banned.add(bannedIcon(mace, "Mace"));
            }
            set(20, weapon("BOW", "Bow", banned, "power", "punch", "flame", "infinity", "unbreaking"));
        }

        if (profile.bans.contains(BanType.END_CRYSTALS)) {
            set(21, weapon("CROSSBOW", "Crossbow", banned, "quick_charge", "multishot", "piercing", "unbreaking"));
        } else {
            set(21, consumable(Material.END_CRYSTAL, "End Crystal"));
        }

        hotbarItem(22, "ENDER_PEARL", banned);
        hotbarItem(23, "COBWEB", banned);
        hotbarItem(24, "WIND_CHARGE", banned);
        hotbarItem(25, "GOLDEN_APPLE", banned);
        hotbarItem(26, "EXPERIENCE_BOTTLE", banned);
    }

    private ItemStack weapon(String materialName, String label, List<ItemStack> banned, String... enchantKeys) {
        Material material = MaterialUtil.resolveOr(materialName, Material.IRON_SWORD);
        if (profile.isItemBanned(material)) {
            banned.add(bannedIcon(material, label));
            return notAllowed(label);
        }
        return new ItemBuilder(material)
                .name("<aqua>" + label)
                .lore("<gray>Best allowed enchantments:")
                .lore(enchantLines(enchantKeys))
                .glow(true)
                .build();
    }

    private void hotbarItem(int slot, String materialName, List<ItemStack> banned) {
        Material material = MaterialUtil.resolve(materialName);
        if (material == null) {
            return;
        }
        if (profile.isItemBanned(material)) {
            banned.add(bannedIcon(material, Text.pretty(material)));
            set(slot, notAllowed(Text.pretty(material)));
            return;
        }
        set(slot, consumable(material, Text.pretty(material)));
    }

    /** Item shown at its capped stack size, with "Max Allowed | Cooldown" lore. */
    private ItemStack consumable(Material material, String label) {
        int cap = profile.capFor(material);
        CooldownType cooldownType = cooldownFor(material);
        int cooldown = cooldownType == null ? 0 : profile.cooldownFor(cooldownType);
        String max = cap < 0 ? "<green>Unlimited" : cap == 0 ? "<red>0 (not allowed)" : "<white>" + cap;
        String cd = cooldown > 0 ? "<white>" + Text.seconds(cooldown) : "<green>None";
        int shown = cap > 0 ? cap : cap == 0 ? 1 : material.getMaxStackSize();
        return new ItemBuilder(material)
                .amount(shown)
                .name("<yellow>" + label)
                .lore("<gray>Max Allowed: " + max + " <dark_gray>| <gray>Cooldown: " + cd)
                .build();
    }

    private static CooldownType cooldownFor(Material material) {
        for (CooldownType type : CooldownType.values()) {
            if (type.material() == material) {
                return type;
            }
        }
        return null;
    }

    private static ItemStack notAllowed(String label) {
        return new ItemBuilder(Material.RED_STAINED_GLASS_PANE)
                .name("<red>" + label)
                .lore("<gray>Not allowed in this preset.")
                .lore("<gray>See the banned row below.")
                .build();
    }

    // =====================================================================
    // Row 4: extra consumables / utilities
    // =====================================================================

    private void drawExtras(List<ItemStack> banned) {
        set(27, potion(PotionType.STRONG_STRENGTH, "Splash Strength II"));
        set(28, potion(PotionType.STRONG_SWIFTNESS, "Splash Speed II"));
        set(29, potion(PotionType.STRONG_HEALING, "Splash Healing II"));
        hotbarItem(30, "ENCHANTED_GOLDEN_APPLE", banned);
        hotbarItem(31, "CHORUS_FRUIT", banned);

        Material trident = Material.TRIDENT;
        if (profile.isItemBanned(trident)) {
            banned.add(bannedIcon(trident, "Trident"));
            set(32, notAllowed("Trident"));
        } else {
            ItemBuilder builder = new ItemBuilder(trident).name("<aqua>Trident")
                    .lore("<gray>Best allowed enchantments:")
                    .lore(enchantLines("riptide", "loyalty", "impaling", "channeling"));
            int riptideCd = profile.cooldownFor(CooldownType.RIPTIDE);
            if (riptideCd > 0) {
                builder.lore("<gray>Riptide cooldown: <white>" + Text.seconds(riptideCd));
            }
            set(32, builder.glow(true).build());
        }

        if (profile.bans.contains(BanType.END_CRYSTALS)) {
            banned.add(bannedIcon(Material.END_CRYSTAL, "End Crystals"));
        } else {
            set(33, new ItemBuilder(Material.OBSIDIAN).amount(64).name("<yellow>Obsidian")
                    .lore("<gray>Crystals are allowed.").build());
        }
        if (profile.bans.contains(BanType.RESPAWN_ANCHORS)) {
            banned.add(bannedIcon(Material.RESPAWN_ANCHOR, "Respawn Anchors (outside Nether)"));
        } else {
            set(34, new ItemBuilder(Material.RESPAWN_ANCHOR).amount(64).name("<yellow>Respawn Anchor")
                    .lore("<gray>Anchor PvP is allowed.").build());
            set(35, new ItemBuilder(Material.GLOWSTONE).amount(64).name("<yellow>Glowstone")
                    .lore("<gray>For charging anchors.").build());
        }
    }

    private ItemStack potion(PotionType type, String label) {
        Material splash = MaterialUtil.resolveOr("SPLASH_POTION", Material.POTION);
        return new ItemBuilder(splash).potion(type).name("<light_purple>" + label)
                .lore("<gray>Allowed.").build();
    }

    // =====================================================================
    // Row 5: banned items
    // =====================================================================

    private void drawBanned(List<ItemStack> banned) {
        for (BanType type : profile.bans) {
            if (type == BanType.NETHERITE) {
                banned.add(bannedIcon(type.icon(), "Netherite Armor & Tools"));
            } else if (type == BanType.TIPPED_ARROWS || type == BanType.TNT_MINECARTS) {
                banned.add(bannedIcon(type.icon(), type.displayName()));
            }
        }
        for (Material material : MaterialUtil.resolveAll(profile.customBans)) {
            if (banned.stream().noneMatch(stack -> stack.getType() == material)) {
                banned.add(bannedIcon(material, Text.pretty(material)));
            }
        }
        if (profile.enchantCapsEnabled) {
            profile.enchantCaps.forEach((key, level) -> {
                if (level == 0) {
                    banned.add(new ItemBuilder(Material.ENCHANTED_BOOK)
                            .name("<red>" + EnchantUtil.pretty(key) + " enchantment")
                            .lore(BANNED_LINE).build());
                }
            });
        }

        if (banned.isEmpty()) {
            set(40, new ItemBuilder(Material.LIME_STAINED_GLASS_PANE).name("<green>Nothing is banned")
                    .lore("<gray>Every item is allowed in this preset.").build());
            return;
        }
        int shown = Math.min(banned.size(), 9);
        for (int i = 0; i < shown; i++) {
            if (i == 8 && banned.size() > 9) {
                set(44, new ItemBuilder(Material.BARRIER).name("<red>+" + (banned.size() - 8) + " more banned")
                        .lore("<gray>Admins: see /mg status").build());
                break;
            }
            set(36 + i, banned.get(i));
        }
    }

    private static ItemStack bannedIcon(Material material, String label) {
        return new ItemBuilder(material).name("<red>" + label).lore(BANNED_LINE).build();
    }

    // =====================================================================
    // Row 6: navigation
    // =====================================================================

    private void drawNavigation() {
        if (back != null) {
            backButton(45, back);
        }
        if (adminMode && preset != null) {
            set(49, new ItemBuilder(Material.LIME_CONCRETE)
                    .name("<green><bold>Apply This Preset")
                    .lore("<gray>Replaces the current rules with")
                    .lore("<white>" + presetName + "<gray>. Asks to confirm.")
                    .build(), e -> new ConfirmMenu(plugin, viewer,
                    "<dark_gray>Apply <dark_purple>" + presetName + "<dark_gray>?",
                    new ItemBuilder(preset.icon()).name("<light_purple>" + presetName).lore(preset.summary()).build(),
                    "Apply " + presetName + " and save config.yml.",
                    () -> {
                        plugin.presets().apply(preset);
                        plugin.messages().send(viewer, "preset-applied", Messages.value("preset", presetName));
                        new PresetsMenu(plugin, viewer).open();
                    },
                    () -> KitPreviewMenu.forPreset(plugin, viewer, preset, back)).open());
        }
        closeButton(53);
    }
}

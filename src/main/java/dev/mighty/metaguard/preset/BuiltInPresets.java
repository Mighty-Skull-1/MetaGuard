package dev.mighty.metaguard.preset;

import dev.mighty.metaguard.config.BanType;
import dev.mighty.metaguard.config.CooldownType;

import java.util.List;

/** The 9 built-in SMP presets, plus the "Reset to Vanilla" profile. */
public final class BuiltInPresets {

    private BuiltInPresets() {
    }

    /** Everything off: no caps, bans, cooldowns, enchant/damage caps or utilities. Combat tagger off. */
    public static PresetProfile vanillaProfile() {
        return new PresetProfile().combat(false, 15, false);
    }

    public static Preset vanilla() {
        return new Preset("vanilla", "Reset to Vanilla", "GRASS_BLOCK", List.of(
                "<gray>• Clears every cap, ban and cooldown",
                "<gray>• Clears enchant and damage caps",
                "<gray>• Turns utilities and the combat tagger off"),
                "TOTEM_OF_UNDYING", vanillaProfile(), true);
    }

    public static List<Preset> all() {
        return List.of(lifesteal(), donut(), unstable(), blissInfuse(), netheritePot(),
                maceSmp(), cpvp(), diamondSmp(), vanillaPlus());
    }

    private static Preset lifesteal() {
        PresetProfile p = new PresetProfile()
                .cap("TOTEM_OF_UNDYING", 2).cap("ENDER_PEARL", 16).cap("WIND_CHARGE", 16).cap("COBWEB", 8)
                .enchant("protection", 4).enchant("sharpness", 5)
                .maceCap(14.0)
                .combat(true, 15, true)
                .utilities(true, false, true);
        return new Preset("lifesteal", "Lifesteal SMP", "NETHER_STAR", List.of(
                "<gray>• Prot 4 Netherite, Sharp 5 sword",
                "<gray>• Cap: 2 Totems, 16 Pearls, 16 Wind Charges, 8 Cobwebs",
                "<gray>• Mace damage cap: <white>14.0",
                "<gray>• Elytra locked in combat",
                "<gray>• Invisible kills + explosion-proof items"),
                "TOTEM_OF_UNDYING", p, true);
    }

    private static Preset donut() {
        PresetProfile p = new PresetProfile()
                .cap("TOTEM_OF_UNDYING", 4).cap("ENDER_PEARL", 16)
                .enchant("protection", 4)
                .explosionCap(12.0)
                .combat(true, 15, false)
                .utilities(false, true, true);
        return new Preset("donutsmp", "DonutSMP Style", "CAKE", List.of(
                "<gray>• Prot 4 Netherite",
                "<gray>• Cap: 4 Totems, 16 Pearls",
                "<gray>• Crystals & Anchors allowed",
                "<gray>• Explosion damage cap: <white>12.0",
                "<gray>• Instant villager restock + explosion-proof items"),
                "TOTEM_OF_UNDYING", p, true);
    }

    private static Preset unstable() {
        PresetProfile p = new PresetProfile()
                .enchant("protection", 4)
                .maceCap(18.0)
                .combat(true, 15, false)
                .utilities(true, false, false);
        return new Preset("unstable", "Unstable SMP Style", "TNT", List.of(
                "<gray>• High-stakes, chaotic SMP",
                "<gray>• Prot 4 Netherite",
                "<gray>• Mace damage cap: <white>18.0",
                "<gray>• Crystals, Anchors, Cobwebs, Wind Charges allowed",
                "<gray>• Invisible kills ON, explosion-proof items OFF"),
                "TOTEM_OF_UNDYING", p, true);
    }

    private static Preset blissInfuse() {
        PresetProfile p = new PresetProfile()
                .cap("TOTEM_OF_UNDYING", 1).cap("ENDER_PEARL", 16)
                .ban(BanType.END_CRYSTALS, BanType.RESPAWN_ANCHORS, BanType.MACE)
                .enchant("protection", 4)
                .combat(true, 15, true);
        return new Preset("bliss-infuse", "Bliss / Infuse SMP", "AMETHYST_SHARD", List.of(
                "<gray>• Ability-SMP friendly",
                "<gray>• Prot 4 Netherite",
                "<gray>• Cap: 1 Totem (offhand free for gems), 16 Pearls",
                "<gray>• Ban: End Crystals, Respawn Anchors, Mace",
                "<gray>• Elytra locked in combat"),
                "TOTEM_OF_UNDYING", p, true);
    }

    private static Preset netheritePot() {
        PresetProfile p = new PresetProfile()
                .cap("TOTEM_OF_UNDYING", 2).cap("ENDER_PEARL", 16)
                .ban(BanType.END_CRYSTALS, BanType.RESPAWN_ANCHORS, BanType.MACE)
                .enchant("protection", 4).enchant("sharpness", 5).enchant("thorns", 0)
                .combat(true, 15, true);
        return new Preset("netherite-pot", "Competitive / Netherite Pot", "NETHERITE_SWORD", List.of(
                "<gray>• Tier-list standard",
                "<gray>• Prot 4 Netherite, Sharp 5 sword, Shield",
                "<gray>• Thorns banned",
                "<gray>• Cap: 2 Totems, 16 Pearls",
                "<gray>• Ban: End Crystals, Respawn Anchors, Mace",
                "<gray>• Elytra locked in combat"),
                "SHIELD", p, true);
    }

    private static Preset maceSmp() {
        PresetProfile p = new PresetProfile()
                .cap("WIND_CHARGE", 32).cap("ENDER_PEARL", 16).cap("TOTEM_OF_UNDYING", 2)
                .ban(BanType.END_CRYSTALS, BanType.RESPAWN_ANCHORS)
                .enchant("protection", 4).enchant("feather_falling", 4).enchant("breach", 2).enchant("density", 3)
                .maceCap(16.0)
                .cooldown(CooldownType.MACE_SMASH, 10)
                .combat(true, 15, true);
        return new Preset("mace-smp", "Mace / Trial SMP", "MACE", List.of(
                "<gray>• 1.21+ vertical meta",
                "<gray>• Prot 4 + Feather Falling 4",
                "<gray>• Mace allowed: Breach 2, Density 3",
                "<gray>• Mace damage cap <white>16.0</white>, 10s smash cooldown",
                "<gray>• Cap: 32 Wind Charges, 16 Pearls, 2 Totems",
                "<gray>• Ban: End Crystals, Respawn Anchors",
                "<gray>• Elytra locked in combat"),
                "TOTEM_OF_UNDYING", p, true);
    }

    private static Preset cpvp() {
        PresetProfile p = new PresetProfile()
                .cap("TOTEM_OF_UNDYING", 6).cap("ENDER_PEARL", 16)
                .enchant("protection", 4).enchant("blast_protection", 4)
                .combat(true, 15, false)
                .utilities(false, false, true);
        return new Preset("cpvp", "Crystal PvP / Anarchy", "END_CRYSTAL", List.of(
                "<gray>• Prot 4 + Blast Prot 4 leggings",
                "<gray>• End Crystals, Obsidian, Anchors, Glowstone allowed",
                "<gray>• Cap: 6 Totems, 16 Pearls",
                "<gray>• No explosion cap",
                "<gray>• Explosion-proof items"),
                "TOTEM_OF_UNDYING", p, true);
    }

    private static Preset diamondSmp() {
        PresetProfile p = new PresetProfile()
                .cap("TOTEM_OF_UNDYING", 1).cap("ENDER_PEARL", 16)
                .ban(BanType.NETHERITE, BanType.END_CRYSTALS, BanType.RESPAWN_ANCHORS, BanType.MACE)
                .enchant("protection", 3).enchant("sharpness", 4)
                .combat(true, 15, true);
        return new Preset("diamond-smp", "Early-Game / Diamond SMP", "DIAMOND_CHESTPLATE", List.of(
                "<gray>• Season-start meta",
                "<gray>• Ban: Netherite, End Crystals, Anchors, Mace",
                "<gray>• Enchant caps: Protection 3, Sharpness 4",
                "<gray>• Cap: 1 Totem, 16 Pearls",
                "<gray>• Elytra locked in combat"),
                "TOTEM_OF_UNDYING", p, true);
    }

    private static Preset vanillaPlus() {
        PresetProfile p = new PresetProfile()
                .combat(false, 15, false)
                .utilities(false, true, true);
        return new Preset("vanilla-plus", "Vanilla+ Chill SMP", "OAK_SAPLING", List.of(
                "<gray>• No item bans or caps",
                "<gray>• Instant villager restock",
                "<gray>• Explosion-proof items",
                "<gray>• Combat restrictions off"),
                "TOTEM_OF_UNDYING", p, true);
    }
}

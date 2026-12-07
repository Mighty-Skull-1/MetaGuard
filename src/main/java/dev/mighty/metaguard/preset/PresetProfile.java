package dev.mighty.metaguard.preset;

import dev.mighty.metaguard.config.BanType;
import dev.mighty.metaguard.config.CooldownType;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.EnchantUtil;
import dev.mighty.metaguard.util.MaterialUtil;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * A full snapshot of every rule a preset controls.
 * Used to apply presets, save custom presets and draw kit previews without applying anything.
 * Not part of a profile: disabled worlds, check mode, global craft limits and display options.
 */
public final class PresetProfile {

    // Item caps (material name -> limit). Items not listed are unlimited.
    public final Map<String, Integer> caps = new LinkedHashMap<>();

    // Bans
    public final Set<BanType> bans = EnumSet.noneOf(BanType.class);
    public final Set<String> customBans = new LinkedHashSet<>();
    public boolean allowDragonRespawnCrystals = true;

    // Cooldowns (seconds)
    public final Map<CooldownType, Integer> cooldowns = new EnumMap<>(CooldownType.class);

    // Combat
    public boolean combatEnabled = true;
    public int combatSeconds = 15;
    public boolean blockElytra;
    public boolean blockFireworks;
    public boolean blockRiptide;

    // Enchant caps (key -> max level, 0 = banned)
    public boolean enchantCapsEnabled;
    public final Map<String, Integer> enchantCaps = new TreeMap<>();

    // Damage caps
    public boolean maceCapEnabled;
    public double maceCap = 14.0;
    public boolean explosionCapEnabled;
    public double explosionCap = 12.0;

    // Utilities
    public boolean invisibleKills;
    public boolean villagerRestock;
    public boolean explosionProofItems;

    // ------------------------------------------------------------------ builder helpers

    public PresetProfile cap(String material, int limit) {
        caps.put(material, limit);
        return this;
    }

    public PresetProfile ban(BanType... types) {
        bans.addAll(List.of(types));
        return this;
    }

    public PresetProfile cooldown(CooldownType type, int seconds) {
        cooldowns.put(type, seconds);
        return this;
    }

    public PresetProfile enchant(String key, int level) {
        enchantCapsEnabled = true;
        enchantCaps.put(EnchantUtil.normalize(key), level);
        return this;
    }

    public PresetProfile combat(boolean enabled, int seconds, boolean elytra) {
        combatEnabled = enabled;
        combatSeconds = seconds;
        blockElytra = elytra;
        return this;
    }

    public PresetProfile maceCap(double max) {
        maceCapEnabled = true;
        maceCap = max;
        return this;
    }

    public PresetProfile explosionCap(double max) {
        explosionCapEnabled = true;
        explosionCap = max;
        return this;
    }

    public PresetProfile utilities(boolean invisible, boolean restock, boolean explosionProof) {
        invisibleKills = invisible;
        villagerRestock = restock;
        explosionProofItems = explosionProof;
        return this;
    }

    // ------------------------------------------------------------------ queries used by kit previews

    public int capFor(Material material) {
        Integer limit = caps.get(material.name());
        return limit == null ? Settings.UNLIMITED : limit;
    }

    public int cooldownFor(CooldownType type) {
        return cooldowns.getOrDefault(type, 0);
    }

    /** Max level allowed for an enchantment: -1 = no cap (vanilla max), 0 = banned. */
    public int enchantCapFor(String key) {
        if (!enchantCapsEnabled) {
            return -1;
        }
        Integer value = enchantCaps.get(EnchantUtil.normalize(key));
        return value == null ? -1 : value;
    }

    /** All materials this profile bans from being crafted, equipped or used. */
    public Set<Material> bannedItems() {
        Set<Material> out = new LinkedHashSet<>();
        for (BanType type : bans) {
            if (type.isItemBan()) {
                out.addAll(type.materials());
            }
        }
        out.addAll(MaterialUtil.resolveAll(customBans));
        return out;
    }

    public boolean isItemBanned(Material material) {
        return material != null && bannedItems().contains(material);
    }

    // ------------------------------------------------------------------ settings <-> profile

    /** Copies the live server settings into a new profile. */
    public static PresetProfile capture(Settings s) {
        PresetProfile p = new PresetProfile();
        s.activeCaps().forEach((material, limit) -> p.caps.put(material.name(), limit));
        for (BanType type : BanType.values()) {
            if (s.isBanned(type)) {
                p.bans.add(type);
            }
        }
        s.customBans().stream().map(Material::name).sorted().forEach(p.customBans::add);
        p.allowDragonRespawnCrystals = s.allowDragonRespawnCrystals();
        p.cooldowns.putAll(s.activeCooldowns());
        p.combatEnabled = s.combatEnabled();
        p.combatSeconds = s.combatSeconds();
        p.blockElytra = s.combatBlockElytra();
        p.blockFireworks = s.combatBlockFireworks();
        p.blockRiptide = s.combatBlockRiptide();
        p.enchantCapsEnabled = s.enchantCapsEnabled();
        p.enchantCaps.putAll(s.enchantCaps());
        p.maceCapEnabled = s.maceCapEnabled();
        p.maceCap = s.maceCap();
        p.explosionCapEnabled = s.explosionCapEnabled();
        p.explosionCap = s.explosionCap();
        p.invisibleKills = s.invisibleKills();
        p.villagerRestock = s.villagerRestock();
        p.explosionProofItems = s.explosionProofItems();
        return p;
    }

    /** Replaces the live settings with this profile. Listed items in the caps menu are kept (as unlimited). */
    public void applyTo(Settings s) {
        s.setCapsEnabled(true);
        s.resetCaps();
        for (Map.Entry<String, Integer> entry : caps.entrySet()) {
            Material material = MaterialUtil.resolve(entry.getKey());
            if (material != null) {
                s.setCap(material, entry.getValue());
            }
        }
        s.resetBans(true);
        for (BanType type : bans) {
            s.setBanned(type, true);
        }
        s.setCustomBans(MaterialUtil.resolveAll(customBans));
        s.setAllowDragonRespawnCrystals(allowDragonRespawnCrystals);
        s.resetCooldowns();
        cooldowns.forEach(s::setCooldown);
        s.setCombatEnabled(combatEnabled);
        s.setCombatSeconds(combatSeconds);
        s.setCombatBlockElytra(blockElytra);
        s.setCombatBlockFireworks(blockFireworks);
        s.setCombatBlockRiptide(blockRiptide);
        s.setEnchantCapsEnabled(enchantCapsEnabled);
        s.setEnchantCaps(enchantCaps);
        s.setMaceCapEnabled(maceCapEnabled);
        s.setMaceCap(maceCap);
        s.setExplosionCapEnabled(explosionCapEnabled);
        s.setExplosionCap(explosionCap);
        s.setInvisibleKills(invisibleKills);
        s.setVillagerRestock(villagerRestock);
        s.setExplosionProofItems(explosionProofItems);
    }

    // ------------------------------------------------------------------ presets.yml

    public void save(ConfigurationSection section) {
        section.set("caps", null);
        ConfigurationSection capSection = section.createSection("caps");
        caps.forEach(capSection::set);
        List<String> banKeys = new ArrayList<>();
        bans.forEach(type -> banKeys.add(type.key()));
        section.set("bans", banKeys);
        section.set("custom-bans", new ArrayList<>(customBans));
        section.set("allow-dragon-respawn-crystals", allowDragonRespawnCrystals);
        section.set("cooldowns", null);
        ConfigurationSection cdSection = section.createSection("cooldowns");
        cooldowns.forEach((type, seconds) -> cdSection.set(type.key(), seconds));
        section.set("combat.enabled", combatEnabled);
        section.set("combat.duration-seconds", combatSeconds);
        section.set("combat.disable-elytra", blockElytra);
        section.set("combat.disable-fireworks", blockFireworks);
        section.set("combat.disable-riptide", blockRiptide);
        section.set("enchant-caps.enabled", enchantCapsEnabled);
        section.set("enchant-caps.limits", null);
        ConfigurationSection enchantSection = section.createSection("enchant-caps.limits");
        enchantCaps.forEach(enchantSection::set);
        section.set("damage-caps.mace.enabled", maceCapEnabled);
        section.set("damage-caps.mace.max-damage", maceCap);
        section.set("damage-caps.explosion.enabled", explosionCapEnabled);
        section.set("damage-caps.explosion.max-damage", explosionCap);
        section.set("utilities.invisible-kills", invisibleKills);
        section.set("utilities.instant-villager-restock", villagerRestock);
        section.set("utilities.explosion-proof-items", explosionProofItems);
    }

    public static PresetProfile load(ConfigurationSection section) {
        PresetProfile p = new PresetProfile();
        ConfigurationSection capSection = section.getConfigurationSection("caps");
        if (capSection != null) {
            for (String key : capSection.getKeys(false)) {
                p.caps.put(key.toUpperCase(java.util.Locale.ROOT), capSection.getInt(key, Settings.UNLIMITED));
            }
        }
        for (String key : section.getStringList("bans")) {
            BanType type = BanType.fromKey(key);
            if (type != null) {
                p.bans.add(type);
            }
        }
        p.customBans.addAll(section.getStringList("custom-bans"));
        p.allowDragonRespawnCrystals = section.getBoolean("allow-dragon-respawn-crystals", true);
        ConfigurationSection cdSection = section.getConfigurationSection("cooldowns");
        if (cdSection != null) {
            for (String key : cdSection.getKeys(false)) {
                CooldownType type = CooldownType.fromKey(key);
                if (type != null) {
                    p.cooldowns.put(type, cdSection.getInt(key, 0));
                }
            }
        }
        p.combatEnabled = section.getBoolean("combat.enabled", true);
        p.combatSeconds = section.getInt("combat.duration-seconds", 15);
        p.blockElytra = section.getBoolean("combat.disable-elytra", false);
        p.blockFireworks = section.getBoolean("combat.disable-fireworks", false);
        p.blockRiptide = section.getBoolean("combat.disable-riptide", false);
        p.enchantCapsEnabled = section.getBoolean("enchant-caps.enabled", false);
        ConfigurationSection enchantSection = section.getConfigurationSection("enchant-caps.limits");
        if (enchantSection != null) {
            for (String key : enchantSection.getKeys(false)) {
                p.enchantCaps.put(EnchantUtil.normalize(key), enchantSection.getInt(key, 0));
            }
        }
        p.maceCapEnabled = section.getBoolean("damage-caps.mace.enabled", false);
        p.maceCap = section.getDouble("damage-caps.mace.max-damage", 14.0);
        p.explosionCapEnabled = section.getBoolean("damage-caps.explosion.enabled", false);
        p.explosionCap = section.getDouble("damage-caps.explosion.max-damage", 12.0);
        p.invisibleKills = section.getBoolean("utilities.invisible-kills", false);
        p.villagerRestock = section.getBoolean("utilities.instant-villager-restock", false);
        p.explosionProofItems = section.getBoolean("utilities.explosion-proof-items", false);
        return p;
    }
}

package dev.mighty.metaguard.config;

import org.bukkit.Material;
import org.bukkit.World;

import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Live, thread-safe settings. Every value read by listeners comes from here.
 * Changes are written to config.yml by {@link ConfigManager#save()}.
 */
public final class Settings {

    public static final int UNLIMITED = -1;
    public static final int MAX_CAP = 2304;
    public static final int MAX_COOLDOWN_SECONDS = 3600;
    public static final int MAX_COMBAT_SECONDS = 300;

    /** Items listed in the caps menu by default. */
    public static final List<String> DEFAULT_CAP_ITEMS = List.of(
            "TOTEM_OF_UNDYING", "ENCHANTED_GOLDEN_APPLE", "GOLDEN_APPLE", "ENDER_PEARL", "WIND_CHARGE", "COBWEB");

    // ---------- General ----------
    private final Set<String> disabledWorlds = ConcurrentHashMap.newKeySet();
    private volatile boolean ignoreCreativeAndSpectator = true;

    // ---------- Item caps ----------
    private volatile boolean capsEnabled = true;
    private volatile ExcessAction excessAction = ExcessAction.DROP;
    private volatile boolean countBundleContents = true;
    private volatile boolean countShulkerContents = true;
    private volatile int capCheckSeconds = 10;
    private final Map<Material, Integer> caps = new ConcurrentHashMap<>();
    private final Map<Material, Integer> lastLimits = new ConcurrentHashMap<>();

    // ---------- Bans ----------
    private final Map<BanType, Boolean> bans = new ConcurrentHashMap<>();
    private volatile boolean allowDragonRespawnCrystals = true;
    private final Set<Material> customBans = ConcurrentHashMap.newKeySet();
    private volatile Set<Material> bannedItems = Set.of();

    // ---------- Cooldowns ----------
    private final Map<CooldownType, Integer> cooldowns = new ConcurrentHashMap<>();
    private volatile boolean cooldownActionBar = true;

    // ---------- Combat ----------
    private volatile boolean combatEnabled = true;
    private volatile int combatSeconds = 15;
    private volatile CombatDisplay combatDisplay = CombatDisplay.ACTIONBAR;
    private volatile boolean combatBlockElytra;
    private volatile boolean combatBlockFireworks;
    private volatile boolean combatBlockRiptide;

    // =====================================================================
    // General
    // =====================================================================

    public boolean isWorldDisabled(World world) {
        return world != null && disabledWorlds.contains(world.getName().toLowerCase(Locale.ROOT));
    }

    public Set<String> disabledWorlds() {
        return Collections.unmodifiableSet(new HashSet<>(disabledWorlds));
    }

    public void setDisabledWorlds(Iterable<String> worlds) {
        disabledWorlds.clear();
        for (String world : worlds) {
            if (world != null && !world.isBlank()) {
                disabledWorlds.add(world.trim().toLowerCase(Locale.ROOT));
            }
        }
    }

    public boolean ignoreCreativeAndSpectator() {
        return ignoreCreativeAndSpectator;
    }

    public void setIgnoreCreativeAndSpectator(boolean value) {
        this.ignoreCreativeAndSpectator = value;
    }

    // =====================================================================
    // Item caps
    // =====================================================================

    public boolean capsEnabled() {
        return capsEnabled;
    }

    public void setCapsEnabled(boolean value) {
        this.capsEnabled = value;
    }

    public ExcessAction excessAction() {
        return excessAction;
    }

    public void setExcessAction(ExcessAction value) {
        this.excessAction = value == null ? ExcessAction.DROP : value;
    }

    public boolean countBundleContents() {
        return countBundleContents;
    }

    public void setCountBundleContents(boolean value) {
        this.countBundleContents = value;
    }

    public boolean countShulkerContents() {
        return countShulkerContents;
    }

    public void setCountShulkerContents(boolean value) {
        this.countShulkerContents = value;
    }

    public int capCheckSeconds() {
        return capCheckSeconds;
    }

    public void setCapCheckSeconds(int value) {
        this.capCheckSeconds = Math.max(0, value);
    }

    /** The cap for a material: -1 when unlimited or not listed. */
    public int cap(Material material) {
        Integer value = caps.get(material);
        return value == null ? UNLIMITED : value;
    }

    public boolean hasCapEntry(Material material) {
        return caps.containsKey(material);
    }

    public void setCap(Material material, int limit) {
        int clamped = limit < 0 ? UNLIMITED : Math.min(limit, MAX_CAP);
        caps.put(material, clamped);
        if (clamped >= 0) {
            lastLimits.put(material, clamped);
        }
    }

    public void removeCap(Material material) {
        caps.remove(material);
        lastLimits.remove(material);
    }

    /** Last real limit, used when switching back from unlimited. */
    public int lastLimit(Material material) {
        return lastLimits.getOrDefault(material, 1);
    }

    /** All listed caps (including unlimited ones), sorted by name. */
    public Map<Material, Integer> allCaps() {
        Map<Material, Integer> sorted = new LinkedHashMap<>();
        caps.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Material::name)))
                .forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return sorted;
    }

    /** Only caps that actually limit something (0 or more), when caps are enabled. */
    public Map<Material, Integer> activeCaps() {
        if (!capsEnabled) {
            return Map.of();
        }
        Map<Material, Integer> active = new LinkedHashMap<>();
        for (Map.Entry<Material, Integer> entry : allCaps().entrySet()) {
            if (entry.getValue() >= 0) {
                active.put(entry.getKey(), entry.getValue());
            }
        }
        return active;
    }

    /** Sets every listed cap to unlimited (keeps the list). */
    public void resetCaps() {
        for (Material material : caps.keySet()) {
            caps.put(material, UNLIMITED);
        }
    }

    public void clearCaps() {
        caps.clear();
        lastLimits.clear();
    }

    // =====================================================================
    // Bans
    // =====================================================================

    public boolean isBanned(BanType type) {
        return bans.getOrDefault(type, Boolean.FALSE);
    }

    public void setBanned(BanType type, boolean banned) {
        bans.put(type, banned);
        rebuildBannedItems();
    }

    public boolean allowDragonRespawnCrystals() {
        return allowDragonRespawnCrystals;
    }

    public void setAllowDragonRespawnCrystals(boolean value) {
        this.allowDragonRespawnCrystals = value;
    }

    public Set<Material> customBans() {
        return Collections.unmodifiableSet(new HashSet<>(customBans));
    }

    public boolean isCustomBanned(Material material) {
        return customBans.contains(material);
    }

    /** Adds or removes a custom ban. Returns true if the item is now banned. */
    public boolean toggleCustomBan(Material material) {
        boolean nowBanned;
        if (customBans.remove(material)) {
            nowBanned = false;
        } else {
            customBans.add(material);
            nowBanned = true;
        }
        rebuildBannedItems();
        return nowBanned;
    }

    public void setCustomBans(Iterable<Material> materials) {
        customBans.clear();
        for (Material material : materials) {
            customBans.add(material);
        }
        rebuildBannedItems();
    }

    /** Every material that cannot be crafted, equipped or used right now. */
    public Set<Material> bannedItems() {
        return bannedItems;
    }

    public int activeBanCount() {
        int count = customBans.size();
        for (BanType type : BanType.values()) {
            if (isBanned(type)) {
                count++;
            }
        }
        return count;
    }

    public void resetBans(boolean clearCustom) {
        bans.clear();
        if (clearCustom) {
            customBans.clear();
        }
        rebuildBannedItems();
    }

    private void rebuildBannedItems() {
        Set<Material> rebuilt = new HashSet<>(customBans);
        for (BanType type : BanType.values()) {
            if (type.isItemBan() && isBanned(type)) {
                rebuilt.addAll(type.materials());
            }
        }
        bannedItems = Set.copyOf(rebuilt);
    }

    // =====================================================================
    // Cooldowns
    // =====================================================================

    public int cooldown(CooldownType type) {
        return cooldowns.getOrDefault(type, 0);
    }

    public void setCooldown(CooldownType type, int seconds) {
        cooldowns.put(type, Math.max(0, Math.min(seconds, MAX_COOLDOWN_SECONDS)));
    }

    public Map<CooldownType, Integer> activeCooldowns() {
        Map<CooldownType, Integer> active = new EnumMap<>(CooldownType.class);
        for (CooldownType type : CooldownType.values()) {
            int seconds = cooldown(type);
            if (seconds > 0) {
                active.put(type, seconds);
            }
        }
        return active;
    }

    public void resetCooldowns() {
        cooldowns.clear();
    }

    public boolean cooldownActionBar() {
        return cooldownActionBar;
    }

    public void setCooldownActionBar(boolean value) {
        this.cooldownActionBar = value;
    }

    // =====================================================================
    // Combat
    // =====================================================================

    public boolean combatEnabled() {
        return combatEnabled;
    }

    public void setCombatEnabled(boolean value) {
        this.combatEnabled = value;
    }

    public int combatSeconds() {
        return combatSeconds;
    }

    public void setCombatSeconds(int value) {
        this.combatSeconds = Math.max(1, Math.min(value, MAX_COMBAT_SECONDS));
    }

    public CombatDisplay combatDisplay() {
        return combatDisplay;
    }

    public void setCombatDisplay(CombatDisplay value) {
        this.combatDisplay = value == null ? CombatDisplay.ACTIONBAR : value;
    }

    public boolean combatBlockElytra() {
        return combatBlockElytra;
    }

    public void setCombatBlockElytra(boolean value) {
        this.combatBlockElytra = value;
    }

    public boolean combatBlockFireworks() {
        return combatBlockFireworks;
    }

    public void setCombatBlockFireworks(boolean value) {
        this.combatBlockFireworks = value;
    }

    public boolean combatBlockRiptide() {
        return combatBlockRiptide;
    }

    public void setCombatBlockRiptide(boolean value) {
        this.combatBlockRiptide = value;
    }

    public void resetCombatRules() {
        combatBlockElytra = false;
        combatBlockFireworks = false;
        combatBlockRiptide = false;
    }

    // =====================================================================
    // Item cap check mode
    // =====================================================================

    private volatile CheckMode capCheckMode = CheckMode.STRICT;

    public CheckMode capCheckMode() {
        return capCheckMode;
    }

    public void setCapCheckMode(CheckMode mode) {
        this.capCheckMode = mode == null ? CheckMode.STRICT : mode;
    }

    // =====================================================================
    // Enchantment level caps (key -> max level, 0 = not allowed)
    // =====================================================================

    public static final int MAX_ENCHANT_LEVEL = 255;

    private volatile boolean enchantCapsEnabled;
    private final Map<String, Integer> enchantCaps = new ConcurrentHashMap<>();

    public boolean enchantCapsEnabled() {
        return enchantCapsEnabled;
    }

    public void setEnchantCapsEnabled(boolean value) {
        this.enchantCapsEnabled = value;
    }

    /** The cap for an enchantment key, or -1 when it has no cap. */
    public int enchantCap(String key) {
        Integer value = enchantCaps.get(key);
        return value == null ? -1 : value;
    }

    public void setEnchantCap(String key, int level) {
        if (level < 0) {
            enchantCaps.remove(key);
        } else {
            enchantCaps.put(key, Math.min(level, MAX_ENCHANT_LEVEL));
        }
    }

    public Map<String, Integer> enchantCaps() {
        return new java.util.TreeMap<>(enchantCaps);
    }

    public void setEnchantCaps(Map<String, Integer> caps) {
        enchantCaps.clear();
        caps.forEach(this::setEnchantCap);
    }

    // =====================================================================
    // Damage caps
    // =====================================================================

    public static final double MAX_DAMAGE_CAP = 100.0;

    private volatile boolean maceCapEnabled;
    private volatile double maceCap = 14.0;
    private volatile boolean explosionCapEnabled;
    private volatile double explosionCap = 12.0;

    public boolean maceCapEnabled() {
        return maceCapEnabled;
    }

    public void setMaceCapEnabled(boolean value) {
        this.maceCapEnabled = value;
    }

    public double maceCap() {
        return maceCap;
    }

    public void setMaceCap(double value) {
        this.maceCap = clampDamage(value);
    }

    public boolean explosionCapEnabled() {
        return explosionCapEnabled;
    }

    public void setExplosionCapEnabled(boolean value) {
        this.explosionCapEnabled = value;
    }

    public double explosionCap() {
        return explosionCap;
    }

    public void setExplosionCap(double value) {
        this.explosionCap = clampDamage(value);
    }

    private static double clampDamage(double value) {
        double rounded = Math.round(value * 2.0) / 2.0;
        return Math.max(0.5, Math.min(MAX_DAMAGE_CAP, rounded));
    }

    // =====================================================================
    // SMP utilities
    // =====================================================================

    private volatile boolean invisibleKills;
    private volatile boolean villagerRestock;
    private volatile boolean explosionProofItems;

    public boolean invisibleKills() {
        return invisibleKills;
    }

    public void setInvisibleKills(boolean value) {
        this.invisibleKills = value;
    }

    public boolean villagerRestock() {
        return villagerRestock;
    }

    public void setVillagerRestock(boolean value) {
        this.villagerRestock = value;
    }

    public boolean explosionProofItems() {
        return explosionProofItems;
    }

    public void setExplosionProofItems(boolean value) {
        this.explosionProofItems = value;
    }

    // =====================================================================
    // Global (server-wide) craft limits
    // =====================================================================

    private volatile boolean globalCraftLimitsEnabled;
    private final Map<Material, Integer> globalCraftLimits = new ConcurrentHashMap<>();

    public boolean globalCraftLimitsEnabled() {
        return globalCraftLimitsEnabled;
    }

    public void setGlobalCraftLimitsEnabled(boolean value) {
        this.globalCraftLimitsEnabled = value;
    }

    /** Server-wide craft limit for an item, or -1 when it has none. */
    public int globalCraftLimit(Material material) {
        Integer value = globalCraftLimits.get(material);
        return value == null ? -1 : value;
    }

    public void setGlobalCraftLimit(Material material, int limit) {
        if (limit < 0) {
            globalCraftLimits.remove(material);
        } else {
            globalCraftLimits.put(material, Math.min(limit, 100000));
        }
    }

    public Map<Material, Integer> globalCraftLimits() {
        Map<Material, Integer> sorted = new LinkedHashMap<>();
        globalCraftLimits.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Material::name)))
                .forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return sorted;
    }

    public void clearGlobalCraftLimits() {
        globalCraftLimits.clear();
    }

    // =====================================================================
    // Presets
    // =====================================================================

    private volatile String activePreset = "";
    private volatile boolean broadcastPresetSwitch = true;

    /** Key of the last applied preset ("" when none). */
    public String activePreset() {
        return activePreset;
    }

    public void setActivePreset(String key) {
        this.activePreset = key == null ? "" : key;
    }

    public boolean broadcastPresetSwitch() {
        return broadcastPresetSwitch;
    }

    public void setBroadcastPresetSwitch(boolean value) {
        this.broadcastPresetSwitch = value;
    }
}

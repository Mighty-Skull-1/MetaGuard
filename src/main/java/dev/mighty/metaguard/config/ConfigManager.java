package dev.mighty.metaguard.config;

import dev.mighty.metaguard.util.EnchantUtil;
import dev.mighty.metaguard.util.MaterialUtil;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Loads config.yml into {@link Settings} and writes changes back.
 * Comments in config.yml are kept when saving.
 * Unknown material names (e.g. from a newer Minecraft version) are kept untouched.
 */
public final class ConfigManager {

    private final JavaPlugin plugin;
    private final Settings settings;
    private final Logger logger;
    private final Object lock = new Object();

    public ConfigManager(JavaPlugin plugin, Settings settings) {
        this.plugin = plugin;
        this.settings = settings;
        this.logger = plugin.getLogger();
    }

    public void load() {
        synchronized (lock) {
            plugin.saveDefaultConfig();
            plugin.reloadConfig();
            FileConfiguration c = plugin.getConfig();

            // General
            settings.setDisabledWorlds(c.getStringList("disabled-worlds"));
            settings.setIgnoreCreativeAndSpectator(c.getBoolean("ignore-creative-and-spectator", true));

            // Item caps
            settings.setCapsEnabled(c.getBoolean("item-caps.enabled", true));
            settings.setExcessAction(ExcessAction.parse(c.getString("item-caps.excess-action", "DROP")));
            settings.setCountBundleContents(c.getBoolean("item-caps.count-bundle-contents", true));
            settings.setCountShulkerContents(c.getBoolean("item-caps.count-shulker-contents", true));
            settings.setCapCheckSeconds(c.getInt("item-caps.periodic-check-seconds", 10));
            settings.clearCaps();
            ConfigurationSection limits = c.getConfigurationSection("item-caps.limits");
            if (limits == null) {
                for (Material material : MaterialUtil.resolveAll(Settings.DEFAULT_CAP_ITEMS)) {
                    settings.setCap(material, Settings.UNLIMITED);
                }
            } else {
                for (String key : limits.getKeys(false)) {
                    Material material = MaterialUtil.resolve(key);
                    if (material == null) {
                        logger.warning("item-caps.limits: '" + key + "' is not an item on this server version. Skipping it.");
                        continue;
                    }
                    settings.setCap(material, limits.getInt(key, Settings.UNLIMITED));
                }
            }

            // Bans
            for (BanType type : BanType.values()) {
                settings.setBanned(type, c.getBoolean("bans." + type.key(), false));
            }
            settings.setAllowDragonRespawnCrystals(c.getBoolean("bans.allow-dragon-respawn-crystals", true));
            List<Material> custom = new ArrayList<>();
            for (String name : c.getStringList("bans.custom-items")) {
                Material material = MaterialUtil.resolve(name);
                if (material == null) {
                    logger.warning("bans.custom-items: '" + name + "' is not an item on this server version. Skipping it.");
                } else if (!custom.contains(material)) {
                    custom.add(material);
                }
            }
            settings.setCustomBans(custom);

            // Cooldowns
            settings.setCooldownActionBar(c.getBoolean("cooldowns.actionbar", true));
            settings.resetCooldowns();
            for (CooldownType type : CooldownType.values()) {
                settings.setCooldown(type, c.getInt("cooldowns.seconds." + type.key(), 0));
            }

            // Combat
            settings.setCombatEnabled(c.getBoolean("combat.enabled", true));
            settings.setCombatSeconds(c.getInt("combat.duration-seconds", 15));
            settings.setCombatDisplay(CombatDisplay.parse(c.getString("combat.display", "ACTIONBAR")));
            settings.setCombatBlockElytra(c.getBoolean("combat.disable-elytra", false));
            settings.setCombatBlockFireworks(c.getBoolean("combat.disable-fireworks", false));
            settings.setCombatBlockRiptide(c.getBoolean("combat.disable-riptide", false));

            // Check mode
            settings.setCapCheckMode(CheckMode.parse(c.getString("item-caps.check-mode", "STRICT")));

            // Enchant caps
            settings.setEnchantCapsEnabled(c.getBoolean("enchant-caps.enabled", false));
            Map<String, Integer> enchantCaps = new java.util.TreeMap<>();
            ConfigurationSection enchantSection = c.getConfigurationSection("enchant-caps.limits");
            if (enchantSection != null) {
                for (String key : enchantSection.getKeys(false)) {
                    if (EnchantUtil.byKey(key) == null) {
                        logger.warning("enchant-caps.limits: '" + key + "' is not an enchantment on this server. It is kept but has no effect.");
                    }
                    enchantCaps.put(EnchantUtil.normalize(key), Math.max(0, enchantSection.getInt(key, 0)));
                }
            }
            settings.setEnchantCaps(enchantCaps);

            // Damage caps
            settings.setMaceCapEnabled(c.getBoolean("damage-caps.mace.enabled", false));
            settings.setMaceCap(c.getDouble("damage-caps.mace.max-damage", 14.0));
            settings.setExplosionCapEnabled(c.getBoolean("damage-caps.explosion.enabled", false));
            settings.setExplosionCap(c.getDouble("damage-caps.explosion.max-damage", 12.0));

            // Utilities
            settings.setInvisibleKills(c.getBoolean("utilities.invisible-kills", false));
            settings.setVillagerRestock(c.getBoolean("utilities.instant-villager-restock", false));
            settings.setExplosionProofItems(c.getBoolean("utilities.explosion-proof-items", false));
            settings.setGlobalCraftLimitsEnabled(c.getBoolean("utilities.global-craft-limits.enabled", false));
            settings.clearGlobalCraftLimits();
            ConfigurationSection craftSection = c.getConfigurationSection("utilities.global-craft-limits.limits");
            if (craftSection != null) {
                for (String key : craftSection.getKeys(false)) {
                    Material material = MaterialUtil.resolve(key);
                    if (material == null) {
                        logger.warning("utilities.global-craft-limits: '" + key + "' is not an item on this server version. Skipping it.");
                        continue;
                    }
                    settings.setGlobalCraftLimit(material, Math.max(0, craftSection.getInt(key, 0)));
                }
            }

            // Presets
            settings.setActivePreset(c.getString("presets.active", ""));
            settings.setBroadcastPresetSwitch(c.getBoolean("presets.broadcast-on-switch", true));
        }
    }

    /** Writes every setting to config.yml. Safe to call from any thread. */
    public void save() {
        synchronized (lock) {
            FileConfiguration c = plugin.getConfig();

            c.set("disabled-worlds", new ArrayList<>(settings.disabledWorlds()));
            c.set("ignore-creative-and-spectator", settings.ignoreCreativeAndSpectator());

            c.set("item-caps.enabled", settings.capsEnabled());
            c.set("item-caps.excess-action", settings.excessAction().name());
            c.set("item-caps.count-bundle-contents", settings.countBundleContents());
            c.set("item-caps.count-shulker-contents", settings.countShulkerContents());
            c.set("item-caps.periodic-check-seconds", settings.capCheckSeconds());
            ConfigurationSection limits = c.getConfigurationSection("item-caps.limits");
            if (limits == null) {
                limits = c.createSection("item-caps.limits");
            }
            for (String key : limits.getKeys(false)) {
                Material material = MaterialUtil.resolve(key);
                if (material == null) {
                    continue; // unknown on this version: keep it as written
                }
                if (!settings.hasCapEntry(material) || !key.equals(material.name())) {
                    limits.set(key, null);
                }
            }
            for (Map.Entry<Material, Integer> entry : settings.allCaps().entrySet()) {
                limits.set(entry.getKey().name(), entry.getValue());
            }

            for (BanType type : BanType.values()) {
                c.set("bans." + type.key(), settings.isBanned(type));
            }
            c.set("bans.allow-dragon-respawn-crystals", settings.allowDragonRespawnCrystals());
            List<String> customNames = new ArrayList<>();
            for (String name : c.getStringList("bans.custom-items")) {
                if (MaterialUtil.resolve(name) == null && !customNames.contains(name)) {
                    customNames.add(name); // unknown on this version: keep it
                }
            }
            settings.customBans().stream().map(Material::name).sorted().forEach(customNames::add);
            c.set("bans.custom-items", customNames);

            c.set("cooldowns.actionbar", settings.cooldownActionBar());
            for (CooldownType type : CooldownType.values()) {
                c.set("cooldowns.seconds." + type.key(), settings.cooldown(type));
            }

            c.set("combat.enabled", settings.combatEnabled());
            c.set("combat.duration-seconds", settings.combatSeconds());
            c.set("combat.display", settings.combatDisplay().name());
            c.set("combat.disable-elytra", settings.combatBlockElytra());
            c.set("combat.disable-fireworks", settings.combatBlockFireworks());
            c.set("combat.disable-riptide", settings.combatBlockRiptide());

            c.set("item-caps.check-mode", settings.capCheckMode().name());

            c.set("enchant-caps.enabled", settings.enchantCapsEnabled());
            ConfigurationSection enchantSection = c.getConfigurationSection("enchant-caps.limits");
            if (enchantSection == null) {
                enchantSection = c.createSection("enchant-caps.limits");
            }
            Map<String, Integer> enchantCaps = settings.enchantCaps();
            for (String key : enchantSection.getKeys(false)) {
                if (!enchantCaps.containsKey(key)) {
                    enchantSection.set(key, null);
                }
            }
            for (Map.Entry<String, Integer> entry : enchantCaps.entrySet()) {
                enchantSection.set(entry.getKey(), entry.getValue());
            }

            c.set("damage-caps.mace.enabled", settings.maceCapEnabled());
            c.set("damage-caps.mace.max-damage", settings.maceCap());
            c.set("damage-caps.explosion.enabled", settings.explosionCapEnabled());
            c.set("damage-caps.explosion.max-damage", settings.explosionCap());

            c.set("utilities.invisible-kills", settings.invisibleKills());
            c.set("utilities.instant-villager-restock", settings.villagerRestock());
            c.set("utilities.explosion-proof-items", settings.explosionProofItems());
            c.set("utilities.global-craft-limits.enabled", settings.globalCraftLimitsEnabled());
            ConfigurationSection craftSection = c.getConfigurationSection("utilities.global-craft-limits.limits");
            if (craftSection == null) {
                craftSection = c.createSection("utilities.global-craft-limits.limits");
            }
            Map<Material, Integer> craftLimits = settings.globalCraftLimits();
            for (String key : craftSection.getKeys(false)) {
                Material material = MaterialUtil.resolve(key);
                if (material != null && (!craftLimits.containsKey(material) || !key.equals(material.name()))) {
                    craftSection.set(key, null);
                }
            }
            for (Map.Entry<Material, Integer> entry : craftLimits.entrySet()) {
                craftSection.set(entry.getKey().name(), entry.getValue());
            }

            c.set("presets.active", settings.activePreset());
            c.set("presets.broadcast-on-switch", settings.broadcastPresetSwitch());

            plugin.saveConfig();
        }
    }
}

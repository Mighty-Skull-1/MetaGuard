package dev.mighty.metaguard.preset;

import dev.mighty.metaguard.config.BanType;
import dev.mighty.metaguard.config.ConfigManager;
import dev.mighty.metaguard.config.CooldownType;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.MaterialUtil;
import org.bukkit.Material;

/**
 * Applies presets. Every preset starts from a clean (vanilla) state, then adds its rules.
 * Disabled worlds and the custom banned items list are kept (except by "Reset to Vanilla").
 */
public final class PresetManager {

    private final Settings settings;
    private final ConfigManager configManager;

    public PresetManager(Settings settings, ConfigManager configManager) {
        this.settings = settings;
        this.configManager = configManager;
    }

    public void apply(Preset preset) {
        resetToVanilla(preset == Preset.VANILLA);
        switch (preset) {
            case BALANCED -> {
                cap("TOTEM_OF_UNDYING", 2);
                cap("ENDER_PEARL", 16);
                settings.setCombatEnabled(true);
                settings.setCombatBlockElytra(true);
            }
            case NO_CRYSTAL -> {
                settings.setBanned(BanType.END_CRYSTALS, true);
                settings.setBanned(BanType.RESPAWN_ANCHORS, true);
                settings.setCooldown(CooldownType.MACE_SMASH, 10);
                cap("TOTEM_OF_UNDYING", 1);
                settings.setCombatEnabled(true);
            }
            case LIFESTEAL -> {
                cap("TOTEM_OF_UNDYING", 2);
                cap("COBWEB", 8);
                cap("WIND_CHARGE", 16);
                settings.setCombatEnabled(true);
                settings.setCombatSeconds(15);
                settings.setCombatBlockElytra(true);
            }
            case VANILLA -> settings.setCombatEnabled(false);
        }
        configManager.save();
    }

    private void resetToVanilla(boolean clearCustomBans) {
        settings.setCapsEnabled(true);
        settings.resetCaps();
        settings.resetBans(clearCustomBans);
        settings.setAllowDragonRespawnCrystals(true);
        settings.resetCooldowns();
        settings.resetCombatRules();
        settings.setCombatSeconds(15);
    }

    private void cap(String materialName, int limit) {
        Material material = MaterialUtil.resolve(materialName);
        if (material != null) {
            settings.setCap(material, limit);
        }
    }
}

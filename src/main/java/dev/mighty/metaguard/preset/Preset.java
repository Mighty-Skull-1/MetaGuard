package dev.mighty.metaguard.preset;

import java.util.List;
import java.util.Locale;

/** Built-in one-click SMP presets. */
public enum Preset {

    BALANCED("balanced", "Balanced SMP", "TOTEM_OF_UNDYING", List.of(
            "<gray>• Cap <white>2</white> Totems of Undying",
            "<gray>• Cap <white>16</white> Ender Pearls",
            "<gray>• Elytra disabled in combat")),

    NO_CRYSTAL("no-crystal", "No-Crystal / Mace Cap", "END_CRYSTAL", List.of(
            "<gray>• Ban End Crystals",
            "<gray>• Ban Respawn Anchor PvP",
            "<gray>• <white>10s</white> Mace smash cooldown",
            "<gray>• Cap <white>1</white> Totem of Undying")),

    LIFESTEAL("lifesteal", "Lifesteal Meta", "NETHER_STAR", List.of(
            "<gray>• Cap <white>2</white> Totems of Undying",
            "<gray>• Cap <white>8</white> Cobwebs",
            "<gray>• Cap <white>16</white> Wind Charges",
            "<gray>• <white>15s</white> combat tag, Elytra locked")),

    VANILLA("vanilla", "Reset to Vanilla", "GRASS_BLOCK", List.of(
            "<gray>• Clears every cap, ban and cooldown",
            "<gray>• Clears the custom banned items list",
            "<gray>• Turns the combat tagger off"));

    private final String key;
    private final String displayName;
    private final String iconName;
    private final List<String> summary;

    Preset(String key, String displayName, String iconName, List<String> summary) {
        this.key = key;
        this.displayName = displayName;
        this.iconName = iconName;
        this.summary = summary;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public String iconName() {
        return iconName;
    }

    public List<String> summary() {
        return summary;
    }

    public static Preset fromKey(String raw) {
        if (raw == null) {
            return null;
        }
        String key = raw.toLowerCase(Locale.ROOT).replace('_', '-');
        for (Preset preset : values()) {
            if (preset.key.equals(key)) {
                return preset;
            }
        }
        return null;
    }

    public static List<String> keys() {
        return java.util.Arrays.stream(values()).map(Preset::key).toList();
    }
}

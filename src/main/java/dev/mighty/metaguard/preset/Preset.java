package dev.mighty.metaguard.preset;

import dev.mighty.metaguard.util.MaterialUtil;
import org.bukkit.Material;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** A named preset (built-in or custom) and the rules it applies. */
public final class Preset {

    private static final Pattern VALID_KEY = Pattern.compile("[a-z0-9_-]{1,32}");

    private final String key;
    private final String displayName;
    private final String iconName;
    private final List<String> summary;
    private final String offhandName;
    private final PresetProfile profile;
    private final boolean builtIn;

    public Preset(String key, String displayName, String iconName, List<String> summary,
                  String offhandName, PresetProfile profile, boolean builtIn) {
        this.key = key;
        this.displayName = displayName;
        this.iconName = iconName;
        this.summary = List.copyOf(summary);
        this.offhandName = offhandName;
        this.profile = profile;
        this.builtIn = builtIn;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public Material icon() {
        return MaterialUtil.resolveOr(iconName, Material.PAPER);
    }

    public List<String> summary() {
        return summary;
    }

    /** What the kit preview shows in the offhand slot. */
    public Material offhand() {
        return MaterialUtil.resolveOr(offhandName, Material.TOTEM_OF_UNDYING);
    }

    public PresetProfile profile() {
        return profile;
    }

    public boolean builtIn() {
        return builtIn;
    }

    /** Lower-case key for /mg preset; returns null if the name has bad characters. */
    public static String toKey(String raw) {
        if (raw == null) {
            return null;
        }
        String key = raw.trim().toLowerCase(Locale.ROOT).replace(' ', '-');
        return VALID_KEY.matcher(key).matches() ? key : null;
    }
}

package dev.mighty.metaguard.config;

import dev.mighty.metaguard.util.MaterialUtil;
import org.bukkit.Material;

/** Items/mechanics that can be given a cooldown. */
public enum CooldownType {

    ENDER_PEARL("ender-pearl", "Ender Pearl", "Pearl", "ENDER_PEARL", Material.ENDER_PEARL),
    WIND_CHARGE("wind-charge", "Wind Charge", "Wind Charge", "WIND_CHARGE", Material.FEATHER),
    CHORUS_FRUIT("chorus-fruit", "Chorus Fruit", "Chorus", "CHORUS_FRUIT", Material.CHORUS_FRUIT),
    TOTEM("totem", "Totem of Undying", "Totem", "TOTEM_OF_UNDYING", Material.TOTEM_OF_UNDYING),
    MACE_SMASH("mace-smash", "Mace Smash", "Mace", "MACE", Material.IRON_AXE),
    RIPTIDE("riptide", "Riptide Trident", "Riptide", "TRIDENT", Material.TRIDENT);

    private final String key;
    private final String displayName;
    private final String shortName;
    private final String materialName;
    private final Material iconFallback;
    private volatile Material material;
    private volatile boolean resolved;

    CooldownType(String key, String displayName, String shortName, String materialName, Material iconFallback) {
        this.key = key;
        this.displayName = displayName;
        this.shortName = shortName;
        this.materialName = materialName;
        this.iconFallback = iconFallback;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public String shortName() {
        return shortName;
    }

    /** The item this cooldown applies to, or null if this server does not have it. */
    public Material material() {
        if (!resolved) {
            material = MaterialUtil.resolve(materialName);
            resolved = true;
        }
        return material;
    }

    public Material icon() {
        Material m = material();
        return m != null ? m : iconFallback;
    }

    public static CooldownType fromKey(String key) {
        for (CooldownType type : values()) {
            if (type.key.equalsIgnoreCase(key)) {
                return type;
            }
        }
        return null;
    }
}

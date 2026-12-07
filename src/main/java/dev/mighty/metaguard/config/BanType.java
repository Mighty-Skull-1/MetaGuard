package dev.mighty.metaguard.config;

import dev.mighty.metaguard.util.MaterialUtil;
import org.bukkit.Material;

import java.util.List;

/**
 * Built-in ban toggles.
 * "Item" bans block crafting, equipping and using the listed items.
 * END_CRYSTALS and RESPAWN_ANCHORS are mechanic bans with their own rules.
 */
public enum BanType {

    MACE("mace", "Mace", "MACE",
            List.of("MACE"),
            List.of("<gray>Blocks crafting and using the mace.")),

    END_CRYSTALS("end-crystals", "End Crystals", "END_CRYSTAL",
            List.of(),
            List.of("<gray>Blocks placing end crystals and",
                    "<gray>stops crystal explosion damage to players.")),

    RESPAWN_ANCHORS("respawn-anchors", "Respawn Anchors", "RESPAWN_ANCHOR",
            List.of(),
            List.of("<gray>Blocks charging and exploding anchors",
                    "<gray>in the Overworld and The End.")),

    NETHERITE("netherite", "Netherite Armor & Tools", "NETHERITE_CHESTPLATE",
            List.of("NETHERITE_HELMET", "NETHERITE_CHESTPLATE", "NETHERITE_LEGGINGS", "NETHERITE_BOOTS",
                    "NETHERITE_SWORD", "NETHERITE_AXE", "NETHERITE_PICKAXE", "NETHERITE_SHOVEL", "NETHERITE_HOE"),
            List.of("<gray>Blocks upgrading, equipping and",
                    "<gray>using netherite armor and tools.")),

    TIPPED_ARROWS("tipped-arrows", "Tipped Arrows", "TIPPED_ARROW",
            List.of("TIPPED_ARROW"),
            List.of("<gray>Blocks crafting and shooting tipped arrows.")),

    TNT_MINECARTS("tnt-minecarts", "TNT Minecarts", "TNT_MINECART",
            List.of("TNT_MINECART"),
            List.of("<gray>Blocks crafting and placing TNT minecarts."));

    private final String key;
    private final String displayName;
    private final String iconName;
    private final List<String> itemNames;
    private final List<String> description;
    private volatile List<Material> materials;

    BanType(String key, String displayName, String iconName, List<String> itemNames, List<String> description) {
        this.key = key;
        this.displayName = displayName;
        this.iconName = iconName;
        this.itemNames = itemNames;
        this.description = description;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public Material icon() {
        return MaterialUtil.resolveOr(iconName, Material.BARRIER);
    }

    public List<String> description() {
        return description;
    }

    /** True for bans that work on a list of items (craft/equip/use). */
    public boolean isItemBan() {
        return !itemNames.isEmpty();
    }

    /** The items this ban covers on this server version. */
    public List<Material> materials() {
        List<Material> cached = materials;
        if (cached == null) {
            cached = List.copyOf(MaterialUtil.resolveAll(itemNames));
            materials = cached;
        }
        return cached;
    }

    public static BanType fromKey(String key) {
        for (BanType type : values()) {
            if (type.key.equalsIgnoreCase(key)) {
                return type;
            }
        }
        return null;
    }
}

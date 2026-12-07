package dev.mighty.metaguard.util;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Resolves materials by name so the plugin never throws NoSuchFieldError
 * when a material is renamed or missing on a given server version.
 */
public final class MaterialUtil {

    private MaterialUtil() {
    }

    /** Returns the item material with this name, or null if this server does not have it. */
    public static Material resolve(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        Material material = Material.matchMaterial(name.trim().toUpperCase(Locale.ROOT));
        if (material == null || material.isAir() || !material.isItem()) {
            return null;
        }
        return material;
    }

    /** Returns the material with this name, or the fallback if this server does not have it. */
    public static Material resolveOr(String name, Material fallback) {
        Material material = resolve(name);
        return material != null ? material : fallback;
    }

    /** Resolves many names, skipping any this server does not have. */
    public static List<Material> resolveAll(Collection<String> names) {
        List<Material> out = new ArrayList<>();
        for (String name : names) {
            Material material = resolve(name);
            if (material != null && !out.contains(material)) {
                out.add(material);
            }
        }
        return out;
    }

    public static boolean isAir(Material material) {
        return material == null || material.isAir();
    }
}

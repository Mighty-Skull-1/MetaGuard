package dev.mighty.metaguard.util;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Enchantment lookups through Paper's registry API.
 * Config keys are short for vanilla enchantments ("sharpness") and full for others ("myplugin:frost").
 */
public final class EnchantUtil {

    private static final String[] ROMAN = {"0", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private EnchantUtil() {
    }

    private static Registry<Enchantment> registry() {
        return RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
    }

    /** "Sharpness", "minecraft:sharpness" or "SHARPNESS" -> the enchantment, or null if unknown. */
    public static Enchantment byKey(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String key = raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        NamespacedKey namespaced = key.contains(":") ? NamespacedKey.fromString(key) : NamespacedKey.minecraft(key);
        if (namespaced == null) {
            return null;
        }
        return registry().get(namespaced);
    }

    /** The config key for an enchantment: "sharpness" for vanilla, "namespace:key" otherwise. */
    public static String keyOf(Enchantment enchantment) {
        NamespacedKey key = enchantment.getKey();
        return NamespacedKey.MINECRAFT.equals(key.getNamespace()) ? key.getKey() : key.toString();
    }

    /** Normalises a config key so "minecraft:Sharpness" and "sharpness" match. */
    public static String normalize(String raw) {
        String key = raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        return key.startsWith("minecraft:") ? key.substring("minecraft:".length()) : key;
    }

    /** Every enchantment on this server, sorted by key. */
    public static List<Enchantment> all() {
        List<Enchantment> list = new ArrayList<>();
        for (Enchantment enchantment : registry()) {
            list.add(enchantment);
        }
        list.sort(Comparator.comparing(EnchantUtil::keyOf));
        return list;
    }

    /** "sharpness" -> "Sharpness", "fire_aspect" -> "Fire Aspect". */
    public static String pretty(String key) {
        String shortKey = key.contains(":") ? key.substring(key.indexOf(':') + 1) : key;
        return Text.pretty(shortKey);
    }

    public static String pretty(Enchantment enchantment) {
        return pretty(keyOf(enchantment));
    }

    public static String roman(int level) {
        return level >= 0 && level < ROMAN.length ? ROMAN[level] : String.valueOf(level);
    }
}

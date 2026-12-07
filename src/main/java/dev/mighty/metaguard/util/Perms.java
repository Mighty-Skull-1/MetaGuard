package dev.mighty.metaguard.util;

import org.bukkit.permissions.Permissible;

/** Permission nodes used by MetaGuard. */
public final class Perms {

    public static final String ADMIN = "metaguard.admin";
    public static final String BYPASS = "metaguard.bypass";
    public static final String KIT = "metaguard.kit";

    private Perms() {
    }

    /** Bypass categories: metaguard.bypass.<key>. */
    public enum Category {
        CAPS("caps"),
        BANS("bans"),
        COOLDOWNS("cooldowns"),
        COMBAT("combat"),
        ENCHANTS("enchants"),
        DAMAGE("damage");

        private final String key;

        Category(String key) {
            this.key = key;
        }

        public String node() {
            return BYPASS + "." + key;
        }
    }

    public static boolean bypasses(Permissible who, Category category) {
        return who.hasPermission(BYPASS) || who.hasPermission(category.node());
    }
}

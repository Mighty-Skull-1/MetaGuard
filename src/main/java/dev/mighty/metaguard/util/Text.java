package dev.mighty.metaguard.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;

import java.util.Locale;

/** MiniMessage helpers and small formatting utilities. */
public final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private Text() {
    }

    public static MiniMessage mini() {
        return MINI;
    }

    /** Parses a MiniMessage string. */
    public static Component mm(String input, TagResolver... resolvers) {
        return MINI.deserialize(input == null ? "" : input, resolvers);
    }

    /** Parses a MiniMessage string for item names/lore (no default italics). */
    public static Component item(String input, TagResolver... resolvers) {
        return mm(input, resolvers).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** TOTEM_OF_UNDYING -> "Totem Of Undying". */
    public static String pretty(Material material) {
        if (material == null) {
            return "Unknown";
        }
        return pretty(material.name());
    }

    /** some_enum_name -> "Some Enum Name". */
    public static String pretty(String raw) {
        String[] parts = raw.toLowerCase(Locale.ROOT).replace('-', '_').split("_");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    /** Formats milliseconds as "12s" or "1m 5s" (rounded up). */
    public static String time(long millis) {
        long seconds = Math.max(0L, (millis + 999L) / 1000L);
        return seconds(seconds);
    }

    /** Formats seconds as "12s" or "1m 5s". */
    public static String seconds(long seconds) {
        if (seconds < 60) {
            return seconds + "s";
        }
        long minutes = seconds / 60;
        long rest = seconds % 60;
        return rest == 0 ? minutes + "m" : minutes + "m " + rest + "s";
    }

    public static String onOff(boolean value) {
        return value ? "<green>ON" : "<red>OFF";
    }
}

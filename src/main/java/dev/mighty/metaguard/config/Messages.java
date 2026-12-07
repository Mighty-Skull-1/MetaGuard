package dev.mighty.metaguard.config;

import dev.mighty.metaguard.util.Text;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** messages.yml loader. All text is MiniMessage and sent as Adventure components. */
public final class Messages {

    private final JavaPlugin plugin;
    private final Map<UUID, Map<String, Long>> throttle = new ConcurrentHashMap<>();
    private volatile YamlConfiguration yaml = new YamlConfiguration();

    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
        try (InputStream in = plugin.getResource("messages.yml")) {
            if (in != null) {
                YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
                loaded.setDefaults(defaults);
                // Add messages that are new in this version to an older messages.yml.
                boolean missing = false;
                for (String key : defaults.getKeys(true)) {
                    if (!defaults.isConfigurationSection(key) && !loaded.isSet(key)) {
                        loaded.set(key, defaults.get(key));
                        missing = true;
                    }
                }
                if (missing) {
                    loaded.save(file);
                }
            }
        } catch (java.io.IOException ex) {
            plugin.getLogger().warning("Could not update messages.yml: " + ex.getMessage());
        }
        this.yaml = loaded;
    }

    /** The message for a key. Falls back to the built-in default if messages.yml does not have it. */
    public String raw(String key) {
        String value = yaml.getString(key);
        return value == null ? "" : value;
    }

    private TagResolver withPrefix(TagResolver... resolvers) {
        return TagResolver.resolver(Placeholder.parsed("prefix", raw("prefix")), TagResolver.resolver(resolvers));
    }

    public Component get(String key, TagResolver... resolvers) {
        return Text.mm(raw(key), withPrefix(resolvers));
    }

    public void send(Audience audience, String key, TagResolver... resolvers) {
        String raw = raw(key);
        if (raw.isEmpty()) {
            return;
        }
        audience.sendMessage(Text.mm(raw, withPrefix(resolvers)));
    }

    public void sendList(Audience audience, String key, TagResolver... resolvers) {
        List<String> lines = yaml.getStringList(key);
        TagResolver resolver = withPrefix(resolvers);
        for (String line : lines) {
            audience.sendMessage(Text.mm(line, resolver));
        }
    }

    /** Sends a message at most once per {@code gapMillis} for this player and key (stops chat spam). */
    public void sendThrottled(Player player, String key, long gapMillis, TagResolver... resolvers) {
        long now = System.currentTimeMillis();
        Map<String, Long> times = throttle.computeIfAbsent(player.getUniqueId(), id -> new ConcurrentHashMap<>());
        Long last = times.get(key);
        if (last != null && now - last < gapMillis) {
            return;
        }
        times.put(key, now);
        send(player, key, resolvers);
    }

    public void sendThrottled(Player player, String key, TagResolver... resolvers) {
        sendThrottled(player, key, 2000L, resolvers);
    }

    public void clear(UUID uuid) {
        throttle.remove(uuid);
    }

    // Shortcuts for common placeholders.
    public static TagResolver item(String name) {
        return Placeholder.unparsed("item", name);
    }

    public static TagResolver value(String key, Object value) {
        return Placeholder.unparsed(key, String.valueOf(value));
    }
}

package dev.mighty.metaguard.config;

import dev.mighty.metaguard.util.MaterialUtil;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** data.yml: how many of each limited item have been crafted on the whole server. */
public final class DataStore {

    private final JavaPlugin plugin;
    private final File file;
    private final Object lock = new Object();
    private final Map<Material, Integer> crafted = new ConcurrentHashMap<>();

    public DataStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        synchronized (lock) {
            crafted.clear();
            if (!file.exists()) {
                return;
            }
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            ConfigurationSection section = yaml.getConfigurationSection("global-crafts");
            if (section == null) {
                return;
            }
            for (String key : section.getKeys(false)) {
                Material material = MaterialUtil.resolve(key);
                if (material != null) {
                    crafted.put(material, Math.max(0, section.getInt(key, 0)));
                }
            }
        }
    }

    public int crafted(Material material) {
        return crafted.getOrDefault(material, 0);
    }

    /**
     * Reserves {@code amount} crafts if that stays within {@code limit}.
     * Returns true (and saves) if the craft may go ahead.
     */
    public boolean tryReserve(Material material, int amount, int limit) {
        synchronized (lock) {
            int now = crafted(material);
            if (now + amount > limit) {
                return false;
            }
            crafted.put(material, now + amount);
            save();
            return true;
        }
    }

    public void reset(Material material) {
        synchronized (lock) {
            crafted.remove(material);
            save();
        }
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "MetaGuard data. Server-wide craft counts for global craft limits.",
                "Reset a count from /mg > SMP Utilities > Global Craft Limits (shift + right-click)."));
        ConfigurationSection section = yaml.createSection("global-crafts");
        crafted.forEach((material, count) -> section.set(material.name(), count));
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save data.yml: " + ex.getMessage());
        }
    }
}

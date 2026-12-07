package dev.mighty.metaguard.preset;

import dev.mighty.metaguard.config.ConfigManager;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Built-in presets, custom presets (presets.yml) and applying them.
 * Applying a preset replaces caps, bans, cooldowns, combat rules, enchant/damage caps and utilities.
 * Disabled worlds, the check mode and global craft limits are kept.
 */
public final class PresetManager {

    private final JavaPlugin plugin;
    private final Settings settings;
    private final ConfigManager configManager;
    private final Messages messages;
    private final File file;
    private final Object lock = new Object();
    private final Map<String, Preset> builtIns = new LinkedHashMap<>();
    private volatile Map<String, Preset> customs = Map.of();
    private final Preset vanilla = BuiltInPresets.vanilla();

    public PresetManager(JavaPlugin plugin, Settings settings, ConfigManager configManager, Messages messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.configManager = configManager;
        this.messages = messages;
        this.file = new File(plugin.getDataFolder(), "presets.yml");
        for (Preset preset : BuiltInPresets.all()) {
            builtIns.put(preset.key(), preset);
        }
    }

    // ------------------------------------------------------------------ loading

    public void load() {
        synchronized (lock) {
            Map<String, Preset> loaded = new LinkedHashMap<>();
            if (file.exists()) {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
                ConfigurationSection root = yaml.getConfigurationSection("presets");
                if (root != null) {
                    for (String key : root.getKeys(false)) {
                        ConfigurationSection section = root.getConfigurationSection(key);
                        String clean = Preset.toKey(key);
                        if (section == null || clean == null || isReserved(clean)) {
                            plugin.getLogger().warning("presets.yml: skipping preset '" + key + "' (bad or reserved name).");
                            continue;
                        }
                        loaded.put(clean, new Preset(clean, section.getString("name", key),
                                section.getString("icon", "WRITABLE_BOOK"),
                                List.of("<gray>Custom preset saved with", "<gray>/mg preset save " + clean),
                                section.getString("offhand", "TOTEM_OF_UNDYING"),
                                PresetProfile.load(section), false));
                    }
                }
            }
            customs = loaded;
        }
    }

    private void writeFile() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "MetaGuard custom presets.",
                "Make one in game with /mg preset save <name>.",
                "Apply with /mg preset <name> or from the /mg presets menu."));
        ConfigurationSection root = yaml.createSection("presets");
        for (Preset preset : customs.values()) {
            ConfigurationSection section = root.createSection(preset.key());
            section.set("name", preset.displayName());
            section.set("icon", preset.icon().name());
            section.set("offhand", preset.offhand().name());
            preset.profile().save(section);
        }
        yaml.save(file);
    }

    // ------------------------------------------------------------------ lookups

    private boolean isReserved(String key) {
        return builtIns.containsKey(key) || vanilla.key().equals(key) || key.equals("save")
                || key.equals("delete") || key.equals("list");
    }

    public Preset vanilla() {
        return vanilla;
    }

    public List<Preset> builtIns() {
        return new ArrayList<>(builtIns.values());
    }

    public List<Preset> customs() {
        return new ArrayList<>(customs.values());
    }

    /** Built-ins, then Reset to Vanilla, then custom presets. */
    public List<Preset> all() {
        List<Preset> all = builtIns();
        all.add(vanilla);
        all.addAll(customs());
        return all;
    }

    public List<String> keys() {
        return all().stream().map(Preset::key).toList();
    }

    public Preset find(String raw) {
        String key = Preset.toKey(raw);
        if (key == null) {
            return null;
        }
        if (vanilla.key().equals(key)) {
            return vanilla;
        }
        Preset preset = builtIns.get(key);
        return preset != null ? preset : customs.get(key);
    }

    /** The active preset, or null if none was applied (or it no longer exists). */
    public Preset active() {
        String key = settings.activePreset();
        return key.isEmpty() ? null : find(key);
    }

    // ------------------------------------------------------------------ actions

    /** Applies a preset, saves config.yml and (if enabled) tells every player. */
    public void apply(Preset preset) {
        preset.profile().applyTo(settings);
        settings.setActivePreset(preset.key());
        configManager.save();
        if (settings.broadcastPresetSwitch()) {
            Bukkit.getServer().sendMessage(messages.get("preset-broadcast",
                    Messages.value("preset", preset.displayName())));
        }
    }

    /** Result of saving a custom preset. */
    public enum SaveResult { SAVED, BAD_NAME, RESERVED, ERROR }

    /** Saves the live settings as a custom preset (overwrites a custom preset with the same name). */
    public SaveResult saveCustom(String rawName) {
        String key = Preset.toKey(rawName);
        if (key == null) {
            return SaveResult.BAD_NAME;
        }
        if (isReserved(key)) {
            return SaveResult.RESERVED;
        }
        synchronized (lock) {
            Map<String, Preset> updated = new LinkedHashMap<>(customs);
            updated.put(key, new Preset(key, rawName.trim(), "WRITABLE_BOOK",
                    List.of("<gray>Custom preset saved with", "<gray>/mg preset save " + key),
                    "TOTEM_OF_UNDYING", PresetProfile.capture(settings), false));
            Map<String, Preset> previous = customs;
            customs = updated;
            try {
                writeFile();
            } catch (IOException ex) {
                customs = previous;
                plugin.getLogger().warning("Could not save presets.yml: " + ex.getMessage());
                return SaveResult.ERROR;
            }
            settings.setActivePreset(key);
            configManager.save();
            return SaveResult.SAVED;
        }
    }

    /** Deletes a custom preset. Returns false if there is no custom preset with that name. */
    public boolean deleteCustom(String rawName) {
        String key = Preset.toKey(rawName);
        synchronized (lock) {
            if (key == null || !customs.containsKey(key)) {
                return false;
            }
            Map<String, Preset> updated = new LinkedHashMap<>(customs);
            updated.remove(key);
            Map<String, Preset> previous = customs;
            customs = updated;
            try {
                writeFile();
            } catch (IOException ex) {
                customs = previous;
                plugin.getLogger().warning("Could not save presets.yml: " + ex.getMessage());
                return false;
            }
            if (key.equals(settings.activePreset())) {
                settings.setActivePreset("");
                configManager.save();
            }
            return true;
        }
    }
}

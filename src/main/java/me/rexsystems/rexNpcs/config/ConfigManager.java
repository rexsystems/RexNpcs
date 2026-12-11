package me.rexsystems.rexNpcs.config;

import me.rexsystems.rexNpcs.RexNpcs;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ConfigManager {

    private final RexNpcs plugin;
    private volatile Settings settings;

    public ConfigManager(RexNpcs plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        new ConfigAutoUpdater(plugin).update();
        plugin.reloadConfig();
        this.settings = read(plugin.getConfig());
    }

    public void reload() {
        load();
    }

    public Settings settings() {
        return settings;
    }

    private Settings read(FileConfiguration config) {
        Map<String, String> messages = new HashMap<>();
        ConfigurationSection section = config.getConfigurationSection("messages");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                if (section.isString(key)) {
                    messages.put(key, section.getString(key, ""));
                }
            }
        }
        messages.putIfAbsent("prefix", "<gray>[<aqua>NPC</aqua>]</gray> ");
        List<String> help = config.getStringList("messages.help");
        return new Settings(
                Math.max(1D, config.getDouble("settings.look-range", 8D)),
                Math.max(1, config.getInt("settings.look-interval-ticks", 2)),
                config.getBoolean("settings.reset-rotation", true),
                config.getDouble("settings.hologram.offset", 0.3D),
                Math.max(0.05D, config.getDouble("settings.hologram.line-spacing", 0.28D)),
                config.getBoolean("settings.hologram.background", false),
                config.getBoolean("settings.hologram.shadow", true),
                Math.max(50L, config.getLong("settings.click-debounce-ms", 250L)),
                config.getBoolean("settings.proxy-server-switch", true),
                Map.copyOf(messages),
                List.copyOf(help),
                List.copyOf(config.getStringList("messages.info")));
    }
}

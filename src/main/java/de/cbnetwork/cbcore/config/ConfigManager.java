package de.cbnetwork.cbcore.config;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Central configuration manager for the CBCore plugin.
 * <p>
 * Handles loading, saving, and reloading of all YAML configuration files.
 * Each configuration is cached after first load for fast access.
 * The default configs are bundled in the plugin JAR and copied to the
 * data folder on first run.
 */
public class ConfigManager {

    private final CBCore plugin;
    private final Map<String, FileConfiguration> configCache;
    private final File dataFolder;

    /**
     * Creates a new ConfigManager for the given plugin instance.
     *
     * @param plugin the main plugin instance
     */
    public ConfigManager(CBCore plugin) {
        this.plugin = plugin;
        this.configCache = new HashMap<>();
        this.dataFolder = plugin.getDataFolder();
    }

    /**
     * Loads (or reloads) all module configuration files from disk.
     * If a file does not exist, the default bundled resource is copied.
     */
    public void loadAllConfigs() {
        configCache.clear();
        loadConfig("config.yml");
        for (String module : List.of("announce", "ban", "chat", "economy", "fly", "gamemode",
                "healing", "help", "home", "inventory", "item", "juwelen", "maintenance",
                "message", "motd", "rtp", "scoreboard", "sign", "social", "spawn", "starter",
                "stream", "tab", "teleport", "vanish", "warp", "weather")) {
            loadModuleConfig(module);
        }
    }

    /**
     * Loads the configuration for a specific module from
     * {@code modules/<moduleName>/config.yml}.
     *
     * @param moduleName the module name (e.g. "tab", "scoreboard")
     * @return the loaded {@link FileConfiguration}
     */
    public FileConfiguration loadModuleConfig(String moduleName) {
        return loadConfig("modules/" + moduleName + "/config.yml");
    }

    /**
     * Loads a single configuration file by its relative path.
     *
     * @param filePath the relative path from the data folder (e.g. "modules/tab/config.yml")
     * @return the loaded {@link FileConfiguration}
     */
    public FileConfiguration loadConfig(String filePath) {
        File file = new File(dataFolder, filePath);

        if (!file.exists()) {
            saveDefaultConfig(filePath);
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        try (InputStream defaultStream = plugin.getResource(filePath)) {
            if (defaultStream != null) {
                YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(
                        new InputStreamReader(defaultStream, StandardCharsets.UTF_8)
                );
                config.setDefaults(defaultConfig);
            }
        } catch (Exception e) {
            plugin.getSLF4JLogger().warn("Could not load defaults for {}", filePath, e);
        }

        // Inject global prefix into messages.yml if enabled
        if (filePath.endsWith("messages.yml")) {
            FileConfiguration rootConfig = configCache.get("config.yml");
            if (rootConfig != null && rootConfig.getBoolean("use-global-prefix", false)
                    && rootConfig.isString("prefix")) {
                config.set("prefix", rootConfig.getString("prefix"));
            }
        }

        configCache.put(filePath, config);
        return config;
    }

    /**
     * Retrieves a cached configuration by its relative path.
     *
     * @param filePath the configuration file path
     * @return the cached FileConfiguration, or null if not loaded
     */
    public FileConfiguration getConfig(String filePath) {
        return configCache.get(filePath);
    }

    /**
     * Reloads a specific configuration from disk.
     *
     * @param filePath the configuration file path
     */
    public void reloadConfig(String filePath) {
        File file = new File(dataFolder, filePath);
        if (file.exists()) {
            FileConfiguration config = YamlConfiguration.loadConfiguration(file);
            if (filePath.endsWith("messages.yml")) {
                FileConfiguration rootConfig = configCache.get("config.yml");
                if (rootConfig != null && rootConfig.getBoolean("use-global-prefix", false)
                        && rootConfig.isString("prefix")) {
                    config.set("prefix", rootConfig.getString("prefix"));
                }
            }
            configCache.put(filePath, config);
        }
    }

    /**
     * Reloads all configurations from disk, including the root config.yml.
     */
    public void reloadAllConfigs() {
        configCache.clear();
        loadConfig("config.yml");
        for (String module : List.of("announce", "ban", "chat", "economy", "fly", "gamemode",
                "healing", "help", "home", "inventory", "item", "juwelen", "maintenance",
                "message", "motd", "rtp", "scoreboard", "sign", "social", "spawn", "starter",
                "stream", "tab", "teleport", "vanish", "warp", "weather")) {
            loadModuleConfig(module);
        }
    }

    /**
     * Saves the default config file bundled in the JAR to the data folder.
     * Creates parent directories as needed.
     *
     * @param filePath the relative file path to save
     */
    private void saveDefaultConfig(String filePath) {
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }

        File file = new File(dataFolder, filePath);
        if (file.exists()) {
            return;
        }

        file.getParentFile().mkdirs();

        try (InputStream in = plugin.getResource(filePath)) {
            if (in != null) {
                Files.copy(in, file.toPath());
                plugin.getSLF4JLogger().info("Created default config: {}", filePath);
            }
        } catch (Exception e) {
            plugin.getSLF4JLogger().warn("Could not save default config {}", filePath, e);
        }
    }
}

package de.cbnetwork.cbcore.modules.scoreboard;

import de.cbnetwork.cbcore.config.ConfigManager;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuration model for the Scoreboard module.
 * <p>
 * Loads and caches all settings from {@code modules/scoreboard/config.yml},
 * including the default title/lines, world-specific overrides, update interval,
 * and the enabled flag. Supports up to 15 lines as defined by the Minecraft
 * sidebar limit.
 */
public class ScoreboardConfig {

    private static final String CONFIG_PATH = "modules/scoreboard/config.yml";
    private static final int MAX_LINES = 15;

    private final boolean enabled;
    private final String title;
    private final List<String> lines;
    private final int updateInterval;
    private final String dateFormat;
    private final Map<String, WorldConfig> worldConfigs;

    private ScoreboardConfig(boolean enabled, String title, List<String> lines, int updateInterval,
                              String dateFormat, Map<String, WorldConfig> worldConfigs) {
        this.enabled = enabled;
        this.title = title;
        this.lines = lines;
        this.updateInterval = updateInterval;
        this.dateFormat = dateFormat;
        this.worldConfigs = worldConfigs;
    }

    /**
     * Loads the Scoreboard configuration from {@code modules/scoreboard/config.yml}.
     *
     * @param configManager the plugin configuration manager
     * @return a new ScoreboardConfig populated with values from the file
     */
    public static ScoreboardConfig load(ConfigManager configManager) {
        FileConfiguration config = configManager.getConfig(CONFIG_PATH);
        if (config == null) {
            return createDefault();
        }

        boolean enabled = config.getBoolean("enabled", true);
        String title = config.getString("title", "&6&lCBNETWORK");
        List<String> lines = config.getStringList("lines");
        if (lines.size() > MAX_LINES) {
            lines = lines.subList(0, MAX_LINES);
        }
        int updateInterval = config.getInt("update-interval", 20);
        String dateFormat = config.getString("date-format", "MMM dd, yyyy");

        Map<String, WorldConfig> worldConfigs = new LinkedHashMap<>();
        ConfigurationSection worldsSection = config.getConfigurationSection("worlds");
        if (worldsSection != null) {
            for (String worldName : worldsSection.getKeys(false)) {
                String worldTitle = worldsSection.getString(worldName + ".title", title);
                List<String> worldLines = worldsSection.getStringList(worldName + ".lines");
                if (worldLines.size() > MAX_LINES) {
                    worldLines = worldLines.subList(0, MAX_LINES);
                }
                worldConfigs.put(worldName.toLowerCase(), new WorldConfig(worldTitle, worldLines));
            }
        }

        return new ScoreboardConfig(enabled, title, lines, updateInterval, dateFormat, worldConfigs);
    }

    private static ScoreboardConfig createDefault() {
        return new ScoreboardConfig(
                true,
                "&6&lCBNETWORK",
                List.of(
                        "&7Name:",
                        "&f%player_name%",
                        "",
                        "&7Rank:",
                        "&f%luckperms_prefix%",
                        "",
                        "&7Coins:",
                        "&e0",
                        "",
                        "&7Online:",
                        "&a%online_players%"
                ),
                20,
                "MMM dd, yyyy",
                new LinkedHashMap<>()
        );
    }

    /**
     * Returns whether the Scoreboard module is enabled.
     *
     * @return true if enabled
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Returns the default scoreboard title.
     *
     * @return the title string with color codes
     */
    public String getTitle() {
        return title;
    }

    /**
     * Returns the default scoreboard lines.
     *
     * @return unmodifiable list of lines
     */
    public List<String> getLines() {
        return Collections.unmodifiableList(lines);
    }

    /**
     * Returns the update interval in ticks.
     *
     * @return tick interval
     */
    public int getUpdateInterval() {
        return updateInterval;
    }

    /**
     * Returns the date format pattern used for the %date% placeholder.
     *
     * @return date format pattern
     */
    public String getDateFormat() {
        return dateFormat;
    }

    /**
     * Returns the world-specific configurations.
     *
     * @return map of world name to WorldConfig
     */
    public Map<String, WorldConfig> getWorldConfigs() {
        return Collections.unmodifiableMap(worldConfigs);
    }

    /**
     * Gets the configuration for a specific world, or the default if none exists.
     *
     * @param worldName the world name
     * @return the WorldConfig for the given world, or a default-based fallback
     */
    public WorldConfig getWorldConfig(String worldName) {
        return worldConfigs.getOrDefault(worldName.toLowerCase(),
                new WorldConfig(title, lines));
    }

    /**
     * Represents a world-specific scoreboard configuration.
     */
    public static class WorldConfig {
        private final String title;
        private final List<String> lines;

        /**
         * Creates a world-specific configuration.
         *
         * @param title the scoreboard title
         * @param lines the scoreboard lines
         */
        public WorldConfig(String title, List<String> lines) {
            this.title = title;
            this.lines = lines;
        }

        /**
         * Returns the scoreboard title for this world.
         *
         * @return title string
         */
        public String getTitle() {
            return title;
        }

        /**
         * Returns the scoreboard lines for this world.
         *
         * @return unmodifiable list of lines
         */
        public List<String> getLines() {
            return Collections.unmodifiableList(lines);
        }
    }
}

package de.cbnetwork.cbcore.modules.tab;

import de.cbnetwork.cbcore.config.ConfigManager;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuration model for the TAB module.
 * <p>
 * Loads from {@code modules/tab/config.yml} and provides access to
 * header-footer designs (with world-specific display conditions),
 * tab-list sorting configuration, and group weight ordering.
 */
public class TABConfig {

    private static final String CONFIG_PATH = "modules/tab/config.yml";

    private final int configVersion;
    private final boolean enabled;

    private final boolean headerFooterEnabled;
    private final int headerFooterUpdateInterval;
    private final boolean textShadow;
    private final Map<String, DesignConfig> designs;

    private final boolean tabListEnabled;
    private final boolean tabListTextShadow;
    private final String format;
    private final String sortingMode;
    private final List<String> groupsWeight;

    private final BelowNameConfig belowName;

    private TABConfig(int configVersion, boolean enabled,
                      boolean headerFooterEnabled, int headerFooterUpdateInterval,
                      boolean textShadow, Map<String, DesignConfig> designs,
                      boolean tabListEnabled, boolean tabListTextShadow,
                      String format, String sortingMode, List<String> groupsWeight,
                      BelowNameConfig belowName) {
        this.configVersion = configVersion;
        this.enabled = enabled;
        this.headerFooterEnabled = headerFooterEnabled;
        this.headerFooterUpdateInterval = headerFooterUpdateInterval;
        this.textShadow = textShadow;
        this.designs = designs;
        this.tabListEnabled = tabListEnabled;
        this.tabListTextShadow = tabListTextShadow;
        this.format = format;
        this.sortingMode = sortingMode;
        this.groupsWeight = groupsWeight;
        this.belowName = belowName;
    }

    /**
     * Loads the TAB configuration from {@code modules/tab/config.yml}.
     *
     * @param configManager the plugin configuration manager
     * @return a new TABConfig populated with values from the file
     */
    public static TABConfig load(ConfigManager configManager) {
        FileConfiguration config = configManager.getConfig(CONFIG_PATH);
        if (config == null) {
            return createDefault();
        }

        int configVersion = config.getInt("config-version", 1);
        boolean enabled = config.getBoolean("enabled", true);

        boolean hfEnabled = config.getBoolean("header-footer.enabled", true);
        int hfInterval = config.getInt("header-footer.update-interval", 20);
        boolean hfShadow = config.getBoolean("header-footer.text-shadow", false);

        Map<String, DesignConfig> designs = new LinkedHashMap<>();
        ConfigurationSection designsSection = config.getConfigurationSection("header-footer.designs");
        if (designsSection != null) {
            for (String key : designsSection.getKeys(false)) {
                String condition = designsSection.getString(key + ".display-condition");
                List<String> header = designsSection.getStringList(key + ".header");
                List<String> footer = designsSection.getStringList(key + ".footer");
                designs.put(key, new DesignConfig(condition, header, footer));
            }
        }

        boolean tlEnabled = config.getBoolean("tab-list.enabled", true);
        boolean tlShadow = config.getBoolean("tab-list.text-shadow", false);
        String format = config.getString("tab-list.format", "%luckperms_prefix%%player_name%%luckperms_suffix%");
        String sortingMode = config.getString("tab-list.sorting.mode", "groups");
        Object raw = config.get("tab-list.sorting.groups-weight");
        List<String> groupsWeight;
        if (raw instanceof List) {
            groupsWeight = config.getStringList("tab-list.sorting.groups-weight");
        } else if (raw instanceof String && !((String) raw).isEmpty()) {
            groupsWeight = List.of(((String) raw).split("\\s*,\\s*"));
        } else {
            groupsWeight = List.of();
        }

        boolean bnEnabled = config.getBoolean("belowname-objective.enabled", false);
        String bnTitle = config.getString("belowname-objective.title", "&cHealth");
        String bnValue = config.getString("belowname-objective.value", "%health%");
        String bnFancy = config.getString("belowname-objective.fancy-value", "&c%health%");
        String bnDefault = config.getString("belowname-objective.fancy-value-default", "0");
        BelowNameConfig belowName = new BelowNameConfig(bnEnabled, bnTitle, bnValue, bnFancy, bnDefault);

        return new TABConfig(configVersion, enabled,
                hfEnabled, hfInterval, hfShadow, designs,
                tlEnabled, tlShadow, format, sortingMode, groupsWeight, belowName);
    }

    private static TABConfig createDefault() {
        Map<String, DesignConfig> designs = new LinkedHashMap<>();
        designs.put("default", new DesignConfig(null,
                List.of("&6CBNetwork", "&7play.cbnetwork.net"),
                List.of("&7Discord:", "&ediscord.gg/cbnetwork")));

        return new TABConfig(1, true,
                true, 20, false, designs,
                true, false, "%luckperms_prefix%%player_name%%luckperms_suffix%",
                "groups", List.of("default"),
                new BelowNameConfig(false, "&cHealth", "%health%", "&c%health%", "0"));
    }

    public int getConfigVersion() { return configVersion; }
    public boolean isEnabled() { return enabled; }
    public boolean isHeaderFooterEnabled() { return headerFooterEnabled; }
    public int getHeaderFooterUpdateInterval() { return headerFooterUpdateInterval; }
    public boolean isTextShadow() { return textShadow; }
    public Map<String, DesignConfig> getDesigns() { return Collections.unmodifiableMap(designs); }
    public boolean isTabListEnabled() { return tabListEnabled; }
    public boolean isTabListTextShadow() { return tabListTextShadow; }
    public String getFormat() { return format; }
    public String getSortingMode() { return sortingMode; }
    public List<String> getGroupsWeight() { return Collections.unmodifiableList(groupsWeight); }
    public BelowNameConfig getBelowName() { return belowName; }

    /**
     * Configuration for the below-name objective display.
     */
    public static class BelowNameConfig {
        private final boolean enabled;
        private final String title;
        private final String value;
        private final String fancyValue;
        private final String fancyValueDefault;

        public BelowNameConfig(boolean enabled, String title, String value, String fancyValue, String fancyValueDefault) {
            this.enabled = enabled;
            this.title = title;
            this.value = value;
            this.fancyValue = fancyValue;
            this.fancyValueDefault = fancyValueDefault;
        }

        public boolean isEnabled() { return enabled; }
        public String getTitle() { return title; }
        public String getValue() { return value; }
        public String getFancyValue() { return fancyValue; }
        public String getFancyValueDefault() { return fancyValueDefault; }
    }

    /**
     * Represents a single header/footer design with an optional display condition.
     */
    public static class DesignConfig {
        private final String displayCondition;
        private final List<String> header;
        private final List<String> footer;

        public DesignConfig(String displayCondition, List<String> header, List<String> footer) {
            this.displayCondition = displayCondition;
            this.header = header;
            this.footer = footer;
        }

        public String getDisplayCondition() { return displayCondition; }
        public List<String> getHeader() { return Collections.unmodifiableList(header); }
        public List<String> getFooter() { return Collections.unmodifiableList(footer); }
    }
}

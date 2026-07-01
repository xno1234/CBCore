package de.cbnetwork.cbcore.modules.weather;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.configuration.file.FileConfiguration;

public class WeatherModule implements Module {

    private static final String MODULE_NAME = "weather";
    private static final String MESSAGES_PATH = "modules/weather/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private WeatherCommand command;

    public WeatherModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        FileConfiguration messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        WeatherMessages messages = new WeatherMessages(messagesConfig);
        this.command = new WeatherCommand(messages);

        for (String alias : new String[]{"day", "night", "noon", "midnight", "sun", "rain", "storm"}) {
            var cmd = plugin.getCommand(alias);
            if (cmd != null) {
                cmd.setExecutor(command);
            }
        }

        plugin.getSLF4JLogger().info("Weather module enabled");
    }

    @Override
    public void disable() {
        for (String alias : new String[]{"day", "night", "noon", "midnight", "sun", "rain", "storm"}) {
            var cmd = plugin.getCommand(alias);
            if (cmd != null) {
                cmd.setExecutor(null);
            }
        }

        plugin.getSLF4JLogger().info("Weather module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }
}

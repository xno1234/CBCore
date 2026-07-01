package de.cbnetwork.cbcore.modules.status;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.configuration.file.FileConfiguration;

public class StatusModule implements Module {

    private static final String MODULE_NAME = "status";
    private static final String MESSAGES_PATH = "modules/status/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private StatusCommand command;

    public StatusModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        FileConfiguration messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        StatusMessages messages = new StatusMessages(messagesConfig);
        this.command = new StatusCommand(messages);

        var cmd = plugin.getCommand("status");
        if (cmd != null) {
            cmd.setExecutor(command);
        }

        plugin.getSLF4JLogger().info("Status module enabled");
    }

    @Override
    public void disable() {
        var cmd = plugin.getCommand("status");
        if (cmd != null) {
            cmd.setExecutor(null);
        }

        plugin.getSLF4JLogger().info("Status module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }
}

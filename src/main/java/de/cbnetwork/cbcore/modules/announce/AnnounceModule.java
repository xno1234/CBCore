package de.cbnetwork.cbcore.modules.announce;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;

public class AnnounceModule implements Module {

    private static final String MODULE_NAME = "announce";
    private static final String MESSAGES_PATH = "modules/announce/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private AnnounceMessages messages;

    public AnnounceModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var moduleConfig = configManager.loadConfig("modules/announce/config.yml");

        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new AnnounceMessages(messagesConfig);

        plugin.getCommand("announce").setExecutor(new AnnounceCommand(plugin, messages, messagesConfig));
        plugin.getCommand("broadcast").setExecutor(new AnnounceCommand(plugin, messages, messagesConfig));

        plugin.getSLF4JLogger().info("Announce module enabled");
    }

    @Override
    public void disable() {
        plugin.getCommand("announce").setExecutor(null);
        plugin.getCommand("broadcast").setExecutor(null);

        plugin.getSLF4JLogger().info("Announce module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public AnnounceMessages getMessages() {
        return messages;
    }
}

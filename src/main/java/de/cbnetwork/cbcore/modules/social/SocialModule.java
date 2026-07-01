package de.cbnetwork.cbcore.modules.social;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.configuration.file.FileConfiguration;

public class SocialModule implements Module {

    private static final String MODULE_NAME = "social";
    private static final String MESSAGES_PATH = "modules/social/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private SocialCommand command;

    public SocialModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        FileConfiguration messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        SocialMessages messages = new SocialMessages(messagesConfig);
        this.command = new SocialCommand(messages);

        for (String alias : new String[]{"discord", "tiktok", "youtube", "website", "forum", "twitter"}) {
            var cmd = plugin.getCommand(alias);
            if (cmd != null) {
                cmd.setExecutor(command);
            }
        }

        plugin.getSLF4JLogger().info("Social module enabled");
    }

    @Override
    public void disable() {
        for (String alias : new String[]{"discord", "tiktok", "youtube", "website", "forum", "twitter"}) {
            var cmd = plugin.getCommand(alias);
            if (cmd != null) {
                cmd.setExecutor(null);
            }
        }

        plugin.getSLF4JLogger().info("Social module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }
}

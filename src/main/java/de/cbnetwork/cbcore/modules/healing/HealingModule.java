package de.cbnetwork.cbcore.modules.healing;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;

public class HealingModule implements Module {

    private static final String MODULE_NAME = "healing";
    private static final String MESSAGES_PATH = "modules/healing/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private HealListener healListener;
    private FeedCommand feedCommand;

    public HealingModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        var messages = new HealingMessages(messagesConfig);

        this.healListener = new HealListener(plugin, messages);
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(healListener, plugin));

        this.feedCommand = new FeedCommand(plugin, messages);
        var feedCmd = plugin.getCommand("feed");
        if (feedCmd != null) {
            feedCmd.setExecutor(feedCommand);
        }

        plugin.getSLF4JLogger().info("Healing module enabled");
    }

    @Override
    public void disable() {
        HandlerList.unregisterAll(healListener);

        var feedCmd = plugin.getCommand("feed");
        if (feedCmd != null) {
            feedCmd.setExecutor(null);
        }

        plugin.getSLF4JLogger().info("Healing module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }
}

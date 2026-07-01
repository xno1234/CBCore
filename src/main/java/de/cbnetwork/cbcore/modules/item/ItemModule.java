package de.cbnetwork.cbcore.modules.item;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;

public class ItemModule implements Module {

    private static final String MODULE_NAME = "item";
    private static final String MESSAGES_PATH = "modules/item/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private ItemMessages messages;

    public ItemModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        configManager.loadConfig("modules/item/config.yml");

        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new ItemMessages(messagesConfig);

        ItemCommand itemCommand = new ItemCommand(plugin, messages);
        plugin.getCommand("item").setExecutor(itemCommand);
        plugin.getCommand("item").setTabCompleter(itemCommand);
        plugin.getCommand("i").setExecutor(itemCommand);
        plugin.getCommand("i").setTabCompleter(itemCommand);

        plugin.getSLF4JLogger().info("Item module enabled");
    }

    @Override
    public void disable() {
        plugin.getCommand("item").setExecutor(null);
        plugin.getCommand("item").setTabCompleter(null);
        plugin.getCommand("i").setExecutor(null);
        plugin.getCommand("i").setTabCompleter(null);

        plugin.getSLF4JLogger().info("Item module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public ItemMessages getMessages() {
        return messages;
    }
}

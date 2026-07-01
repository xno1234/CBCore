package de.cbnetwork.cbcore.modules.chat;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.HandlerList;

public class ChatModule implements Module {

    private static final String MODULE_NAME = "chat";
    private static final String MESSAGES_PATH = "modules/chat/messages.yml";
    private static final String CONFIG_PATH = "modules/chat/config.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private ChatListener listener;
    private CommandSpyListener commandSpyListener;
    private ChatManager chatManager;

    public ChatModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        FileConfiguration configFile = configManager.loadConfig(CONFIG_PATH);
        ChatConfig config = ChatConfig.fromConfig(configFile);

        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        ChatMessages messages = new ChatMessages(messagesConfig);

        this.chatManager = new ChatManager(config.antiSpamCooldown());
        this.listener = new ChatListener(messages, chatManager, config);
        this.commandSpyListener = new CommandSpyListener(chatManager);

        // Delay event registration by 1 tick to avoid PlugmanX classloader deadlock
        Bukkit.getScheduler().runTask(plugin, () -> {
            Bukkit.getPluginManager().registerEvents(listener, plugin);
            Bukkit.getPluginManager().registerEvents(commandSpyListener, plugin);
        });

        plugin.getCommand("togglechat").setExecutor(new ToggleChatCommand(messages, chatManager));
        plugin.getCommand("clearchat").setExecutor(new ClearChatCommand(messages));
        plugin.getCommand("slowchat").setExecutor(new SlowChatCommand(messages, chatManager));
        plugin.getCommand("commandspy").setExecutor(new CommandSpyCommand(messages, chatManager));

        plugin.getSLF4JLogger().info("Chat module enabled");
    }

    @Override
    public void disable() {
        if (listener != null) {
            HandlerList.unregisterAll(listener);
        }
        if (commandSpyListener != null) {
            HandlerList.unregisterAll(commandSpyListener);
        }
        if (chatManager != null) {
            chatManager.clear();
        }
        plugin.getCommand("togglechat").setExecutor(null);
        plugin.getCommand("clearchat").setExecutor(null);
        plugin.getCommand("slowchat").setExecutor(null);
        plugin.getCommand("commandspy").setExecutor(null);
        plugin.getSLF4JLogger().info("Chat module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }
}

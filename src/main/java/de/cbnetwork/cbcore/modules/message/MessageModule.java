package de.cbnetwork.cbcore.modules.message;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;

public class MessageModule implements Module {

    private static final String MODULE_NAME = "message";
    private static final String MESSAGES_PATH = "modules/message/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private MessageManager manager;
    private MsgCommand msgCommand;
    private ReplyCommand replyCommand;
    private SocialSpyCommand socialSpyCommand;

    public MessageModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        var messages = new MessageMessages(messagesConfig);

        this.manager = new MessageManager();

        this.msgCommand = new MsgCommand(plugin, messages, manager);
        this.replyCommand = new ReplyCommand(plugin, messages, manager);
        this.socialSpyCommand = new SocialSpyCommand(messages, manager);

        var msgCmd = plugin.getCommand("msg");
        if (msgCmd != null) {
            msgCmd.setExecutor(msgCommand);
        }

        var replyCmd = plugin.getCommand("reply");
        if (replyCmd != null) {
            replyCmd.setExecutor(replyCommand);
        }

        var rCmd = plugin.getCommand("r");
        if (rCmd != null) {
            rCmd.setExecutor(replyCommand);
        }

        var socialSpyCmd = plugin.getCommand("socialspy");
        if (socialSpyCmd != null) {
            socialSpyCmd.setExecutor(socialSpyCommand);
        }

        plugin.getSLF4JLogger().info("Message module enabled");
    }

    @Override
    public void disable() {
        var msgCmd = plugin.getCommand("msg");
        if (msgCmd != null) {
            msgCmd.setExecutor(null);
        }

        var replyCmd = plugin.getCommand("reply");
        if (replyCmd != null) {
            replyCmd.setExecutor(null);
        }

        var rCmd = plugin.getCommand("r");
        if (rCmd != null) {
            rCmd.setExecutor(null);
        }

        var socialSpyCmd = plugin.getCommand("socialspy");
        if (socialSpyCmd != null) {
            socialSpyCmd.setExecutor(null);
        }

        plugin.getSLF4JLogger().info("Message module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }
}

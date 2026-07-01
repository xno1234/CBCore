package de.cbnetwork.cbcore.modules.chat;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ToggleChatCommand implements CommandExecutor {

    private static final String PERM_TOGGLE = "cbcore.togglechat";

    private final ChatMessages messages;
    private final ChatManager chatManager;

    public ToggleChatCommand(ChatMessages messages, ChatManager chatManager) {
        this.messages = messages;
        this.chatManager = chatManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission(PERM_TOGGLE)) {
            messages.send(sender, "no-permission");
            return true;
        }

        boolean nowOff = chatManager.toggleChat(player);
        if (nowOff) {
            messages.send(player, "togglechat-off");
        } else {
            messages.send(player, "togglechat-on");
        }
        return true;
    }
}

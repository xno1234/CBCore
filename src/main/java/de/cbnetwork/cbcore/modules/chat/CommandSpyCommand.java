package de.cbnetwork.cbcore.modules.chat;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class CommandSpyCommand implements CommandExecutor {

    private static final String PERM_COMMANDSPY = "cbcore.commandspy";

    private final ChatMessages messages;
    private final ChatManager chatManager;

    public CommandSpyCommand(ChatMessages messages, ChatManager chatManager) {
        this.messages = messages;
        this.chatManager = chatManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission(PERM_COMMANDSPY)) {
            messages.send(sender, "no-permission");
            return true;
        }

        boolean enabled = chatManager.toggleCommandSpy(player);
        if (enabled) {
            messages.send(player, "commandspy-enabled");
        } else {
            messages.send(player, "commandspy-disabled");
        }
        return true;
    }
}

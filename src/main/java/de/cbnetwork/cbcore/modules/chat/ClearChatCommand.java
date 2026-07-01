package de.cbnetwork.cbcore.modules.chat;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ClearChatCommand implements CommandExecutor {

    private static final String PERM_CLEAR = "cbcore.clearchat";

    private final ChatMessages messages;

    public ClearChatCommand(ChatMessages messages) {
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_CLEAR)) {
            messages.send(sender, "no-permission");
            return true;
        }

        for (Player online : Bukkit.getOnlinePlayers()) {
            for (int i = 0; i < 100; i++) {
                online.sendMessage("");
            }
        }
        Bukkit.getConsoleSender().sendMessage("");

        messages.send(sender, "clearchat-done", "player", sender.getName());
        return true;
    }
}

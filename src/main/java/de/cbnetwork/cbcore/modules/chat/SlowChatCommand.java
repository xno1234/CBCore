package de.cbnetwork.cbcore.modules.chat;

import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SlowChatCommand implements CommandExecutor {

    private static final String PERM_SLOW = "cbcore.slowchat";

    private final ChatMessages messages;
    private final ChatManager chatManager;

    public SlowChatCommand(ChatMessages messages, ChatManager chatManager) {
        this.messages = messages;
        this.chatManager = chatManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_SLOW)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 1) {
            int current = chatManager.getSlowModeCooldown();
            if (current > 0) {
                messages.send(sender, "slowchat-status", "seconds", String.valueOf(current));
            } else {
                messages.send(sender, "slowchat-disabled");
            }
            return true;
        }

        try {
            int seconds = Integer.parseInt(args[0]);
            if (seconds <= 0) {
                chatManager.setSlowModeCooldown(0);
                broadcast("slowchat-now-disabled");
            } else {
                chatManager.setSlowModeCooldown(seconds);
                broadcast("slowchat-set", "seconds", String.valueOf(seconds));
            }
        } catch (NumberFormatException e) {
            messages.send(sender, "slowchat-usage");
        }
        return true;
    }

    private void broadcast(String key, String... placeholders) {
        String msg = ColorUtils.legacy(messages.get(key, placeholders));
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.sendMessage(msg);
        }
        Bukkit.getConsoleSender().sendMessage(msg);
    }
}

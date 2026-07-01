package de.cbnetwork.cbcore.modules.message;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SocialSpyCommand implements CommandExecutor {

    private final MessageMessages messages;
    private final MessageManager manager;

    public SocialSpyCommand(MessageMessages messages, MessageManager manager) {
        this.messages = messages;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "console-usage", "label", label);
            return true;
        }

        if (!player.hasPermission("cbcore.socialspy")) {
            messages.send(player, "no-permission");
            return true;
        }

        boolean enabled = manager.toggleSocialSpy(player);
        if (enabled) {
            messages.send(player, "socialspy-enabled");
        } else {
            messages.send(player, "socialspy-disabled");
        }

        return true;
    }
}

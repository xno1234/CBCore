package de.cbnetwork.cbcore.modules.social;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public class SocialCommand implements CommandExecutor {

    private static final Map<String, String> COMMAND_MESSAGE_KEYS = Map.of(
            "discord", "discord",
            "tiktok", "tiktok",
            "youtube", "youtube",
            "website", "website",
            "forum", "forum",
            "twitter", "twitter"
    );

    private final SocialMessages messages;

    public SocialCommand(SocialMessages messages) {
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String commandName = command.getName().toLowerCase();
        String messageKey = COMMAND_MESSAGE_KEYS.get(commandName);

        if (messageKey == null) {
            return false;
        }

        if (!(sender instanceof Player player)) {
            messages.send(sender, "console-usage", "label", label);
            return true;
        }

        if (!player.hasPermission("cbcore.social")) {
            messages.send(player, "no-permission");
            return true;
        }

        messages.sendSocial(player, messageKey);
        return true;
    }
}

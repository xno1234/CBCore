package de.cbnetwork.cbcore.modules.message;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.stream.Collectors;

public class ReplyCommand implements CommandExecutor {

    private final CBCore plugin;
    private final MessageMessages messages;
    private final MessageManager manager;

    public ReplyCommand(CBCore plugin, MessageMessages messages, MessageManager manager) {
        this.plugin = plugin;
        this.messages = messages;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "console-usage", "label", label);
            return true;
        }

        if (!player.hasPermission("cbcore.reply")) {
            messages.send(player, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(player, "reply-usage");
            return true;
        }

        Player target = manager.getLastConversation(player);
        if (target == null) {
            messages.send(player, "reply-no-target");
            return true;
        }

        String message = Arrays.stream(args).collect(Collectors.joining(" "));

        manager.setLastConversation(player, target);

        messages.send(player, "msg-sent", "player", target.getName(), "message", message);
        messages.send(target, "msg-received", "player", player.getName(), "message", message);

        for (var spyUuid : manager.getSocialSpies()) {
            Player spy = plugin.getServer().getPlayer(spyUuid);
            if (spy != null && !spy.equals(player) && !spy.equals(target)) {
                messages.send(spy, "socialspy-format", "sender", player.getName(), "target", target.getName(), "message", message);
            }
        }

        return true;
    }
}

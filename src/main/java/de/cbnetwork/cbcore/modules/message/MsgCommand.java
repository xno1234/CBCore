package de.cbnetwork.cbcore.modules.message;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.stream.Collectors;

public class MsgCommand implements CommandExecutor {

    private final CBCore plugin;
    private final MessageMessages messages;
    private final MessageManager manager;

    public MsgCommand(CBCore plugin, MessageMessages messages, MessageManager manager) {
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

        if (!player.hasPermission("cbcore.msg")) {
            messages.send(player, "no-permission");
            return true;
        }

        if (args.length < 2) {
            messages.send(player, "msg-usage");
            return true;
        }

        Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null) {
            messages.send(player, "player-not-found", "player", args[0]);
            return true;
        }

        if (target.equals(player)) {
            messages.send(player, "msg-self");
            return true;
        }

        String message = Arrays.stream(args).skip(1).collect(Collectors.joining(" "));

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

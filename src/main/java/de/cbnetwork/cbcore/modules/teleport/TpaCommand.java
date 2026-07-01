package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TpaCommand implements CommandExecutor {

    private final CBCore plugin;
    private final TeleportMessages messages;
    private final TeleportManager manager;

    public TpaCommand(CBCore plugin, TeleportMessages messages, TeleportManager manager) {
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

        if (!player.hasPermission("cbcore.tpa")) {
            messages.send(player, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(player, "console-usage", "label", label);
            return true;
        }

        Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null) {
            messages.send(player, "player-not-found", "player", args[0]);
            return true;
        }

        if (target.equals(player)) {
            messages.send(player, "tpa-self");
            return true;
        }

        if (!manager.sendRequest(player, target)) {
            messages.send(player, "tpa-pending", "target", target.getName());
            return true;
        }

        messages.send(player, "tpa-request-sent", "target", target.getName());
        messages.sendRaw(target, "tpa-request-received", "sender", player.getName());
        return true;
    }
}

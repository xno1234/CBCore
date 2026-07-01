package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TphereCommand implements CommandExecutor {

    private final CBCore plugin;
    private final TeleportMessages messages;

    public TphereCommand(CBCore plugin, TeleportMessages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "console-usage", "label", label);
            return true;
        }

        if (!player.hasPermission("cbcore.tphere")) {
            messages.send(player, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(player, "tphere-usage");
            return true;
        }

        Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null) {
            messages.send(player, "player-not-found", "player", args[0]);
            return true;
        }

        if (target.equals(player)) {
            messages.send(player, "tphere-self");
            return true;
        }

        target.teleport(player.getLocation());
        messages.send(player, "tphere-success", "player", target.getName());
        messages.send(target, "tphere-target", "player", player.getName());
        return true;
    }
}

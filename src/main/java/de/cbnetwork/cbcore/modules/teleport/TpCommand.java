package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TpCommand implements CommandExecutor {

    private final CBCore plugin;
    private final TeleportMessages messages;

    public TpCommand(CBCore plugin, TeleportMessages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("cbcore.tp")) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(sender, "tp-usage");
            return true;
        }

        Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null) {
            messages.send(sender, "player-not-found", "player", args[0]);
            return true;
        }

        if (args.length >= 2 && sender.hasPermission("cbcore.tp.others")) {
            Player player = plugin.getServer().getPlayer(args[0]);
            target = plugin.getServer().getPlayer(args[1]);
            if (player == null) {
                messages.send(sender, "player-not-found", "player", args[0]);
                return true;
            }
            if (target == null) {
                messages.send(sender, "player-not-found", "player", args[1]);
                return true;
            }
            player.teleport(target.getLocation());
            messages.send(sender, "tp-success-other", "player", player.getName(), "target", target.getName());
            return true;
        }

        if (!(sender instanceof Player player)) {
            messages.send(sender, "tp-usage");
            return true;
        }

        player.teleport(target.getLocation());
        messages.send(player, "tp-success", "target", target.getName());
        return true;
    }
}

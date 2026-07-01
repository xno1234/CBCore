package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.modules.teleport.TeleportManager.TpaRequest;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TpacceptCommand implements CommandExecutor {

    private final CBCore plugin;
    private final TeleportMessages messages;
    private final TeleportManager manager;

    public TpacceptCommand(CBCore plugin, TeleportMessages messages, TeleportManager manager) {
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

        if (!player.hasPermission("cbcore.tpaccept")) {
            messages.send(player, "no-permission");
            return true;
        }

        TpaRequest request;
        if (args.length > 0) {
            Player senderPlayer = plugin.getServer().getPlayer(args[0]);
            if (senderPlayer == null) {
                messages.send(player, "player-not-found", "player", args[0]);
                return true;
            }
            request = manager.getRequestFrom(senderPlayer);
            if (request == null || !request.target.equals(player.getUniqueId())) {
                messages.send(player, "tpa-no-request");
                return true;
            }
        } else {
            request = manager.getRequestTo(player);
            if (request == null) {
                messages.send(player, "tpa-no-request");
                return true;
            }
        }

        Player requester = plugin.getServer().getPlayer(request.sender);
        if (requester == null || !requester.isOnline()) {
            messages.send(player, "player-not-found", "player", "Sender");
            manager.removeRequest(request.sender);
            return true;
        }

        manager.removeRequest(request.sender);
        if (request.tpaHere) {
            manager.teleport(player, requester.getLocation());
            messages.send(requester, "tpahere-accepted-sender", "target", player.getName());
            messages.send(player, "tpahere-accepted-target", "sender", requester.getName());
        } else {
            manager.teleport(requester, player.getLocation());
            messages.send(requester, "tpa-accepted-sender", "target", player.getName());
            messages.send(player, "tpa-accepted-target", "sender", requester.getName());
        }
        return true;
    }
}

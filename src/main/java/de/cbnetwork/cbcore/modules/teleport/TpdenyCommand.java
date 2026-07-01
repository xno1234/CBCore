package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.modules.teleport.TeleportManager.TpaRequest;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TpdenyCommand implements CommandExecutor {

    private final CBCore plugin;
    private final TeleportMessages messages;
    private final TeleportManager manager;

    public TpdenyCommand(CBCore plugin, TeleportMessages messages, TeleportManager manager) {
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

        if (!player.hasPermission("cbcore.tpdeny")) {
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
        manager.removeRequest(request.sender);

        if (requester != null && requester.isOnline()) {
            messages.send(requester, "tpa-denied-sender", "target", player.getName());
        }
        messages.send(player, "tpa-denied-target", "sender", requester != null ? requester.getName() : "Unknown");
        return true;
    }
}

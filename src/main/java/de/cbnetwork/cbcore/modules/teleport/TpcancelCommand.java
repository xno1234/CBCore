package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.modules.teleport.TeleportManager.TpaRequest;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TpcancelCommand implements CommandExecutor {

    private final CBCore plugin;
    private final TeleportMessages messages;
    private final TeleportManager manager;

    public TpcancelCommand(CBCore plugin, TeleportMessages messages, TeleportManager manager) {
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

        if (!player.hasPermission("cbcore.tpcancel")) {
            messages.send(player, "no-permission");
            return true;
        }

        TpaRequest request = manager.getRequestFrom(player);
        if (request == null) {
            messages.send(player, "tpa-no-request");
            return true;
        }

        Player target = plugin.getServer().getPlayer(request.target);
        manager.removeRequest(player.getUniqueId());

        messages.send(player, "tpa-request-cancelled", "target", target != null ? target.getName() : "Unknown");
        if (target != null && target.isOnline()) {
            messages.send(target, "tpa-cancelled-other", "sender", player.getName());
        }
        return true;
    }
}

package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TpahereCommand implements CommandExecutor {

    private final CBCore plugin;
    private final TeleportMessages messages;
    private final TeleportManager manager;

    public TpahereCommand(CBCore plugin, TeleportMessages messages, TeleportManager manager) {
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

        if (!player.hasPermission("cbcore.tpahere")) {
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
            messages.send(player, "tpahere-self");
            return true;
        }

        if (!manager.sendRequest(player, target, true)) {
            messages.send(player, "tpahere-pending", "target", target.getName());
            return true;
        }

        messages.send(player, "tpahere-request-sent", "target", target.getName());
        messages.sendRaw(target, "tpahere-request-received", "sender", player.getName());
        return true;
    }
}

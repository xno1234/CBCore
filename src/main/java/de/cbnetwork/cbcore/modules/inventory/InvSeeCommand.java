package de.cbnetwork.cbcore.modules.inventory;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class InvSeeCommand implements CommandExecutor {

    private final InventoryMessages messages;
    private final InventoryModule module;

    public InvSeeCommand(InventoryMessages messages, InventoryModule module) {
        this.messages = messages;
        this.module = module;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission("cbcore.invsee")) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 1) {
            messages.send(sender, "usage");
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            messages.send(sender, "player-not-found", "player", args[0]);
            return true;
        }

        if (target.equals(player)) {
            messages.send(sender, "self");
            return true;
        }

        boolean admin = player.hasPermission("cbcore.invsee.admin");
        module.openInvSee(player, target, admin);
        messages.send(sender, admin ? "opened-admin" : "opened", "player", target.getName());
        return true;
    }
}

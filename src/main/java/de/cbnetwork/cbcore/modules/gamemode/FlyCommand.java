package de.cbnetwork.cbcore.modules.gamemode;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class FlyCommand implements CommandExecutor {

    private final CBCore plugin;
    private final FlyMessages messages;
    private final FlyManager flyManager;

    public FlyCommand(CBCore plugin, FlyMessages messages, FlyManager flyManager) {
        this.plugin = plugin;
        this.messages = messages;
        this.flyManager = flyManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0) {
            if (!sender.hasPermission("cbcore.fly.others")) {
                messages.send(sender, "no-permission");
                return true;
            }
            Player target = plugin.getServer().getPlayer(args[0]);
            if (target == null) {
                messages.send(sender, "player-not-found", "player", args[0]);
                return true;
            }
            boolean state = flyManager.toggle(target);
            messages.send(target, state ? "fly-enabled" : "fly-disabled");
            messages.send(sender, "fly-other", "player", target.getName(),
                    "state", state ? messages.get("fly-state-on") : messages.get("fly-state-off"));
            return true;
        }

        if (!(sender instanceof Player player)) {
            messages.send(sender, "fly-console");
            return true;
        }

        if (!player.hasPermission("cbcore.fly")) {
            messages.send(player, "no-permission");
            return true;
        }

        boolean state = flyManager.toggle(player);
        messages.send(player, state ? "fly-enabled" : "fly-disabled");
        return true;
    }
}

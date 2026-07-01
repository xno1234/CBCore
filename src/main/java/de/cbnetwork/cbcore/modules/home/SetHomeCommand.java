package de.cbnetwork.cbcore.modules.home;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SetHomeCommand implements CommandExecutor {

    private static final String PERM_SETHOME = "cbcore.sethome";

    private final CBCore plugin;
    private final HomeMessages messages;
    private final HomeModule homeModule;

    public SetHomeCommand(CBCore plugin, HomeMessages messages, HomeModule homeModule) {
        this.plugin = plugin;
        this.messages = messages;
        this.homeModule = homeModule;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission(PERM_SETHOME)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 1) {
            messages.send(sender, "usage-sethome");
            return true;
        }

        String homeName = args[0];

        if (!homeModule.homeExists(player.getUniqueId(), homeName)
                && homeModule.getHomeCount(player.getUniqueId()) >= homeModule.getMaxHomes()) {
            messages.send(player, "max-homes", "max", String.valueOf(homeModule.getMaxHomes()));
            return true;
        }

        homeModule.setHome(player.getUniqueId(), homeName, player.getLocation());
        messages.send(player, "set", "home", homeName);
        return true;
    }
}

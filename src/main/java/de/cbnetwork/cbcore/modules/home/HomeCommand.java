package de.cbnetwork.cbcore.modules.home;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public class HomeCommand implements CommandExecutor, TabCompleter {

    private static final String PERM_HOME = "cbcore.home";

    private final CBCore plugin;
    private final HomeMessages messages;
    private final HomeModule homeModule;
    private final HomeGui homeGui;

    public HomeCommand(CBCore plugin, HomeMessages messages, HomeModule homeModule, HomeGui homeGui) {
        this.plugin = plugin;
        this.messages = messages;
        this.homeModule = homeModule;
        this.homeGui = homeGui;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission(PERM_HOME)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            homeGui.open(player);
            return true;
        }

        String homeName = args[0];
        Location location = homeModule.getHome(player.getUniqueId(), homeName);
        if (location == null) {
            messages.send(player, "not-found", "home", homeName);
            return true;
        }

        player.teleport(location);
        messages.send(player, "teleported", "home", homeName);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender instanceof Player player) {
            return homeModule.getHomeNames(player.getUniqueId()).stream()
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}

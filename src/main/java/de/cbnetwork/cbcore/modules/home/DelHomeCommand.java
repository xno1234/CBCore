package de.cbnetwork.cbcore.modules.home;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public class DelHomeCommand implements CommandExecutor, TabCompleter {

    private static final String PERM_DELHOME = "cbcore.delhome";

    private final CBCore plugin;
    private final HomeMessages messages;
    private final HomeModule homeModule;

    public DelHomeCommand(CBCore plugin, HomeMessages messages, HomeModule homeModule) {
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

        if (!player.hasPermission(PERM_DELHOME)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 1) {
            messages.send(sender, "usage-delhome");
            return true;
        }

        String homeName = args[0];
        if (!homeModule.homeExists(player.getUniqueId(), homeName)) {
            messages.send(player, "not-found", "home", homeName);
            return true;
        }

        homeModule.removeHome(player.getUniqueId(), homeName);
        messages.send(player, "deleted", "home", homeName);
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

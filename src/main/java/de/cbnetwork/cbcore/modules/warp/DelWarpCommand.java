package de.cbnetwork.cbcore.modules.warp;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public class DelWarpCommand implements CommandExecutor, TabCompleter {

    private static final String PERM_DELWARP = "cbcore.delwarp";

    private final CBCore plugin;
    private final WarpMessages messages;
    private final WarpModule warpModule;

    public DelWarpCommand(CBCore plugin, WarpMessages messages, WarpModule warpModule) {
        this.plugin = plugin;
        this.messages = messages;
        this.warpModule = warpModule;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission(PERM_DELWARP)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 1) {
            messages.send(sender, "usage-del");
            return true;
        }

        String warpName = args[0];
        if (!warpModule.warpExists(warpName)) {
            messages.send(player, "not-found", "warp", warpName);
            return true;
        }

        warpModule.removeWarp(warpName);
        messages.send(player, "deleted", "warp", warpName);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return warpModule.getWarpNames().stream()
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}

package de.cbnetwork.cbcore.modules.warp;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class WarpCommand implements CommandExecutor, TabCompleter {

    private static final String PERM_WARP = "cbcore.warp";

    private final CBCore plugin;
    private final WarpMessages messages;
    private final WarpModule warpModule;

    public WarpCommand(CBCore plugin, WarpMessages messages, WarpModule warpModule) {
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

        if (!player.hasPermission(PERM_WARP)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 1) {
            listWarps(player);
            return true;
        }

        String warpName = args[0];
        Location location = warpModule.getWarp(warpName);
        if (location == null) {
            messages.send(player, "not-found", "warp", warpName);
            return true;
        }

        player.teleport(location);
        messages.send(player, "teleported", "warp", warpName);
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

    private void listWarps(Player player) {
        List<String> warpNames = new ArrayList<>(warpModule.getWarpNames());

        if (warpNames.isEmpty()) {
            messages.send(player, "no-warps");
            return;
        }

        messages.send(player, "header", "page", "1", "max", "1");
        for (String name : warpNames) {
            messages.send(player, "entry", "warp", name);
        }
    }
}

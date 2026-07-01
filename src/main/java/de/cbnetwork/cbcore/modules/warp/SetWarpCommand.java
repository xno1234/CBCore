package de.cbnetwork.cbcore.modules.warp;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SetWarpCommand implements CommandExecutor {

    private static final String PERM_SETWARP = "cbcore.setwarp";

    private final CBCore plugin;
    private final WarpMessages messages;
    private final WarpModule warpModule;

    public SetWarpCommand(CBCore plugin, WarpMessages messages, WarpModule warpModule) {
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

        if (!player.hasPermission(PERM_SETWARP)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 1) {
            messages.send(sender, "usage-set");
            return true;
        }

        String warpName = args[0];
        warpModule.setWarp(warpName, player.getLocation());
        messages.send(player, "set", "warp", warpName);
        return true;
    }
}

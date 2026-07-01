package de.cbnetwork.cbcore.modules.warp;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class WarpsCommand implements CommandExecutor {

    private static final String PERM_WARPS = "cbcore.warps";

    private final CBCore plugin;
    private final WarpMessages messages;
    private final WarpModule warpModule;

    public WarpsCommand(CBCore plugin, WarpMessages messages, WarpModule warpModule) {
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

        if (!player.hasPermission(PERM_WARPS)) {
            messages.send(sender, "no-permission");
            return true;
        }

        List<String> warpNames = new ArrayList<>(warpModule.getWarpNames());

        if (warpNames.isEmpty()) {
            messages.send(player, "no-warps");
            return true;
        }

        int page = 1;
        if (args.length > 0) {
            try {
                page = Math.max(1, Integer.parseInt(args[0]));
            } catch (NumberFormatException ignored) {
            }
        }

        int perPage = 10;
        int totalPages = (int) Math.ceil((double) warpNames.size() / perPage);
        page = Math.min(page, totalPages);

        int fromIndex = (page - 1) * perPage;
        int toIndex = Math.min(fromIndex + perPage, warpNames.size());
        List<String> pageWarps = warpNames.subList(fromIndex, toIndex);

        messages.send(player, "header", "page", String.valueOf(page), "max", String.valueOf(totalPages));
        for (String warpName : pageWarps) {
            messages.send(player, "entry", "warp", warpName);
        }
        return true;
    }
}

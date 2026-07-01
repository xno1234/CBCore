package de.cbnetwork.cbcore.modules.home;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class HomesCommand implements CommandExecutor {

    private static final String PERM_HOMES = "cbcore.homes";

    private final CBCore plugin;
    private final HomeMessages messages;
    private final HomeModule homeModule;

    public HomesCommand(CBCore plugin, HomeMessages messages, HomeModule homeModule) {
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

        if (!player.hasPermission(PERM_HOMES)) {
            messages.send(sender, "no-permission");
            return true;
        }

        List<String> homeNames = new ArrayList<>(homeModule.getHomeNames(player.getUniqueId()));

        if (homeNames.isEmpty()) {
            messages.send(player, "no-homes");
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
        int totalPages = (int) Math.ceil((double) homeNames.size() / perPage);
        page = Math.min(page, totalPages);

        int fromIndex = (page - 1) * perPage;
        int toIndex = Math.min(fromIndex + perPage, homeNames.size());
        List<String> pageHomes = homeNames.subList(fromIndex, toIndex);

        messages.send(player, "header", "page", String.valueOf(page), "max", String.valueOf(totalPages));
        for (String homeName : pageHomes) {
            messages.send(player, "entry", "home", homeName);
        }
        return true;
    }
}

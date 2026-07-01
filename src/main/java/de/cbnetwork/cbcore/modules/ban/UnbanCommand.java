package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class UnbanCommand implements CommandExecutor {

    private static final String PERM_UNBAN = "cbcore.unban";

    private final CBCore plugin;
    private final BanManager banManager;
    private final BanMessages messages;
    private final PunishmentHistory history;

    public UnbanCommand(CBCore plugin, BanManager banManager, BanMessages messages, PunishmentHistory history) {
        this.plugin = plugin;
        this.banManager = banManager;
        this.messages = messages;
        this.history = history;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_UNBAN)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(sender, "usage-unban");
            return true;
        }

        String targetName = args[0];
        OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(targetName);

        if (target == null || !target.hasPlayedBefore()) {
            messages.send(sender, "player-not-found", "player", targetName);
            return true;
        }

        if (!banManager.isBanned(target.getUniqueId())) {
            messages.send(sender, "not-banned", "player", targetName);
            return true;
        }

        banManager.unban(target.getUniqueId());
        messages.send(sender, "unban-success", "player", targetName);

        history.addEntry(target.getUniqueId(), "Unban", "Entbannt", sender.getName());

        plugin.getSLF4JLogger().info("{} unbanned by {}", targetName, sender.getName());
        return true;
    }
}

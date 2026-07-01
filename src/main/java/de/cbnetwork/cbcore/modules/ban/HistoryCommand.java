package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.UUID;

public class HistoryCommand implements CommandExecutor {

    private static final String PERM_HISTORY = "cbcore.history";

    private final CBCore plugin;
    private final BanMessages messages;
    private final PunishmentHistory history;

    public HistoryCommand(CBCore plugin, BanMessages messages, PunishmentHistory history) {
        this.plugin = plugin;
        this.messages = messages;
        this.history = history;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_HISTORY)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(sender, "usage-history");
            return true;
        }

        String targetName = args[0];
        OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(targetName);
        if (target == null) {
            messages.send(sender, "player-not-found", "player", targetName);
            return true;
        }

        UUID uuid = target.getUniqueId();
        List<PunishmentHistory.HistoryEntry> entries = history.getHistory(uuid);

        sender.sendMessage(ColorUtils.legacy(
                messages.get("history-header", "player", targetName)));

        if (entries.isEmpty()) {
            sender.sendMessage(ColorUtils.legacy(messages.getRaw("history-empty")));
        } else {
            for (PunishmentHistory.HistoryEntry entry : entries) {
                sender.sendMessage(ColorUtils.legacy(
                        messages.get("history-entry",
                                "type", entry.type(),
                                "sender", entry.sender(),
                                "reason", entry.reason(),
                                "date", entry.date())));
            }
        }

        sender.sendMessage(ColorUtils.legacy(messages.getRaw("history-footer")));
        return true;
    }
}

package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

public class BanCommand implements CommandExecutor {

    private static final String PERM_BAN = "cbcore.ban";

    private final CBCore plugin;
    private final BanManager banManager;
    private final BanMessages messages;
    private final PunishmentHistory history;

    public BanCommand(CBCore plugin, BanManager banManager, BanMessages messages, PunishmentHistory history) {
        this.plugin = plugin;
        this.banManager = banManager;
        this.messages = messages;
        this.history = history;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_BAN)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 2) {
            messages.send(sender, "usage-ban");
            return true;
        }

        String targetName = args[0];
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            messages.send(sender, "player-not-found", "player", targetName);
            return true;
        }

        UUID targetUuid = target.getUniqueId();

        if (banManager.isBanned(targetUuid)) {
            messages.send(sender, "already-banned", "player", targetName);
            return true;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < args.length; i++) {
            if (i > 1) sb.append(" ");
            sb.append(args[i]);
        }
        String reason = sb.toString();

        String senderName = sender instanceof Player player ? player.getName() : "Console";
        banManager.ban(targetUuid, targetName, reason, senderName, 0);

        kickBannedPlayer(target, reason, senderName);

        Bukkit.broadcast(ColorUtils.toComponent(
                messages.get("banned-broadcast",
                        "player", targetName,
                        "sender", senderName,
                        "reason", reason)));

        history.addEntry(targetUuid, "Ban", reason, senderName);

        plugin.getSLF4JLogger().info("{} banned {} | Reason: {} | Permanent", senderName, targetName, reason);
        return true;
    }

    private void kickBannedPlayer(Player player, String reason, String bannedBy) {
        String date = Instant.now().toString().replace("T", " ").substring(0, 19);
        String kickMsg = messages.getJoined("banned-kick-message", "\n",
                "reason", reason,
                "sender", bannedBy,
                "date", date);
        player.kick(ColorUtils.toComponent(kickMsg));
    }
}

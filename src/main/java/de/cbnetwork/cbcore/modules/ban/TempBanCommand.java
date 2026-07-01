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

public class TempBanCommand implements CommandExecutor {

    private static final String PERM_TEMPBAN = "cbcore.tempban";

    private final CBCore plugin;
    private final BanManager banManager;
    private final BanMessages messages;
    private final PunishmentHistory history;

    public TempBanCommand(CBCore plugin, BanManager banManager, BanMessages messages, PunishmentHistory history) {
        this.plugin = plugin;
        this.banManager = banManager;
        this.messages = messages;
        this.history = history;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_TEMPBAN)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 3) {
            messages.send(sender, "usage-tempban");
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

        long duration = parseDuration(args[1]);
        if (duration <= 0) {
            messages.send(sender, "usage-tempban");
            return true;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 2; i < args.length; i++) {
            if (i > 2) sb.append(" ");
            sb.append(args[i]);
        }
        String reason = sb.toString();

        String senderName = sender instanceof Player player ? player.getName() : "Console";
        banManager.ban(targetUuid, targetName, reason, senderName, duration);

        kickTempBannedPlayer(target, reason, senderName, duration);

        Bukkit.broadcast(ColorUtils.toComponent(
                messages.get("tempbanned-broadcast",
                        "player", targetName,
                        "sender", senderName,
                        "reason", reason,
                        "duration", formatDuration(duration))));

        history.addEntry(targetUuid, "TempBan", reason + " (" + formatDuration(duration) + ")", senderName);

        plugin.getSLF4JLogger().info("{} tempbanned {} | Reason: {} | Duration: {}",
                senderName, targetName, reason, formatDuration(duration));
        return true;
    }

    private void kickTempBannedPlayer(Player player, String reason, String bannedBy, long duration) {
        String date = Instant.now().toString().replace("T", " ").substring(0, 19);
        String kickMsg = messages.getJoined("tempbanned-kick-message", "\n",
                "reason", reason,
                "sender", bannedBy,
                "remaining", formatDuration(duration),
                "date", date);
        player.kick(ColorUtils.toComponent(kickMsg));
    }

    private long parseDuration(String input) {
        try {
            String num = input.replaceAll("[^0-9]", "");
            String unit = input.replaceAll("[0-9]", "").toLowerCase(Locale.ROOT);
            long amount = Long.parseLong(num);
            return switch (unit) {
                case "s" -> amount * 1000;
                case "m" -> amount * 60000;
                case "h" -> amount * 3600000;
                case "d" -> amount * 86400000;
                case "w" -> amount * 604800000;
                default -> 0;
            };
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String formatDuration(long millis) {
        long days = millis / 86400000;
        long hours = (millis % 86400000) / 3600000;
        long minutes = (millis % 3600000) / 60000;
        long seconds = (millis % 60000) / 1000;
        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");
        if (seconds > 0) sb.append(seconds).append("s");
        return sb.toString().trim();
    }
}

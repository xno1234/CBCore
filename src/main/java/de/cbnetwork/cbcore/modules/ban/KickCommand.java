package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class KickCommand implements CommandExecutor {

    private static final String PERM_KICK = "cbcore.kick";

    private final CBCore plugin;
    private final BanMessages messages;
    private final PunishmentHistory history;

    public KickCommand(CBCore plugin, BanMessages messages, PunishmentHistory history) {
        this.plugin = plugin;
        this.messages = messages;
        this.history = history;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_KICK)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 2) {
            messages.send(sender, "usage-kick");
            return true;
        }

        String targetName = args[0];
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            messages.send(sender, "player-not-found", "player", targetName);
            return true;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < args.length; i++) {
            if (i > 1) sb.append(" ");
            sb.append(args[i]);
        }
        String reason = sb.toString();

        String senderName = sender instanceof Player player ? player.getName() : "Console";

        String kickMsg = messages.getJoined("kicked-message", "\n",
                "reason", reason,
                "sender", senderName);
        target.kick(ColorUtils.toComponent(kickMsg));

        Bukkit.broadcast(ColorUtils.toComponent(
                messages.get("kicked-broadcast",
                        "player", targetName,
                        "sender", senderName,
                        "reason", reason)));

        history.addEntry(target.getUniqueId(), "Kick", reason, senderName);

        plugin.getSLF4JLogger().info("{} kicked {} | Reason: {}", senderName, targetName, reason);
        return true;
    }
}

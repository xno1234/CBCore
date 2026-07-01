package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class MuteCommand implements CommandExecutor {

    private static final String PERM_MUTE = "cbcore.mute";

    private final CBCore plugin;
    private final BanMessages messages;
    private final MuteManager muteManager;
    private final PunishmentHistory history;

    public MuteCommand(CBCore plugin, BanMessages messages, MuteManager muteManager, PunishmentHistory history) {
        this.plugin = plugin;
        this.messages = messages;
        this.muteManager = muteManager;
        this.history = history;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_MUTE)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 2) {
            messages.send(sender, "usage-mute");
            return true;
        }

        String targetName = args[0];
        UUID targetUuid = resolveUuid(targetName);
        if (targetUuid == null) {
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

        muteManager.mute(targetUuid, targetName, reason, senderName);

        if (sender instanceof Player) {
            messages.send(sender, "muted-message", "reason", reason);
        }

        Bukkit.broadcast(ColorUtils.toComponent(
                messages.get("muted-broadcast",
                        "player", targetName,
                        "sender", senderName,
                        "reason", reason)));

        history.addEntry(targetUuid, "Mute", reason, senderName);

        plugin.getSLF4JLogger().info("{} muted {} | Reason: {}", senderName, targetName, reason);
        return true;
    }

    private UUID resolveUuid(String name) {
        Player player = Bukkit.getPlayerExact(name);
        if (player != null) return player.getUniqueId();
        return null;
    }
}

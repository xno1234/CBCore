package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.UUID;

public class CheckCommand implements CommandExecutor {

    private static final String PERM_CHECK = "cbcore.check";

    private final CBCore plugin;
    private final BanMessages messages;
    private final BanManager banManager;
    private final MuteManager muteManager;

    public CheckCommand(CBCore plugin, BanMessages messages, BanManager banManager, MuteManager muteManager) {
        this.plugin = plugin;
        this.messages = messages;
        this.banManager = banManager;
        this.muteManager = muteManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_CHECK)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(sender, "usage-check");
            return true;
        }

        String targetName = args[0];
        OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(targetName);
        if (target == null) {
            messages.send(sender, "player-not-found", "player", targetName);
            return true;
        }

        UUID uuid = target.getUniqueId();

        String banInfo;
        BanManager.BanEntry ban = banManager.getBan(uuid);
        if (ban != null) {
            if (ban.isPermanent()) {
                banInfo = messages.get("check-banned-permanent",
                        "sender", ban.bannedBy(),
                        "reason", ban.reason());
            } else {
                banInfo = messages.get("check-banned-temp",
                        "sender", ban.bannedBy(),
                        "reason", ban.reason(),
                        "remaining", ban.formattedExpires());
            }
        } else {
            banInfo = messages.getRaw("check-not-banned");
        }

        String muteInfo;
        MuteManager.MuteEntry mute = muteManager.getMute(uuid);
        if (mute != null) {
            muteInfo = messages.get("check-muted",
                    "sender", mute.mutedBy(),
                    "reason", mute.reason());
        } else {
            muteInfo = messages.getRaw("check-not-muted");
        }

        messages.sendList(sender, "check-result",
                "player", targetName,
                "baninfo", banInfo,
                "muteinfo", muteInfo);
        return true;
    }
}

package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class UnmuteCommand implements CommandExecutor {

    private static final String PERM_UNMUTE = "cbcore.unmute";

    private final CBCore plugin;
    private final MuteManager muteManager;
    private final BanMessages messages;
    private final PunishmentHistory history;

    public UnmuteCommand(CBCore plugin, MuteManager muteManager, BanMessages messages, PunishmentHistory history) {
        this.plugin = plugin;
        this.muteManager = muteManager;
        this.messages = messages;
        this.history = history;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_UNMUTE)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(sender, "usage-unmute");
            return true;
        }

        String targetName = args[0];
        OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(targetName);

        if (target == null || !target.hasPlayedBefore()) {
            messages.send(sender, "player-not-found", "player", targetName);
            return true;
        }

        if (!muteManager.isMuted(target.getUniqueId())) {
            messages.send(sender, "not-muted", "player", targetName);
            return true;
        }

        muteManager.unmute(target.getUniqueId());
        messages.send(sender, "unmute-success", "player", targetName);

        history.addEntry(target.getUniqueId(), "Unmute", "Entmutet", sender.getName());

        plugin.getSLF4JLogger().info("{} unmuted by {}", targetName, sender.getName());
        return true;
    }
}

package de.cbnetwork.cbcore.modules.stream;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public class StreamAdminCommand implements CommandExecutor {

    private static final String PERM_ADMIN = "cbcore.stream.admin";

    private final StreamModule module;
    private final StreamMessages messages;

    public StreamAdminCommand(StreamModule module, StreamMessages messages) {
        this.module = module;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(sender, "usage-streamadmin");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "add" -> {
                if (args.length < 2) {
                    messages.send(sender, "usage-streamadmin");
                    return true;
                }
                String target = args[1];
                OfflinePlayer player = Bukkit.getOfflinePlayerIfCached(target);
                if (player == null || !player.hasPlayedBefore()) {
                    messages.send(sender, "player-not-found", "player", target);
                    return true;
                }
                if (module.isStreamer(target)) {
                    messages.send(sender, "already-streamer", "player", target);
                    return true;
                }
                module.addStreamer(target);
                messages.send(sender, "streamer-added", "player", target);
            }
            case "remove" -> {
                if (args.length < 2) {
                    messages.send(sender, "usage-streamadmin");
                    return true;
                }
                String target = args[1];
                if (!module.isStreamer(target)) {
                    messages.send(sender, "not-a-streamer", "player", target);
                    return true;
                }
                module.removeStreamer(target);

                Player online = Bukkit.getPlayerExact(target);
                if (online != null) {
                    module.getPlugin().getCommand("setlive").execute(online, "setlive", new String[0]);
                }

                messages.send(sender, "streamer-removed", "player", target);
            }
            case "list" -> {
                var streamers = module.getStreamers();
                if (streamers.isEmpty()) {
                    messages.send(sender, "no-streamers");
                    return true;
                }
                messages.sendList(sender, "streamer-list-header");
                for (String name : streamers) {
                    String status = module.isLive(Bukkit.getOfflinePlayer(name).getUniqueId())
                            ? messages.getRaw("status-live")
                            : messages.getRaw("status-offline");
                    messages.send(sender, "streamer-list-entry", "player", name, "status", status);
                }
            }
            default -> messages.send(sender, "usage-streamadmin");
        }

        return true;
    }
}

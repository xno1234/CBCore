package de.cbnetwork.cbcore.modules.stream;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.Map;
import java.util.UUID;

public class StreamsCommand implements CommandExecutor {

    private final StreamModule module;
    private final StreamMessages messages;

    public StreamsCommand(StreamModule module, StreamMessages messages) {
        this.module = module;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Map<UUID, String> live = module.getLivePlayers();

        if (live.isEmpty()) {
            messages.send(sender, "no-live");
            return true;
        }

        messages.sendList(sender, "live-header");
        for (var entry : live.entrySet()) {
            String name = Bukkit.getOfflinePlayer(entry.getKey()).getName();
            String platformDisplay = messages.getRaw("platforms." + entry.getValue() + ".display");
            if (name != null) {
                messages.send(sender, "live-entry", "player", name, "platform", platformDisplay);
            }
        }
        return true;
    }
}

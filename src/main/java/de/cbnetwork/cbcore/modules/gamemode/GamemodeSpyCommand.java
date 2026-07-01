package de.cbnetwork.cbcore.modules.gamemode;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;

public class GamemodeSpyCommand implements CommandExecutor {

    private final CBCore plugin;
    private final GamemodeMessages messages;
    private final Set<UUID> spyPlayers;

    public GamemodeSpyCommand(CBCore plugin, GamemodeMessages messages, Set<UUID> spyPlayers) {
        this.plugin = plugin;
        this.messages = messages;
        this.spyPlayers = spyPlayers;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "spy-console");
            return true;
        }

        if (!player.hasPermission("cbcore.gamemode.spy")) {
            messages.send(player, "no-permission");
            return true;
        }

        if (spyPlayers.contains(player.getUniqueId())) {
            spyPlayers.remove(player.getUniqueId());
            messages.send(player, "spy-disable");
        } else {
            spyPlayers.add(player.getUniqueId());
            messages.send(player, "spy-enable");
        }

        return true;
    }
}

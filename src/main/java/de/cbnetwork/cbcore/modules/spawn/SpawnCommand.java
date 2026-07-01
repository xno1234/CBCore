package de.cbnetwork.cbcore.modules.spawn;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SpawnCommand implements CommandExecutor {

    private static final String PERM_SPAWN = "cbcore.spawn";

    private final CBCore plugin;
    private final SpawnMessages messages;
    private final SpawnModule spawnModule;

    public SpawnCommand(CBCore plugin, SpawnMessages messages, SpawnModule spawnModule) {
        this.plugin = plugin;
        this.messages = messages;
        this.spawnModule = spawnModule;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission(PERM_SPAWN)) {
            messages.send(sender, "no-permission");
            return true;
        }

        Location spawn = spawnModule.getSpawnLocation();
        if (spawn == null) {
            messages.send(sender, "no-spawn");
            return true;
        }

        player.teleport(spawn);
        messages.send(player, "teleported");
        return true;
    }
}

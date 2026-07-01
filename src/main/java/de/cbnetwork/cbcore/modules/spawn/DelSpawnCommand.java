package de.cbnetwork.cbcore.modules.spawn;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class DelSpawnCommand implements CommandExecutor {

    private static final String PERM_DELSPAWN = "cbcore.delspawn";

    private final CBCore plugin;
    private final SpawnMessages messages;
    private final SpawnModule spawnModule;

    public DelSpawnCommand(CBCore plugin, SpawnMessages messages, SpawnModule spawnModule) {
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

        if (!player.hasPermission(PERM_DELSPAWN)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (spawnModule.getSpawnLocation() == null) {
            messages.send(sender, "no-spawn");
            return true;
        }

        spawnModule.removeSpawnLocation();
        messages.send(player, "deleted");
        return true;
    }
}

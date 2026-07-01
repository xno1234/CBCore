package de.cbnetwork.cbcore.modules.spawn;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SetSpawnCommand implements CommandExecutor {

    private static final String PERM_SETSPAWN = "cbcore.setspawn";

    private final CBCore plugin;
    private final SpawnMessages messages;
    private final SpawnModule spawnModule;

    public SetSpawnCommand(CBCore plugin, SpawnMessages messages, SpawnModule spawnModule) {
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

        if (!player.hasPermission(PERM_SETSPAWN)) {
            messages.send(sender, "no-permission");
            return true;
        }

        spawnModule.setSpawnLocation(player.getLocation());
        messages.send(player, "set");
        return true;
    }
}

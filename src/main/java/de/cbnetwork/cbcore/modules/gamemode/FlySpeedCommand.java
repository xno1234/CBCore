package de.cbnetwork.cbcore.modules.gamemode;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class FlySpeedCommand implements CommandExecutor {

    private final CBCore plugin;
    private final FlyMessages messages;
    private final FlyManager flyManager;

    public FlySpeedCommand(CBCore plugin, FlyMessages messages, FlyManager flyManager) {
        this.plugin = plugin;
        this.messages = messages;
        this.flyManager = flyManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "flyspeed-console");
            return true;
        }

        if (!player.hasPermission("cbcore.flyspeed")) {
            messages.send(player, "no-permission");
            return true;
        }

        int speed;
        if (args.length == 0) {
            messages.send(player, "flyspeed-current", "speed", String.valueOf(flyManager.getSpeed(player)));
            return true;
        }

        try {
            speed = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            messages.send(player, "flyspeed-usage");
            return true;
        }

        if (speed < 1 || speed > 10) {
            messages.send(player, "flyspeed-usage");
            return true;
        }

        flyManager.setSpeed(player, speed);
        messages.send(player, "flyspeed-set", "speed", String.valueOf(speed));
        return true;
    }
}

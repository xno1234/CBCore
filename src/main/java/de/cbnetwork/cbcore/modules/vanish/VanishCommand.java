package de.cbnetwork.cbcore.modules.vanish;

import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class VanishCommand implements CommandExecutor {

    private final VanishMessages messages;
    private final VanishModule vanishModule;

    public VanishCommand(VanishMessages messages, VanishModule vanishModule) {
        this.messages = messages;
        this.vanishModule = vanishModule;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission("cbcore.vanish")) {
            messages.send(sender, "no-permission");
            return true;
        }

        boolean nowVanished = vanishModule.toggleVanish(player);
        messages.send(player, nowVanished ? "vanished" : "unvanished");
        return true;
    }
}

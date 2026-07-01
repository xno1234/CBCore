package de.cbnetwork.cbcore.modules.inventory;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class EnderChestCommand implements CommandExecutor {

    private final InventoryMessages messages;

    public EnderChestCommand(InventoryMessages messages) {
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission("cbcore.enderchest")) {
            messages.send(sender, "no-permission");
            return true;
        }

        player.openInventory(player.getEnderChest());
        return true;
    }
}

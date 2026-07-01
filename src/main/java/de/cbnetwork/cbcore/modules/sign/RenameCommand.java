package de.cbnetwork.cbcore.modules.sign;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class RenameCommand implements CommandExecutor {

    private final CBCore plugin;
    private final SignMessages messages;
    private final SignModule module;

    public RenameCommand(CBCore plugin, SignMessages messages, SignModule module) {
        this.plugin = plugin;
        this.messages = messages;
        this.module = module;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission("cbcore.rename")) {
            messages.send(player, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(player, "usage-rename");
            return true;
        }

        if (module.isOnCooldown(player.getUniqueId())) {
            long remaining = module.getCooldownRemaining(player.getUniqueId());
            messages.send(player, "cooldown", "time", String.valueOf(remaining));
            return true;
        }

        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.isEmpty() || item.getType() == Material.AIR) {
            messages.send(player, "no-item");
            return true;
        }

        String name = String.join(" ", args);

        ItemMeta meta = item.getItemMeta();
        meta.displayName(ColorUtils.toComponent("&r" + name).decoration(TextDecoration.ITALIC, false));
        item.setItemMeta(meta);

        module.setCooldown(player.getUniqueId());
        messages.send(player, "item-renamed");
        return true;
    }
}

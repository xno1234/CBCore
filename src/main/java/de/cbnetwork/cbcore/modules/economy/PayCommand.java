package de.cbnetwork.cbcore.modules.economy;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PayCommand implements CommandExecutor {

    private final CBCore plugin;
    private final EconomyMessages messages;
    private final EconomyManager manager;

    public PayCommand(CBCore plugin, EconomyMessages messages, EconomyManager manager) {
        this.plugin = plugin;
        this.messages = messages;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "console-usage", "label", label);
            return true;
        }

        if (!player.hasPermission("cbcore.pay")) {
            messages.send(player, "no-permission");
            return true;
        }

        if (args.length < 2) {
            messages.send(player, "pay-usage");
            return true;
        }

        Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null) {
            messages.send(player, "player-not-found", "player", args[0]);
            return true;
        }

        if (target.equals(player)) {
            messages.send(player, "pay-self");
            return true;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[1]);
            if (amount <= 0) {
                messages.send(player, "pay-invalid-amount");
                return true;
            }
        } catch (NumberFormatException e) {
            messages.send(player, "pay-invalid-amount");
            return true;
        }

        if (!manager.hasEnough(player.getUniqueId(), amount)) {
            messages.send(player, "pay-insufficient");
            return true;
        }

        manager.transfer(player.getUniqueId(), target.getUniqueId(), amount);
        manager.save();

        messages.send(player, "pay-sent", "amount", formatAmount(amount), "player", target.getName());
        messages.send(target, "pay-received", "amount", formatAmount(amount), "player", player.getName());
        return true;
    }

    private String formatAmount(double amount) {
        return String.format("%,.0f", amount);
    }
}

package de.cbnetwork.cbcore.modules.economy;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public class EcoCommand implements CommandExecutor, TabCompleter {

    private static final List<String> ACTIONS = List.of("give", "take", "set");

    private final CBCore plugin;
    private final EconomyMessages messages;
    private final EconomyManager manager;

    public EcoCommand(CBCore plugin, EconomyMessages messages, EconomyManager manager) {
        this.plugin = plugin;
        this.messages = messages;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("cbcore.eco")) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 3) {
            messages.send(sender, "eco-usage");
            return true;
        }

        String action = args[0].toLowerCase(Locale.ROOT);

        Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            messages.send(sender, "player-not-found", "player", args[1]);
            return true;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[2]);
            if (amount < 0) {
                messages.send(sender, "eco-invalid-amount");
                return true;
            }
        } catch (NumberFormatException e) {
            messages.send(sender, "eco-invalid-amount");
            return true;
        }

        switch (action) {
            case "give" -> {
                manager.deposit(target.getUniqueId(), amount);
                messages.send(sender, "eco-give", "player", target.getName(), "amount", formatAmount(amount));
                messages.send(target, "eco-received", "amount", formatAmount(amount), "sender", sender.getName());
                manager.save();
            }
            case "take" -> {
                if (manager.withdraw(target.getUniqueId(), amount)) {
                    messages.send(sender, "eco-take", "player", target.getName(), "amount", formatAmount(amount));
                    messages.send(target, "eco-taken", "amount", formatAmount(amount), "sender", sender.getName());
                    manager.save();
                } else {
                    messages.send(sender, "eco-insufficient", "player", target.getName());
                }
            }
            case "set" -> {
                manager.setBalance(target.getUniqueId(), amount);
                messages.send(sender, "eco-set", "player", target.getName(), "amount", formatAmount(amount));
                messages.send(target, "eco-set-target", "amount", formatAmount(amount), "sender", sender.getName());
                manager.save();
            }
            default -> messages.send(sender, "eco-usage");
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String input = args[0].toLowerCase(Locale.ROOT);
            return ACTIONS.stream()
                    .filter(a -> a.startsWith(input))
                    .toList();
        }
        if (args.length == 2) {
            String input = args[1].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(input))
                    .toList();
        }
        return List.of();
    }

    private String formatAmount(double amount) {
        return String.format("%,.0f", amount);
    }
}

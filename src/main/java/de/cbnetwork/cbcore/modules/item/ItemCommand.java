package de.cbnetwork.cbcore.modules.item;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class ItemCommand implements CommandExecutor, TabCompleter {

    private static final List<String> ITEM_NAMES = List.copyOf(
            java.util.Arrays.stream(Material.values())
                    .filter(Material::isItem)
                    .map(m -> m.getKey().getKey())
                    .sorted()
                    .toList()
    );

    private final CBCore plugin;
    private final ItemMessages messages;

    public ItemCommand(CBCore plugin, ItemMessages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("cbcore.item")) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 1) {
            messages.send(sender, "usage");
            return true;
        }

        if (args.length == 1) {
            if (!(sender instanceof Player player)) {
                messages.send(sender, "no-console");
                return true;
            }
            return giveItem(player, player, args[0], 1);
        }

        if (args.length == 2) {
            Player target = plugin.getServer().getPlayer(args[0]);
            if (target != null && sender.hasPermission("cbcore.item.others")) {
                return giveItem(sender, target, args[1], 1);
            }
            int amount = parseAmount(args[1]);
            if (amount < 0) {
                messages.send(sender, "invalid-number");
                return true;
            }
            if (!(sender instanceof Player player)) {
                messages.send(sender, "no-console");
                return true;
            }
            return giveItem(player, player, args[0], amount);
        }

        if (args.length >= 3) {
            Player target = plugin.getServer().getPlayer(args[0]);
            if (target == null || !sender.hasPermission("cbcore.item.others")) {
                messages.send(sender, "usage-other");
                return true;
            }
            int amount = 1;
            if (args.length >= 3) {
                amount = parseAmount(args[2]);
                if (amount < 0) {
                    messages.send(sender, "invalid-number");
                    return true;
                }
            }
            return giveItem(sender, target, args[1], amount);
        }

        return true;
    }

    private boolean giveItem(CommandSender sender, Player target, String itemName, int amount) {
        Material material = Material.matchMaterial(itemName);
        if (material == null || !material.isItem()) {
            messages.send(sender, "no-item", "item", itemName);
            return true;
        }

        ItemStack item = new ItemStack(material, Math.min(amount, material.getMaxStackSize()));

        target.getInventory().addItem(item).forEach((remaining, leftover) ->
                target.getWorld().dropItemNaturally(target.getLocation(), leftover));

        if (sender == target) {
            messages.send(sender, "given", "item", formatName(material));
        } else {
            messages.send(sender, "given-other", "player", target.getName(), "item", formatName(material));
            messages.send(target, "received", "item", formatName(material));
        }

        return true;
    }

    private int parseAmount(String input) {
        try {
            int amount = Integer.parseInt(input);
            return amount > 0 ? amount : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private String formatName(Material material) {
        String key = material.getKey().getKey();
        String[] parts = key.split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.length() > 0) {
                sb.append(Character.toUpperCase(part.charAt(0)));
                if (part.length() > 1) {
                    sb.append(part.substring(1));
                }
            }
            if (i < parts.length - 1) {
                sb.append(' ');
            }
        }
        return sb.toString();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("cbcore.item")) {
            return List.of();
        }

        if (args.length == 1) {
            String input = args[0].toLowerCase();
            return ITEM_NAMES.stream()
                    .filter(name -> name.startsWith(input))
                    .toList();
        }

        if (args.length == 2) {
            if (plugin.getServer().getPlayer(args[0]) != null && sender.hasPermission("cbcore.item.others")) {
                String input = args[1].toLowerCase();
                return ITEM_NAMES.stream()
                        .filter(name -> name.startsWith(input))
                        .toList();
            }
            return List.of();
        }

        return List.of();
    }
}

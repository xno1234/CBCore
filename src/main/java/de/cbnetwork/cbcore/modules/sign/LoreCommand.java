package de.cbnetwork.cbcore.modules.sign;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public class LoreCommand implements CommandExecutor, TabCompleter {

    private final CBCore plugin;
    private final SignMessages messages;

    public LoreCommand(CBCore plugin, SignMessages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission("cbcore.lore")) {
            messages.send(player, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(player, "usage-lore");
            return true;
        }

        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.isEmpty() || item.getType() == Material.AIR) {
            messages.send(player, "no-item");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "add" -> {
                if (args.length < 2) {
                    messages.send(player, "usage-lore-add");
                    return true;
                }
                String text = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                return handleAdd(player, item, text);
            }
            case "remove" -> {
                if (args.length < 2) {
                    messages.send(player, "usage-lore-remove");
                    return true;
                }
                try {
                    int line = Integer.parseInt(args[1]);
                    return handleRemove(player, item, line);
                } catch (NumberFormatException e) {
                    messages.send(player, "usage-lore-remove");
                    return true;
                }
            }
            case "clear" -> {
                return handleClear(player, item);
            }
            default -> {
                messages.send(player, "usage-lore");
                return true;
            }
        }
    }

    private boolean handleAdd(Player player, ItemStack item, String text) {
        ItemMeta meta = item.getItemMeta();
        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        lore.add(ColorUtils.toComponent("&r&7" + text).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        messages.send(player, "lore-added");
        return true;
    }

    private boolean handleRemove(Player player, ItemStack item, int line) {
        ItemMeta meta = item.getItemMeta();
        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();

        if (line < 1 || line > lore.size()) {
            messages.send(player, "lore-invalid-line", "max", String.valueOf(lore.size()));
            return true;
        }

        lore.remove(line - 1);
        meta.lore(lore.isEmpty() ? null : lore);
        item.setItemMeta(meta);
        messages.send(player, "lore-removed", "line", String.valueOf(line));
        return true;
    }

    private boolean handleClear(Player player, ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        meta.lore(null);
        item.setItemMeta(meta);
        messages.send(player, "lore-cleared");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player)) {
            return List.of();
        }

        if (args.length == 1) {
            return List.of("add", "remove", "clear");
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("remove")) {
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item.hasItemMeta() && item.getItemMeta().hasLore()) {
                int loreSize = item.getItemMeta().lore().size();
                return IntStream.rangeClosed(1, loreSize)
                        .mapToObj(String::valueOf)
                        .toList();
            }
        }

        return List.of();
    }
}

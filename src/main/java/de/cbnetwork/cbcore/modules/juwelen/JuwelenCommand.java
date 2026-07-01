package de.cbnetwork.cbcore.modules.juwelen;

import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;

public class JuwelenCommand implements CommandExecutor {

    private final JuwelenMessages messages;
    private final JuwelenManager manager;
    private final JuwelenShopGUI shopGUI;
    private final JuwelenShopManager shopManager;

    public JuwelenCommand(JuwelenMessages messages, JuwelenManager manager,
                          JuwelenShopGUI shopGUI, JuwelenShopManager shopManager) {
        this.messages = messages;
        this.manager = manager;
        this.shopGUI = shopGUI;
        this.shopManager = shopManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "player-only");
            return true;
        }

        if (args.length == 0) {
            double balance = manager.getBalance(player.getUniqueId());
            messages.send(sender, "balance", "amount", String.format("%,.0f", balance));
            return true;
        }

        // Admin subcommands
        if (!sender.hasPermission("cbcore.juwelen.admin")) {
            messages.send(sender, "no-permission");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "kategorie" -> handleCategory(player, args);
            case "item" -> handleItem(player, args);
            default -> messages.send(sender, "balance", "amount",
                    String.format("%,.0f", manager.getBalance(player.getUniqueId())));
        }

        return true;
    }

    private void handleCategory(Player player, String[] args) {
        if (args.length < 3 || !args[1].equalsIgnoreCase("create")) {
            player.sendMessage(ColorUtils.legacy("&7Nutze: &6/juwelen kategorie create <name> <prefix>"));
            return;
        }

        String name = args[2];
        String prefix = args.length > 3 ? args[3] : "&f";
        shopGUI.openSlotSelection(player, new JuwelenShopGUI.PendingCreation(name, prefix));
    }

    private void handleItem(Player player, String[] args) {
        if (args.length < 4 || !args[1].equalsIgnoreCase("create")) {
            player.sendMessage(ColorUtils.legacy("&7Nutze: &6/juwelen item create <name> <prefix> <preis>"));
            return;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand == null || hand.getType() == Material.AIR) {
            player.sendMessage(ColorUtils.legacy("&cDu musst ein Item in der Hand halten!"));
            return;
        }

        String name = args[2];
        String prefix = args[3];
        double price;
        try {
            price = Double.parseDouble(args[4]);
            if (price < 0) {
                player.sendMessage(ColorUtils.legacy("&cDer Preis muss eine positive Zahl sein!"));
                return;
            }
        } catch (NumberFormatException e) {
            player.sendMessage(ColorUtils.legacy("&cUngültiger Preis! Bitte gib eine Zahl ein."));
            return;
        }

        if (shopManager.getCategories().isEmpty()) {
            player.sendMessage(ColorUtils.legacy("&cEs gibt noch keine Kategorien! Erstelle zuerst eine mit &6/juwelen kategorie create"));
            return;
        }

        shopGUI.openCategorySelection(player, new JuwelenShopGUI.PendingCreation(name, prefix, price, hand));
    }
}

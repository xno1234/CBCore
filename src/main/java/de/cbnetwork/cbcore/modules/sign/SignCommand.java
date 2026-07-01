package de.cbnetwork.cbcore.modules.sign;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class SignCommand implements CommandExecutor, TabCompleter {

    private final CBCore plugin;
    private final SignMessages messages;
    private final SignModule module;

    public SignCommand(CBCore plugin, SignMessages messages, SignModule module) {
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

        if (!player.hasPermission("cbcore.sign")) {
            messages.send(player, "no-permission");
            return true;
        }

        if (args.length == 0) {
            messages.send(player, "usage-sign");
            return true;
        }

        if (args[0].equalsIgnoreCase("remove")) {
            return handleRemove(player);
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

        String text = String.join(" ", args);

        ItemMeta meta = item.getItemMeta();
        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();

        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
        String loreLine2 = messages.get("lore.line2", "text", text);
        String loreLine3 = messages.get("lore.line3", "player", player.getName(), "date", date);

        lore.add(ColorUtils.toComponent(loreLine2));
        lore.add(ColorUtils.toComponent(loreLine3));
        meta.lore(lore);

        meta.getPersistentDataContainer().set(module.getSignatureKey(), PersistentDataType.BOOLEAN, true);
        item.setItemMeta(meta);

        module.setCooldown(player.getUniqueId());
        messages.send(player, "item-signed");
        return true;
    }

    private boolean handleRemove(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.isEmpty() || item.getType() == Material.AIR) {
            messages.send(player, "no-item");
            return true;
        }

        ItemMeta meta = item.getItemMeta();
        if (!meta.getPersistentDataContainer().has(module.getSignatureKey())) {
            messages.send(player, "no-sign");
            return true;
        }

        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        if (lore.size() >= 2) {
            lore.remove(lore.size() - 1);
            lore.remove(lore.size() - 1);
        }
        meta.lore(lore.isEmpty() ? null : lore);

        meta.getPersistentDataContainer().remove(module.getSignatureKey());
        item.setItemMeta(meta);

        messages.send(player, "sign-removed");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("remove");
        }
        return List.of();
    }
}

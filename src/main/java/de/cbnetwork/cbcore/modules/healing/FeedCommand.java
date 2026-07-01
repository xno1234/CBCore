package de.cbnetwork.cbcore.modules.healing;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class FeedCommand implements CommandExecutor {

    private final CBCore plugin;
    private final HealingMessages messages;

    public FeedCommand(CBCore plugin, HealingMessages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0) {
            if (!sender.hasPermission("cbcore.feed.others")) {
                messages.send(sender, "no-permission");
                return true;
            }
            Player target = plugin.getServer().getPlayer(args[0]);
            if (target == null) {
                messages.send(sender, "player-not-found", "player", args[0]);
                return true;
            }
            feed(target, "feed-target", "sender", sender.getName());
            messages.send(sender, "feed-other", "player", target.getName());
            return true;
        }

        if (!(sender instanceof Player player)) {
            messages.send(sender, "console-usage", "label", label);
            return true;
        }

        if (!player.hasPermission("cbcore.feed")) {
            messages.send(player, "no-permission");
            return true;
        }

        feed(player, "feed-self");
        return true;
    }

    private void feed(Player player, String actionBarKey, String... placeholders) {
        player.setFoodLevel(20);
        player.setSaturation(10.0f);
        player.sendActionBar(ColorUtils.toComponent(messages.get(actionBarKey, placeholders)));
    }
}

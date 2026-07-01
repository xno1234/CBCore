package de.cbnetwork.cbcore.modules.healing;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.Arrays;
import java.util.Locale;

public class HealListener implements Listener {

    private static final double MAX_HEALTH = 20.0;

    private final CBCore plugin;
    private final HealingMessages messages;

    public HealListener(CBCore plugin, HealingMessages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String cmd = event.getMessage().toLowerCase(Locale.ROOT);
        if (!cmd.startsWith("/heal")) {
            return;
        }

        event.setCancelled(true);
        Player sender = event.getPlayer();
        String[] args = cmd.substring(5).trim().split("\\s+");
        args = args.length == 1 && args[0].isEmpty() ? new String[0] : args;

        if (args.length > 0) {
            if (!sender.hasPermission("cbcore.heal.others")) {
                messages.send(sender, "no-permission");
                return;
            }
            Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                messages.send(sender, "player-not-found", "player", args[0]);
                return;
            }
            heal(target);
            messages.send(sender, "heal-other", "player", target.getName());
            return;
        }

        if (!sender.hasPermission("cbcore.heal")) {
            messages.send(sender, "no-permission");
            return;
        }

        heal(sender);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onConsoleCommand(ServerCommandEvent event) {
        String cmd = event.getCommand().toLowerCase(Locale.ROOT);
        if (!cmd.startsWith("heal")) {
            return;
        }

        String[] parts = cmd.split("\\s+");
        if (parts.length < 2) {
            messages.send(event.getSender(), "console-usage", "label", "heal");
            return;
        }

        Player target = Bukkit.getPlayer(parts[1]);
        if (target == null) {
            messages.send(event.getSender(), "player-not-found", "player", parts[1]);
            return;
        }

        heal(target);
        messages.send(event.getSender(), "heal-other", "player", target.getName());
    }

    private void heal(Player player) {
        player.setHealth(MAX_HEALTH);
        player.setFoodLevel(20);
        player.setSaturation(10.0f);
        player.getActivePotionEffects().forEach(effect ->
                player.removePotionEffect(effect.getType()));
        player.setFireTicks(0);
        player.sendActionBar(ColorUtils.toComponent(messages.get("heal-self")));
    }
}

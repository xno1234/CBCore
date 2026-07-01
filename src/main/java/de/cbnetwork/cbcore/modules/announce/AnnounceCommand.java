package de.cbnetwork.cbcore.modules.announce;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

import java.time.Duration;

public class AnnounceCommand implements CommandExecutor {

    private static final String PERM_ANNOUNCE = "cbcore.announce";

    private final CBCore plugin;
    private final AnnounceMessages messages;
    private final FileConfiguration config;

    public AnnounceCommand(CBCore plugin, AnnounceMessages messages, FileConfiguration config) {
        this.plugin = plugin;
        this.messages = messages;
        this.config = config;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERM_ANNOUNCE)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 1) {
            messages.send(sender, "usage");
            return true;
        }

        String message = String.join(" ", args);

        Component title = ColorUtils.toComponent(config.getString("title", "&#36B577ZeroxMC Network"));
        Component subtitle = ColorUtils.toComponent(config.getString("subtitle", "&7{message}").replace("{message}", message));

        int fadeIn = config.getInt("fade-in", 10);
        int stay = config.getInt("stay", 60);
        int fadeOut = config.getInt("fade-out", 10);

        Title.Times times = Title.Times.times(
                Duration.ofMillis(fadeIn * 50L),
                Duration.ofMillis(stay * 50L),
                Duration.ofMillis(fadeOut * 50L)
        );

        Title t = Title.title(title, subtitle, times);

        Bukkit.getOnlinePlayers().forEach(player -> player.showTitle(t));

        messages.send(sender, "broadcasted");
        return true;
    }
}

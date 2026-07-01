package de.cbnetwork.cbcore.modules.stream;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class StreamCommand implements CommandExecutor {

    private static final String PERM_STREAM = "cbcore.stream";

    private final CBCore plugin;
    private final StreamModule module;
    private final StreamMessages messages;

    public StreamCommand(CBCore plugin, StreamModule module, StreamMessages messages) {
        this.plugin = plugin;
        this.module = module;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "console-usage");
            return true;
        }

        if (!sender.hasPermission(PERM_STREAM)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (!module.isStreamer(player.getName())) {
            messages.send(sender, "not-a-streamer");
            return true;
        }

        UUID uuid = player.getUniqueId();

        if (module.isLive(uuid)) {
            module.toggleLive(uuid, null);
            messages.send(sender, "live-disabled");
            return true;
        }

        String link = module.getLink(player.getName());
        if (link == null) {
            messages.send(sender, "no-link");
            return true;
        }

        String platform = module.detectPlatform(link);
        if (platform == null) {
            messages.send(sender, "no-link");
            return true;
        }

        module.toggleLive(uuid, platform);

        String name = player.getName();
        String platformDisplay = messages.getRaw("platforms." + platform + ".display");
        String prefix = messages.getRaw("prefix");

        Component prefixComponent = ColorUtils.toComponentMiniMessage(prefix);

        Component broadcast = prefixComponent;
        List<String> lines = messages.getList("stream-message");
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i)
                    .replace("%player%", name)
                    .replace("%platform%", platformDisplay)
                    .replace("%link%", link);
            broadcast = broadcast.append(Component.newline()).append(ColorUtils.toComponentMiniMessage(line));
        }

        final Component finalBroadcast = broadcast;
        Bukkit.getOnlinePlayers().forEach(p ->
                p.sendMessage(finalBroadcast));

        messages.send(sender, "live-enabled", "platform", platformDisplay);
        plugin.getSLF4JLogger().info("{} is now live on {}! Link: {}", name, platform, link);
        return true;
    }
}

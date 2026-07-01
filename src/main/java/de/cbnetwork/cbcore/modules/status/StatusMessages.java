package de.cbnetwork.cbcore.modules.status;

import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;

public class StatusMessages {

    private static final DecimalFormat TPS_FORMAT = new DecimalFormat("#.##");

    private final FileConfiguration config;
    private final String prefix;

    public StatusMessages(FileConfiguration config) {
        this.config = config;
        this.prefix = config.getString("prefix", "");
    }

    public String get(String key, String... placeholders) {
        String msg = config.getString(key, "<missing: " + key + ">");
        for (int i = 0; i < placeholders.length; i += 2) {
            msg = msg.replace("{" + placeholders[i] + "}", placeholders[i + 1]);
        }
        return msg;
    }

    public void send(CommandSender sender, String key, String... placeholders) {
        sender.sendMessage(ColorUtils.legacy(prefix + get(key, placeholders)));
    }

    public void sendStatus(Player player, int onlinePlayers, int maxPlayers, String version, String bukkitVersion, String motd, double[] tps, long uptimeMillis) {
        String statusLine = config.getString("status-line", "<gray>Server: <#36B577>● Online");
        String playersLine = config.getString("players-line", "<gray>Spieler: <#36B577>{online}</#36B577><gray>/<#36B577>{max}");
        String versionLine = config.getString("version-line", "<gray>Version: <white>{version}");
        String tpsLine = config.getString("tps-line", "<gray>TPS: <#36B577>{tps_1m}");
        String uptimeLine = config.getString("uptime-line", "<gray>Uptime: <white>{uptime}");

        String statusColor = "#36B577";
        String tpsColor;
        double tps1m = tps[0];
        if (tps1m >= 18.0) {
            tpsColor = "#36B577";
        } else if (tps1m >= 15.0) {
            tpsColor = "#e5c07b";
        } else {
            tpsColor = "#e06c75";
        }

        String uptime = formatUptime(uptimeMillis);

        playersLine = playersLine
                .replace("{online}", String.valueOf(onlinePlayers))
                .replace("{max}", String.valueOf(maxPlayers));
        versionLine = versionLine.replace("{version}", bukkitVersion);
        tpsLine = tpsLine
                .replace("{tps_1m}", "<" + tpsColor + ">" + TPS_FORMAT.format(tps[0]))
                .replace("{tps_5m}", "<" + tpsColor + ">" + TPS_FORMAT.format(tps[1]))
                .replace("{tps_15m}", "<" + tpsColor + ">" + TPS_FORMAT.format(tps[2]));
        uptimeLine = uptimeLine.replace("{uptime}", uptime);

        player.sendMessage(ColorUtils.toComponentMiniMessage(prefix));
        player.sendMessage(ColorUtils.toComponentMiniMessage(prefix + statusLine));
        player.sendMessage(ColorUtils.toComponentMiniMessage(prefix + playersLine));
        player.sendMessage(ColorUtils.toComponentMiniMessage(prefix + versionLine));
        player.sendMessage(ColorUtils.toComponentMiniMessage(prefix + tpsLine));
        player.sendMessage(ColorUtils.toComponentMiniMessage(prefix + uptimeLine));
    }

    private String formatUptime(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) {
            return days + "d " + (hours % 24) + "h " + (minutes % 60) + "m";
        }
        if (hours > 0) {
            return hours + "h " + (minutes % 60) + "m " + (seconds % 60) + "s";
        }
        if (minutes > 0) {
            return minutes + "m " + (seconds % 60) + "s";
        }
        return seconds + "s";
    }
}

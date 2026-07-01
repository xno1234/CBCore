package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public class BanMessages {

    private final FileConfiguration config;
    private final String prefix;

    public BanMessages(FileConfiguration config) {
        this.config = config;
        this.prefix = config.getString("prefix", "");
    }

    public String get(String key, String... placeholders) {
        String msg = config.getString(key, "<missing: " + key + ">");
        return apply(msg, placeholders);
    }

    public String getRaw(String key) {
        return config.getString(key, "<missing: " + key + ">");
    }

    public List<String> getList(String key, String... placeholders) {
        List<String> list = config.getStringList(key);
        if (list.isEmpty()) {
            list = List.of("<missing: " + key + ">");
        }
        return list.stream()
                .map(line -> apply(line, placeholders))
                .toList();
    }

    public String getJoined(String key, String separator, String... placeholders) {
        return String.join(separator, getList(key, placeholders));
    }

    public Component toComponent(String key, String... placeholders) {
        return ColorUtils.toComponent(getJoined(key, "\n", placeholders));
    }

    public Component toComponentLines(String key, String... placeholders) {
        return ColorUtils.toComponent(getList(key, placeholders));
    }

    public void send(CommandSender sender, String key, String... placeholders) {
        sender.sendMessage(ColorUtils.legacy(get(key, placeholders)));
    }

    public void sendList(CommandSender sender, String key, String... placeholders) {
        for (String line : getList(key, placeholders)) {
            sender.sendMessage(ColorUtils.legacy(line));
        }
    }

    private String apply(String msg, String... placeholders) {
        msg = msg.replace("%prefix%", prefix);
        for (int i = 0; i < placeholders.length; i += 2) {
            msg = msg.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
        }
        return msg;
    }
}

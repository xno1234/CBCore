package de.cbnetwork.cbcore.modules.stream;

import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public class StreamMessages {

    private final FileConfiguration config;
    private final String prefix;

    public StreamMessages(FileConfiguration config) {
        this.config = config;
        this.prefix = config.getString("prefix", "");
    }

    public String getRaw(String key) {
        return config.getString(key, "<missing: " + key + ">");
    }

    public String get(String key, String... placeholders) {
        String msg = getRaw(key).replace("%prefix%", prefix);
        for (int i = 0; i < placeholders.length; i += 2) {
            msg = msg.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
        }
        return msg;
    }

    public List<String> getList(String key, String... placeholders) {
        List<String> list = config.getStringList(key);
        if (list.isEmpty()) {
            list = List.of("<missing: " + key + ">");
        }
        return list.stream()
                .map(line -> {
                    line = line.replace("%prefix%", prefix);
                    for (int i = 0; i < placeholders.length; i += 2) {
                        line = line.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
                    }
                    return line;
                })
                .toList();
    }

    public void send(CommandSender sender, String key, String... placeholders) {
        sender.sendMessage(ColorUtils.legacy(get(key, placeholders)));
    }

    public void sendList(CommandSender sender, String key, String... placeholders) {
        for (String line : getList(key, placeholders)) {
            sender.sendMessage(ColorUtils.legacy(line));
        }
    }
}

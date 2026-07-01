package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

public class TeleportMessages {

    private final FileConfiguration config;
    private final String prefix;

    public TeleportMessages(FileConfiguration config) {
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

    public void sendRaw(CommandSender sender, String key, String... placeholders) {
        sender.sendMessage(ColorUtils.legacy(get(key, placeholders)));
    }
}

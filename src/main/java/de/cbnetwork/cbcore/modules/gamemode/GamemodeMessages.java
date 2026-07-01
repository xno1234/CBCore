package de.cbnetwork.cbcore.modules.gamemode;

import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Locale;

public class GamemodeMessages {

    private final FileConfiguration config;
    private final String prefix;

    public GamemodeMessages(FileConfiguration config) {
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

    public String modeName(GameMode gamemode) {
        String key = "modes." + gamemode.name().toLowerCase(Locale.ROOT);
        return config.getString(key, gamemode.name());
    }
}

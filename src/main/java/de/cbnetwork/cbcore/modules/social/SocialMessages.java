package de.cbnetwork.cbcore.modules.social;

import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public class SocialMessages {

    private final FileConfiguration config;
    private final String prefix;

    public SocialMessages(FileConfiguration config) {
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

    public void sendSocial(Player player, String key) {
        String path = key + ".";

        String text = config.getString(path + "text");
        String hover = config.getString(path + "hover");
        String url = config.getString(path + "url");

        if (text == null) {
            player.sendMessage(ColorUtils.legacy(prefix + "<missing: " + key + ">"));
            return;
        }

        if (url != null && !url.isEmpty() && hover != null && !hover.isEmpty()) {
            String hoverMM = MiniMessage.miniMessage().serialize(ColorUtils.toComponentMiniMessage(hover));
            text = text.replace("<hover>", "<click:open_url:'" + url.replace("'", "\\'") + "'><hover:show_text:'" + hoverMM.replace("'", "\\'") + "'>");
            text = text.replace("</hover>", "</hover></click>");
        }

        player.sendMessage(ColorUtils.toComponentMiniMessage(prefix + text));
    }
}

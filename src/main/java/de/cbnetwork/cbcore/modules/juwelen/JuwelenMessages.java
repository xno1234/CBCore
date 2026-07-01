package de.cbnetwork.cbcore.modules.juwelen;

import de.cbnetwork.cbcore.utils.MessageUtils;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

public class JuwelenMessages {

    private final FileConfiguration config;

    public JuwelenMessages(FileConfiguration config) {
        this.config = config;
    }

    public void send(CommandSender target, String key, String... placeholders) {
        String prefix = config.getString("prefix", "");
        String msg = config.getString(key, "&cMessage not found: " + key);
        if (msg.isEmpty()) return;

        for (int i = 0; i < placeholders.length; i += 2) {
            String placeholder = placeholders[i];
            String value = placeholders[i + 1];
            msg = msg.replace("{" + placeholder + "}", value);
        }

        MessageUtils.sendRaw(target, prefix + msg);
    }
}

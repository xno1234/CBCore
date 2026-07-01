package de.cbnetwork.cbcore.modules.chat;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public record ChatConfig(
        String format,
        String joinMessage,
        String firstJoinMessage,
        String quitMessage,
        boolean antiSpamEnabled,
        int antiSpamCooldown,
        String antiSpamBypassPermission,
        boolean filterEnabled,
        String filterBypassPermission,
        String filterNotifyPermission,
        List<String> blockedPatterns
) {
    public static ChatConfig fromConfig(FileConfiguration config) {
        return new ChatConfig(
                config.getString("format", "<dark_gray>[</dark_gray>{prefix}<dark_gray>]</dark_gray> <gray>{player}<dark_gray>: </dark_gray>{message}"),
                config.getString("join-message", "<dark_gray>[<green>+</green>]</dark_gray> <gray>{player}</gray>"),
                config.getString("first-join-message", "<dark_gray>[<green>++</green>]</dark_gray> <gray>{player}</gray> <green>ist zum ersten Mal beigetreten!</green>"),
                config.getString("quit-message", "<dark_gray>[<red>-</red>]</dark_gray> <gray>{player}</gray>"),
                config.getBoolean("anti-spam.enabled", true),
                config.getInt("anti-spam.cooldown-seconds", 3),
                config.getString("anti-spam.bypass-permission", "cbcore.chat.bypassspam"),
                config.getBoolean("filter.enabled", true),
                config.getString("filter.bypass-permission", "cbcore.chat.filter.bypass"),
                config.getString("filter.notify-permission", "cbcore.chat.filter.notify"),
                config.getStringList("filter.blocked-patterns")
        );
    }
}

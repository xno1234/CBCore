package de.cbnetwork.cbcore.modules.chat;

import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

public class CommandSpyListener implements Listener {

    private final ChatManager chatManager;
    private final String format;

    public CommandSpyListener(ChatManager chatManager) {
        this.chatManager = chatManager;
        this.format = "&#36B577&lᴄᴏᴍᴍᴀɴᴅsᴘʏ &r&8» &7{player}&8: &e{command}";
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        if (event.isCancelled()) return;

        Player sender = event.getPlayer();

        for (Player spy : Bukkit.getOnlinePlayers()) {
            if (!chatManager.isCommandSpy(spy)) continue;
            if (spy.equals(sender)) continue;

            String msg = format
                    .replace("{player}", sender.getName())
                    .replace("{command}", event.getMessage());
            spy.sendMessage(ColorUtils.legacy(msg));
        }
    }
}

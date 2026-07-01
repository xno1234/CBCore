package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class MuteListener implements Listener {

    private final MuteManager muteManager;
    private final BanMessages messages;

    public MuteListener(MuteManager muteManager, BanMessages messages) {
        this.muteManager = muteManager;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        var mute = muteManager.getMute(event.getPlayer().getUniqueId());
        if (mute == null) return;

        event.setCancelled(true);
        event.getPlayer().sendMessage(ColorUtils.legacy(
                messages.get("mute-chat-blocked", "reason", mute.reason())));
    }
}

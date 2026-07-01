package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.modules.teleport.TeleportManager.TpaRequest;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.entity.Player;

public class TeleportListener implements Listener {

    private final CBCore plugin;
    private final TeleportMessages messages;
    private final TeleportManager manager;

    public TeleportListener(CBCore plugin, TeleportMessages messages, TeleportManager manager) {
        this.plugin = plugin;
        this.messages = messages;
        this.manager = manager;
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }

        TpaRequest request = manager.getRequestTo(player);
        if (request != null) {
            Player requester = plugin.getServer().getPlayer(request.sender);
            manager.removeRequest(request.sender);
            if (requester != null && requester.isOnline()) {
                messages.send(requester, "tpa-moved");
            }
        }
    }
}

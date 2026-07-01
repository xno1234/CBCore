package de.cbnetwork.cbcore.modules.gamemode;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class FlyListener implements Listener {

    private final FlyManager flyManager;

    public FlyListener(FlyManager flyManager) {
        this.flyManager = flyManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        flyManager.restorePlayer(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        flyManager.saveAll();
        flyManager.removePlayer(event.getPlayer().getUniqueId());
    }
}

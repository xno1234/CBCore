package de.cbnetwork.cbcore.listeners;

import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * General player event listener for core plugin functionality.
 * <p>
 * Handles player quit events to clean up cached data and prevent
 * memory leaks. Additional player-related cross-module concerns
 * can be added here in the future.
 */
public class PlayerListener implements Listener {

    private final PlayerDataManager playerDataManager;

    /**
     * Creates a new PlayerListener.
     *
     * @param playerDataManager the player data manager
     */
    public PlayerListener(PlayerDataManager playerDataManager) {
        this.playerDataManager = playerDataManager;
    }

    /**
     * Cleans up all cached player data when a player leaves the server.
     *
     * @param event the quit event
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        playerDataManager.removePlayer(event.getPlayer());
    }
}

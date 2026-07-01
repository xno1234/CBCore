package de.cbnetwork.cbcore.modules.scoreboard;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;

/**
 * Listener for Scoreboard-related player events.
 * <p>
 * Creates a scoreboard when a player joins, removes it when they leave,
 * and updates it when they change worlds (to support world-dependent
 * scoreboard configurations).
 */
public class ScoreboardListener implements Listener {

    private final ScoreboardManager scoreboardManager;

    /**
     * Creates a new ScoreboardListener.
     *
     * @param scoreboardManager the scoreboard manager instance
     */
    public ScoreboardListener(ScoreboardManager scoreboardManager) {
        this.scoreboardManager = scoreboardManager;
    }

    /**
     * Creates a scoreboard for a player when they join the server.
     *
     * @param event the join event
     */
    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        scoreboardManager.createScoreboard(player);
    }

    /**
     * Removes a player's scoreboard when they leave to free resources.
     *
     * @param event the quit event
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        scoreboardManager.removeScoreboard(player);
    }

    /**
     * Updates the scoreboard when a player changes worlds to reflect
     * any world-specific configuration.
     *
     * @param event the world change event
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        scoreboardManager.onWorldChange(player);
    }
}

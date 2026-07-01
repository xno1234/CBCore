package de.cbnetwork.cbcore.modules.tab;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Listener for TAB-related player events.
 * <p>
 * Applies TAB header, footer, and player list name when a player joins,
 * and cleans up cached group data when they leave.
 */
public class TABListener implements Listener {

    private final TABManager tabManager;

    /**
     * Creates a new TABListener.
     *
     * @param tabManager the TAB manager instance
     */
    public TABListener(TABManager tabManager) {
        this.tabManager = tabManager;
    }

    /**
     * Applies TAB formatting to a player on join.
     *
     * @param event the join event
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        tabManager.invalidateGroupCache(player);
        tabManager.applyToPlayer(player);
    }

    /**
     * Cleans up cached group data and nametag team when a player leaves.
     *
     * @param event the quit event
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        tabManager.invalidateGroupCache(player);
        tabManager.removeNametagTeam(player);
    }
}

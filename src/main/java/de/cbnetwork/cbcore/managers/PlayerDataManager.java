package de.cbnetwork.cbcore.managers;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages cached player data for the lifetime of a player's session.
 * <p>
 * Stores arbitrary key-value data per player and ensures proper cleanup
 * when players leave to prevent memory leaks. This manager is used by
 * modules (TAB, Scoreboard, etc.) to store per-player state.
 */
public class PlayerDataManager {

    private final Map<UUID, Map<String, Object>> playerData;

    /**
     * Creates a new empty PlayerDataManager.
     */
    public PlayerDataManager() {
        this.playerData = new ConcurrentHashMap<>();
    }

    /**
     * Stores a value for a specific player under the given key.
     *
     * @param player the player
     * @param key    the data key
     * @param value  the value to store
     */
    public void set(Player player, String key, Object value) {
        playerData.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>())
                .put(key, value);
    }

    /**
     * Retrieves a stored value for a player.
     *
     * @param player the player
     * @param key    the data key
     * @param <T>    the expected value type
     * @return the stored value, or null if not found
     */
    @SuppressWarnings("unchecked")
    public <T> T get(Player player, String key) {
        Map<String, Object> data = playerData.get(player.getUniqueId());
        if (data == null) {
            return null;
        }
        return (T) data.get(key);
    }

    /**
     * Removes a specific value for a player.
     *
     * @param player the player
     * @param key    the data key to remove
     */
    public void remove(Player player, String key) {
        Map<String, Object> data = playerData.get(player.getUniqueId());
        if (data != null) {
            data.remove(key);
        }
    }

    /**
     * Checks whether a player has stored data for the given key.
     *
     * @param player the player
     * @param key    the data key
     * @return true if data exists for the key
     */
    public boolean has(Player player, String key) {
        Map<String, Object> data = playerData.get(player.getUniqueId());
        return data != null && data.containsKey(key);
    }

    /**
     * Removes all stored data for a player. Should be called when a player
     * leaves the server to prevent memory leaks.
     *
     * @param player the player to remove
     */
    public void removePlayer(Player player) {
        playerData.remove(player.getUniqueId());
    }

    /**
     * Removes all stored data for a player by UUID.
     *
     * @param uuid the UUID of the player
     */
    public void removePlayer(UUID uuid) {
        playerData.remove(uuid);
    }

    /**
     * Clears all cached player data. Called on plugin shutdown.
     */
    public void clearAll() {
        playerData.clear();
    }

    /**
     * Returns the number of players with cached data.
     *
     * @return player count
     */
    public int getCachedPlayerCount() {
        return playerData.size();
    }
}

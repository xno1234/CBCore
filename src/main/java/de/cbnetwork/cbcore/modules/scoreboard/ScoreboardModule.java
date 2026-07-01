package de.cbnetwork.cbcore.modules.scoreboard;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;

/**
 * Scoreboard module implementation.
 * <p>
 * Provides a modern sidebar scoreboard with support for up to 15 lines,
 * PlaceholderAPI placeholders, world-dependent configurations, and automatic
 * updates on a configurable interval. The scoreboard is created per-player
 * using the Bukkit Scoreboard API with Team-based line rendering.
 */
public class ScoreboardModule implements Module {

    private static final String MODULE_NAME = "scoreboard";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private final PlayerDataManager playerDataManager;
    private ScoreboardConfig config;
    private ScoreboardManager scoreboardManager;
    private ScoreboardListener scoreboardListener;

    /**
     * Creates a new ScoreboardModule.
     *
     * @param plugin            the main plugin instance
     * @param configManager     the configuration manager
     * @param playerDataManager the player data manager
     */
    public ScoreboardModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.playerDataManager = playerDataManager;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void enable() {
        this.config = ScoreboardConfig.load(configManager);
        this.scoreboardManager = new ScoreboardManager(plugin, playerDataManager, config);
        this.scoreboardListener = new ScoreboardListener(scoreboardManager);

        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(scoreboardListener, plugin));
        scoreboardManager.initialize();

        plugin.getSLF4JLogger().info("Scoreboard module enabled");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void disable() {
        if (scoreboardManager != null) {
            scoreboardManager.shutdown();
        }
        HandlerList.unregisterAll(scoreboardListener);

        plugin.getSLF4JLogger().info("Scoreboard module disabled");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return MODULE_NAME;
    }

    /**
     * Returns the scoreboard manager.
     *
     * @return the scoreboard manager instance
     */
    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }
}

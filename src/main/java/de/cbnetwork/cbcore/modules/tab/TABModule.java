package de.cbnetwork.cbcore.modules.tab;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;

/**
 * TAB module implementation.
 * <p>
 * Provides a configurable player TAB list with header, footer, group-based
 * name formatting, LuckPerms prefix/suffix support, and PlaceholderAPI
 * integration. The module refreshes automatically on a configurable interval
 * and on player join/quit events.
 */
public class TABModule implements Module {

    private static final String MODULE_NAME = "tab";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private final PlayerDataManager playerDataManager;
    private TABConfig config;
    private TABManager tabManager;
    private TABListener tabListener;

    /**
     * Creates a new TABModule.
     *
     * @param plugin            the main plugin instance
     * @param configManager     the configuration manager
     * @param playerDataManager the player data manager
     */
    public TABModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.playerDataManager = playerDataManager;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void enable() {
        this.config = TABConfig.load(configManager);
        this.tabManager = new TABManager(plugin, playerDataManager, config);
        this.tabListener = new TABListener(tabManager);

        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(tabListener, plugin));
        tabManager.initialize();

        plugin.getSLF4JLogger().info("TAB module enabled");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void disable() {
        if (tabManager != null) {
            tabManager.shutdown();
        }
        HandlerList.unregisterAll(tabListener);

        plugin.getSLF4JLogger().info("TAB module disabled");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return MODULE_NAME;
    }

    /**
     * Returns the TAB manager.
     *
     * @return the TAB manager instance
     */
    public TABManager getTabManager() {
        return tabManager;
    }
}

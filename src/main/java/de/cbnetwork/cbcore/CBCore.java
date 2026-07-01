package de.cbnetwork.cbcore;

import de.cbnetwork.cbcore.commands.CBCoreCommand;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.database.DatabaseManager;
import de.cbnetwork.cbcore.utils.MessageUtils;
import de.cbnetwork.cbcore.listeners.PlayerListener;
import de.cbnetwork.cbcore.managers.ModuleManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main plugin class for CBCore.
 * <p>
 * Initialises all core systems during startup: configuration manager,
 * player data manager, module manager, and command registration.
 * On shutdown, gracefully disables all active modules and clears cached data.
 * <p>
 * The plugin uses a modular architecture where each feature (TAB, Scoreboard,
 * etc.) is an independent {@link de.cbnetwork.cbcore.api.Module} loaded by
 * the {@link ModuleManager}. Dependencies are injected via constructors
 * to keep the system loosely coupled and testable.
 */
public final class CBCore extends JavaPlugin {

    private ConfigManager configManager;
    private PlayerDataManager playerDataManager;
    private ModuleManager moduleManager;
    private DatabaseManager databaseManager;

    /**
     * Called when the plugin is enabled. Initialises all systems and loads modules.
     */
    @Override
    public void onEnable() {
        long startTime = System.currentTimeMillis();

        getSLF4JLogger().info("Initialising CBCore...");

        this.configManager = new ConfigManager(this);
        configManager.loadAllConfigs();

        var rootConfig = configManager.loadConfig("config.yml");
        MessageUtils.setPrefix(rootConfig.getString("prefix", ""));
        this.databaseManager = new DatabaseManager(this, rootConfig);

        this.playerDataManager = new PlayerDataManager();

        Bukkit.getPluginManager().registerEvents(new PlayerListener(playerDataManager), this);

        this.moduleManager = new ModuleManager(this, configManager, playerDataManager);
        moduleManager.loadModules();
        moduleManager.enableModules();

        CBCoreCommand command = new CBCoreCommand(this, moduleManager);
        getCommand("cbcore").setExecutor(command);
        getCommand("cbcore").setTabCompleter(command);

        long elapsed = System.currentTimeMillis() - startTime;
        getSLF4JLogger().info("CBCore enabled successfully in {}ms", elapsed);
    }

    /**
     * Called when the plugin is disabled. Disables all modules and clears data.
     */
    @Override
    public void onDisable() {
        getSLF4JLogger().info("Shutting down CBCore...");

        if (moduleManager != null) {
            moduleManager.disableModules();
        }
        if (playerDataManager != null) {
            playerDataManager.clearAll();
        }

        if (databaseManager != null) {
            databaseManager.close();
        }

        getSLF4JLogger().info("CBCore disabled");
    }

    /**
     * Returns the configuration manager.
     *
     * @return the ConfigManager instance
     */
    public ConfigManager getConfigManager() {
        return configManager;
    }

    /**
     * Returns the player data manager.
     *
     * @return the PlayerDataManager instance
     */
    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    /**
     * Returns the module manager.
     *
     * @return the ModuleManager instance
     */
    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }
}

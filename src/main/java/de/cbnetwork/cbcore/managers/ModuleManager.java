package de.cbnetwork.cbcore.managers;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.modules.announce.AnnounceModule;
import de.cbnetwork.cbcore.modules.ban.BanModule;
import de.cbnetwork.cbcore.modules.chat.ChatModule;
import de.cbnetwork.cbcore.modules.economy.EconomyModule;
import de.cbnetwork.cbcore.modules.gamemode.GamemodeModule;
import de.cbnetwork.cbcore.modules.healing.HealingModule;
import de.cbnetwork.cbcore.modules.home.HomeModule;
import de.cbnetwork.cbcore.modules.item.ItemModule;
import de.cbnetwork.cbcore.modules.maintenance.MaintenanceModule;
import de.cbnetwork.cbcore.modules.message.MessageModule;
import de.cbnetwork.cbcore.modules.scoreboard.ScoreboardModule;
import de.cbnetwork.cbcore.modules.social.SocialModule;
import de.cbnetwork.cbcore.modules.spawn.SpawnModule;
import de.cbnetwork.cbcore.modules.tab.TABModule;
import de.cbnetwork.cbcore.modules.rtp.RTPModule;
import de.cbnetwork.cbcore.modules.motd.MOTDModule;
import de.cbnetwork.cbcore.modules.teleport.TeleportModule;
import de.cbnetwork.cbcore.modules.sign.SignModule;
import de.cbnetwork.cbcore.modules.warp.WarpModule;
import de.cbnetwork.cbcore.modules.weather.WeatherModule;
import de.cbnetwork.cbcore.modules.help.HelpModule;
import de.cbnetwork.cbcore.modules.inventory.InventoryModule;
import de.cbnetwork.cbcore.modules.juwelen.JuwelenModule;
import de.cbnetwork.cbcore.modules.starter.StarterModule;
import de.cbnetwork.cbcore.modules.status.StatusModule;
import de.cbnetwork.cbcore.modules.vanish.VanishModule;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Manages the lifecycle of all plugin modules.
 * <p>
 * Each module has its own {@code config.yml} inside {@code modules/<name>/}
 * with an {@code enabled} flag. The ModuleManager checks this flag before
 * registering a module. Each module is started during plugin startup and
 * stopped during shutdown or reload.
 */
public class ModuleManager {

    private final CBCore plugin;
    private final ConfigManager configManager;
    private final PlayerDataManager playerDataManager;
    private final List<Module> modules;

    /**
     * Creates a new ModuleManager.
     *
     * @param plugin            the main plugin instance
     * @param configManager     the configuration manager
     * @param playerDataManager the player data manager
     */
    public ModuleManager(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.playerDataManager = playerDataManager;
        this.modules = new ArrayList<>();
    }

    /**
     * Loads all modules by reading their module-specific config.yml files.
     * A module is only registered if its {@code enabled} flag is {@code true}.
     */
    public void loadModules() {
        if (isModuleEnabled("tab")) {
            registerModule(new TABModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("scoreboard")) {
            registerModule(new ScoreboardModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("gamemode")) {
            registerModule(new GamemodeModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("teleport")) {
            registerModule(new TeleportModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("social")) {
            registerModule(new SocialModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("chat")) {
            registerModule(new ChatModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("weather")) {
            registerModule(new WeatherModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("healing")) {
            registerModule(new HealingModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("economy")) {
            registerModule(new EconomyModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("message")) {
            registerModule(new MessageModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("ban")) {
            registerModule(new BanModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("spawn")) {
            registerModule(new SpawnModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("warp")) {
            registerModule(new WarpModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("sign")) {
            registerModule(new SignModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("item")) {
            registerModule(new ItemModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("maintenance")) {
            registerModule(new MaintenanceModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("home")) {
            registerModule(new HomeModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("announce")) {
            registerModule(new AnnounceModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("rtp")) {
            registerModule(new RTPModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("motd")) {
            registerModule(new MOTDModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("help")) {
            registerModule(new HelpModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("vanish")) {
            registerModule(new VanishModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("inventory")) {
            registerModule(new InventoryModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("juwelen")) {
            registerModule(new JuwelenModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("starter")) {
            registerModule(new StarterModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("status")) {
            registerModule(new StatusModule(plugin, configManager, playerDataManager));
        }

        if (isModuleEnabled("stream")) {
            registerModule(new de.cbnetwork.cbcore.modules.stream.StreamModule(plugin, configManager, playerDataManager));
        }

        plugin.getSLF4JLogger().info("Loaded {} modules", modules.size());
    }

    /**
     * Checks whether a module is enabled by reading its config.yml.
     *
     * @param moduleName the module name
     * @return true if the module is enabled or no config exists
     */
    private boolean isModuleEnabled(String moduleName) {
        FileConfiguration config = configManager.getConfig("modules/" + moduleName + "/config.yml");
        return config == null || config.getBoolean("enabled", true);
    }

    /**
     * Registers a module but does not enable it yet.
     *
     * @param module the module to register
     */
    private void registerModule(Module module) {
        modules.add(module);
        plugin.getSLF4JLogger().info("Registered module: {}", module.getName());
    }

    /**
     * Enables all registered modules in order.
     */
    public void enableModules() {
        for (Module module : modules) {
            try {
                module.enable();
                plugin.getSLF4JLogger().info("Enabled module: {}", module.getName());
            } catch (Exception e) {
                plugin.getSLF4JLogger().warn("Failed to enable module: {}", module.getName(), e);
            }
        }
    }

    /**
     * Disables all registered modules in reverse order.
     */
    public void disableModules() {
        for (int i = modules.size() - 1; i >= 0; i--) {
            Module module = modules.get(i);
            try {
                module.disable();
                plugin.getSLF4JLogger().info("Disabled module: {}", module.getName());
            } catch (Exception e) {
                plugin.getSLF4JLogger().warn("Failed to disable module: {}", module.getName(), e);
            }
        }
    }

    /**
     * Finds a registered module by name.
     *
     * @param name the module name
     * @return an Optional containing the module if found
     */
    public Optional<Module> getModule(String name) {
        return modules.stream()
                .filter(m -> m.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    /**
     * Returns an unmodifiable view of all registered modules.
     *
     * @return list of all modules
     */
    public List<Module> getModules() {
        return List.copyOf(modules);
    }

    /**
     * Reloads all modules by disabling and re-enabling them.
     */
    public void reloadModules() {
        disableModules();
        modules.clear();
        configManager.reloadAllConfigs();
        loadModules();
        enableModules();
    }
}

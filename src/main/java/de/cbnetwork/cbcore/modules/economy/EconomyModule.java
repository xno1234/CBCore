package de.cbnetwork.cbcore.modules.economy;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.ServicePriority;

public class EconomyModule implements Module, Listener {

    private static final String MODULE_NAME = "economy";
    private static final String MESSAGES_PATH = "modules/economy/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private EconomyManager manager;
    private EcoCommand ecoCommand;
    private PayCommand payCommand;

    public EconomyModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        var messages = new EconomyMessages(messagesConfig);

        this.manager = new EconomyManager(plugin);

        Bukkit.getServicesManager().register(Economy.class, new VaultEconomyProvider(manager), plugin, ServicePriority.Highest);

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new EcoPlaceholderExpansion(manager).register();
        }

        this.ecoCommand = new EcoCommand(plugin, messages, manager);
        this.payCommand = new PayCommand(plugin, messages, manager);

        var ecoCmd = plugin.getCommand("eco");
        if (ecoCmd != null) {
            ecoCmd.setExecutor(ecoCommand);
            ecoCmd.setTabCompleter(ecoCommand);
        }

        var payCmd = plugin.getCommand("pay");
        if (payCmd != null) {
            payCmd.setExecutor(payCommand);
        }

        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(this, plugin));

        plugin.getSLF4JLogger().info("Economy module enabled");
    }

    @Override
    public void disable() {
        Bukkit.getServicesManager().unregister(Economy.class, plugin);

        var ecoCmd = plugin.getCommand("eco");
        if (ecoCmd != null) {
            ecoCmd.setExecutor(null);
        }

        var payCmd = plugin.getCommand("pay");
        if (payCmd != null) {
            payCmd.setExecutor(null);
        }

        HandlerList.unregisterAll(this);

        if (manager != null) {
            manager.save();
        }

        plugin.getSLF4JLogger().info("Economy module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        manager.getBalance(event.getPlayer().getUniqueId());
    }
}

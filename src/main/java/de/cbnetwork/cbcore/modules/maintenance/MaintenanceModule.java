package de.cbnetwork.cbcore.modules.maintenance;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.server.ServerListPingEvent;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class MaintenanceModule implements Module, Listener {

    private static final String MODULE_NAME = "maintenance";
    private static final String MESSAGES_PATH = "modules/maintenance/messages.yml";
    private static final String DATA_PATH = "modules/maintenance/data.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private MaintenanceMessages messages;
    private File dataFile;
    private FileConfiguration dataConfig;
    private boolean maintenanceEnabled;
    private String motdLine1;
    private String motdLine2;
    private List<String> kickMessageLines;

    public MaintenanceModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var moduleConfig = configManager.loadConfig("modules/maintenance/config.yml");
        this.motdLine1 = moduleConfig.getString("motd.line1", "&c&lServer is currently under maintenance!");
        this.motdLine2 = moduleConfig.getString("motd.line2", "&7We will be back soon");
        this.kickMessageLines = moduleConfig.getStringList("kick-message");
        if (this.kickMessageLines.isEmpty()) {
            this.kickMessageLines = List.of("&c&lServer is currently under maintenance.");
        }

        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new MaintenanceMessages(messagesConfig);

        this.dataFile = new File(plugin.getDataFolder(), DATA_PATH);
        loadData();

        plugin.getCommand("wartung").setExecutor(new MaintenanceCommand(plugin, messages, this));
        plugin.getCommand("wartung").setTabCompleter(new MaintenanceCommand(plugin, messages, this));

        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(this, plugin));

        plugin.getSLF4JLogger().info("Maintenance module enabled (status: {})", maintenanceEnabled);
    }

    @Override
    public void disable() {
        plugin.getCommand("wartung").setExecutor(null);
        plugin.getCommand("wartung").setTabCompleter(null);
        HandlerList.unregisterAll(this);

        plugin.getSLF4JLogger().info("Maintenance module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public boolean isEnabled() {
        return maintenanceEnabled;
    }

    public void setEnabled(boolean enabled) {
        this.maintenanceEnabled = enabled;
        saveData();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerLogin(PlayerLoginEvent event) {
        if (!maintenanceEnabled) return;
        if (event.getPlayer().hasPermission("cbcore.maintenance.bypass")) return;

        event.disallow(PlayerLoginEvent.Result.KICK_OTHER, ColorUtils.toComponent(String.join("\n", kickMessageLines)));
    }

    @EventHandler
    public void onServerListPing(ServerListPingEvent event) {
        if (!maintenanceEnabled) return;

        Component motd = ColorUtils.toComponent(motdLine1 + "\n" + motdLine2);
        event.motd(motd);
    }

    private void loadData() {
        if (!dataFile.exists()) {
            this.maintenanceEnabled = false;
            return;
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        this.maintenanceEnabled = dataConfig.getBoolean("maintenance", false);
    }

    private void saveData() {
        if (dataConfig == null) {
            dataConfig = new YamlConfiguration();
        }
        dataConfig.set("maintenance", maintenanceEnabled);
        try {
            dataFile.getParentFile().mkdirs();
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().warn("Could not save maintenance data", e);
        }
    }
}

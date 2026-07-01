package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import org.bukkit.configuration.file.FileConfiguration;

public class TeleportModule implements Module {

    private static final String MODULE_NAME = "teleport";
    private static final String MESSAGES_PATH = "modules/teleport/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private TeleportMessages messages;
    private TeleportManager manager;
    private TeleportListener listener;

    public TeleportModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        FileConfiguration teleportConfig = configManager.loadConfig("modules/teleport/config.yml");
        int cooldown = teleportConfig.getInt("cooldown", 30);
        int timeout = teleportConfig.getInt("tpa-timeout", 60);

        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new TeleportMessages(messagesConfig);
        this.manager = new TeleportManager(plugin, cooldown, timeout);
        this.listener = new TeleportListener(plugin, messages, manager);

        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(listener, plugin));

        var tpaCmd = plugin.getCommand("tpa");
        if (tpaCmd != null) {
            tpaCmd.setExecutor(new TpaCommand(plugin, messages, manager));
        }

        var tpacceptCmd = plugin.getCommand("tpaccept");
        if (tpacceptCmd != null) {
            tpacceptCmd.setExecutor(new TpacceptCommand(plugin, messages, manager));
        }

        var tpdenyCmd = plugin.getCommand("tpdeny");
        if (tpdenyCmd != null) {
            tpdenyCmd.setExecutor(new TpdenyCommand(plugin, messages, manager));
        }

        var tpcancelCmd = plugin.getCommand("tpcancel");
        if (tpcancelCmd != null) {
            tpcancelCmd.setExecutor(new TpcancelCommand(plugin, messages, manager));
        }

        var tpCmd = plugin.getCommand("tp");
        if (tpCmd != null) {
            tpCmd.setExecutor(new TpCommand(plugin, messages));
        }

        var tphereCmd = plugin.getCommand("tphere");
        if (tphereCmd != null) {
            tphereCmd.setExecutor(new TphereCommand(plugin, messages));
        }

        var tpahereCmd = plugin.getCommand("tpahere");
        if (tpahereCmd != null) {
            tpahereCmd.setExecutor(new TpahereCommand(plugin, messages, manager));
        }

        plugin.getSLF4JLogger().info("Teleport module enabled");
    }

    @Override
    public void disable() {
        for (String alias : new String[]{"tpa", "tpaccept", "tpdeny", "tpcancel", "tp", "tphere", "tpahere"}) {
            var cmd = plugin.getCommand(alias);
            if (cmd != null) {
                cmd.setExecutor(null);
            }
        }

        HandlerList.unregisterAll(listener);

        plugin.getSLF4JLogger().info("Teleport module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }
}

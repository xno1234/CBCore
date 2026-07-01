package de.cbnetwork.cbcore.modules.gamemode;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class GamemodeModule implements Module {

    private static final String MODULE_NAME = "gamemode";
    private static final String MESSAGES_PATH = "modules/gamemode/messages.yml";
    private static final String FLY_CONFIG_PATH = "modules/fly/config.yml";
    private static final String FLY_MESSAGES_PATH = "modules/fly/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private final Set<UUID> spyPlayers;
    private GamemodeCommand command;
    private GamemodeSpyCommand spyCommand;
    private FlyManager flyManager;
    private FlyListener flyListener;

    public GamemodeModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.spyPlayers = Collections.synchronizedSet(new HashSet<>());
    }

    @Override
    public void enable() {
        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        var messages = new GamemodeMessages(messagesConfig);

        this.command = new GamemodeCommand(plugin, messages, spyPlayers);
        this.spyCommand = new GamemodeSpyCommand(plugin, messages, spyPlayers);

        for (String alias : new String[]{"gmc", "gms", "gmsp", "gma", "gamemode"}) {
            var cmd = plugin.getCommand(alias);
            if (cmd != null) {
                cmd.setExecutor(command);
            }
        }

        var spyCmd = plugin.getCommand("gmspy");
        if (spyCmd != null) {
            spyCmd.setExecutor(spyCommand);
        }

        this.flyManager = new FlyManager(plugin);

        var flyMessagesConfig = configManager.loadConfig(FLY_MESSAGES_PATH);
        var flyMessages = new FlyMessages(flyMessagesConfig);

        var flyCmd = plugin.getCommand("fly");
        if (flyCmd != null) {
            flyCmd.setExecutor(new FlyCommand(plugin, flyMessages, flyManager));
        }

        var flySpeedCmd = plugin.getCommand("flyspeed");
        if (flySpeedCmd != null) {
            flySpeedCmd.setExecutor(new FlySpeedCommand(plugin, flyMessages, flyManager));
        }

        this.flyListener = new FlyListener(flyManager);
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(flyListener, plugin));

        for (var player : Bukkit.getOnlinePlayers()) {
            flyManager.restorePlayer(player);
        }

        plugin.getSLF4JLogger().info("Gamemode module enabled");
    }

    @Override
    public void disable() {
        for (String alias : new String[]{"gmc", "gms", "gmsp", "gma", "gmspy", "fly", "flyspeed", "gamemode"}) {
            var cmd = plugin.getCommand(alias);
            if (cmd != null) {
                cmd.setExecutor(null);
            }
        }

        if (flyManager != null) {
            flyManager.saveAll();
        }
        HandlerList.unregisterAll(flyListener);
        spyPlayers.clear();

        plugin.getSLF4JLogger().info("Gamemode module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public Set<UUID> getSpyPlayers() {
        return spyPlayers;
    }
}

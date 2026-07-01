package de.cbnetwork.cbcore.modules.spawn;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.File;
import java.io.IOException;

public class SpawnModule implements Module, Listener {

    private static final String MODULE_NAME = "spawn";
    private static final String MESSAGES_PATH = "modules/spawn/messages.yml";
    private static final String SPAWN_DATA_PATH = "modules/spawn/spawn.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private SpawnMessages messages;
    private File spawnDataFile;
    private FileConfiguration spawnDataConfig;
    private boolean teleportOnJoin;

    public SpawnModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var moduleConfig = configManager.loadConfig("modules/spawn/config.yml");
        this.teleportOnJoin = moduleConfig.getBoolean("teleport-on-join", true);

        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new SpawnMessages(messagesConfig);

        this.spawnDataFile = new File(plugin.getDataFolder(), SPAWN_DATA_PATH);
        loadSpawnData();

        plugin.getCommand("spawn").setExecutor(new SpawnCommand(plugin, messages, this));
        plugin.getCommand("setspawn").setExecutor(new SetSpawnCommand(plugin, messages, this));
        plugin.getCommand("delspawn").setExecutor(new DelSpawnCommand(plugin, messages, this));

        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(this, plugin));

        plugin.getSLF4JLogger().info("Spawn module enabled (teleport-on-join: {})", teleportOnJoin);
    }

    @Override
    public void disable() {
        plugin.getCommand("spawn").setExecutor(null);
        plugin.getCommand("setspawn").setExecutor(null);
        plugin.getCommand("delspawn").setExecutor(null);

        HandlerList.unregisterAll(this);

        plugin.getSLF4JLogger().info("Spawn module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!teleportOnJoin) return;
        Location spawn = getSpawnLocation();
        if (spawn != null) {
            event.getPlayer().teleport(spawn);
        }
    }

    public Location getSpawnLocation() {
        if (spawnDataConfig == null) return null;
        String worldName = spawnDataConfig.getString("world");
        if (worldName == null) return null;
        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;
        double x = spawnDataConfig.getDouble("x");
        double y = spawnDataConfig.getDouble("y");
        double z = spawnDataConfig.getDouble("z");
        float yaw = (float) spawnDataConfig.getDouble("yaw");
        float pitch = (float) spawnDataConfig.getDouble("pitch");
        return new Location(world, x, y, z, yaw, pitch);
    }

    public void setSpawnLocation(Location location) {
        if (spawnDataConfig == null) {
            spawnDataConfig = new YamlConfiguration();
        }
        spawnDataConfig.set("world", location.getWorld().getName());
        spawnDataConfig.set("x", location.getX());
        spawnDataConfig.set("y", location.getY());
        spawnDataConfig.set("z", location.getZ());
        spawnDataConfig.set("yaw", (double) location.getYaw());
        spawnDataConfig.set("pitch", (double) location.getPitch());
        saveSpawnData();
    }

    public void removeSpawnLocation() {
        spawnDataFile.delete();
        spawnDataConfig = null;
    }

    private void loadSpawnData() {
        if (!spawnDataFile.exists()) return;
        spawnDataConfig = YamlConfiguration.loadConfiguration(spawnDataFile);
    }

    private void saveSpawnData() {
        try {
            spawnDataFile.getParentFile().mkdirs();
            spawnDataConfig.save(spawnDataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().warn("Could not save spawn data", e);
        }
    }
}

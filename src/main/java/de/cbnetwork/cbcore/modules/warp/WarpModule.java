package de.cbnetwork.cbcore.modules.warp;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class WarpModule implements Module {

    private static final String MODULE_NAME = "warp";
    private static final String MESSAGES_PATH = "modules/warp/messages.yml";
    private static final String WARPS_DATA_PATH = "modules/warp/warps.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private WarpMessages messages;
    private File warpsDataFile;
    private FileConfiguration warpsDataConfig;
    private final Map<String, Location> warps = new HashMap<>();

    public WarpModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        configManager.loadConfig("modules/warp/config.yml");

        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new WarpMessages(messagesConfig);

        this.warpsDataFile = new File(plugin.getDataFolder(), WARPS_DATA_PATH);
        loadWarps();

        WarpCommand warpCommand = new WarpCommand(plugin, messages, this);
        plugin.getCommand("warp").setExecutor(warpCommand);
        plugin.getCommand("warp").setTabCompleter(warpCommand);

        plugin.getCommand("setwarp").setExecutor(new SetWarpCommand(plugin, messages, this));

        DelWarpCommand delWarpCommand = new DelWarpCommand(plugin, messages, this);
        plugin.getCommand("delwarp").setExecutor(delWarpCommand);
        plugin.getCommand("delwarp").setTabCompleter(delWarpCommand);

        plugin.getCommand("warps").setExecutor(new WarpsCommand(plugin, messages, this));

        plugin.getSLF4JLogger().info("Warp module enabled ({} warps loaded)", warps.size());
    }

    @Override
    public void disable() {
        plugin.getCommand("warp").setExecutor(null);
        plugin.getCommand("setwarp").setExecutor(null);
        plugin.getCommand("delwarp").setExecutor(null);
        plugin.getCommand("warps").setExecutor(null);

        warps.clear();

        plugin.getSLF4JLogger().info("Warp module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public WarpMessages getMessages() {
        return messages;
    }

    public Location getWarp(String name) {
        return warps.get(name.toLowerCase());
    }

    public Set<String> getWarpNames() {
        return Collections.unmodifiableSet(warps.keySet());
    }

    public boolean warpExists(String name) {
        return warps.containsKey(name.toLowerCase());
    }

    public void setWarp(String name, Location location) {
        warps.put(name.toLowerCase(), location);
        saveWarps();
    }

    public boolean removeWarp(String name) {
        Location removed = warps.remove(name.toLowerCase());
        if (removed != null) {
            saveWarps();
            return true;
        }
        return false;
    }

    public int getWarpCount() {
        return warps.size();
    }

    private void loadWarps() {
        if (!warpsDataFile.exists()) return;
        warpsDataConfig = YamlConfiguration.loadConfiguration(warpsDataFile);

        ConfigurationSection section = warpsDataConfig.getConfigurationSection("warps");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            String worldName = section.getString(key + ".world");
            if (worldName == null) continue;
            World world = Bukkit.getWorld(worldName);
            if (world == null) continue;

            double x = section.getDouble(key + ".x");
            double y = section.getDouble(key + ".y");
            double z = section.getDouble(key + ".z");
            float yaw = (float) section.getDouble(key + ".yaw");
            float pitch = (float) section.getDouble(key + ".pitch");

            warps.put(key, new Location(world, x, y, z, yaw, pitch));
        }
    }

    private void saveWarps() {
        if (warpsDataConfig == null) {
            warpsDataConfig = new YamlConfiguration();
        }

        warpsDataConfig.set("warps", null);
        for (Map.Entry<String, Location> entry : warps.entrySet()) {
            String path = "warps." + entry.getKey();
            Location loc = entry.getValue();
            warpsDataConfig.set(path + ".world", loc.getWorld().getName());
            warpsDataConfig.set(path + ".x", loc.getX());
            warpsDataConfig.set(path + ".y", loc.getY());
            warpsDataConfig.set(path + ".z", loc.getZ());
            warpsDataConfig.set(path + ".yaw", (double) loc.getYaw());
            warpsDataConfig.set(path + ".pitch", (double) loc.getPitch());
        }

        try {
            warpsDataFile.getParentFile().mkdirs();
            warpsDataConfig.save(warpsDataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().warn("Could not save warps data", e);
        }
    }
}

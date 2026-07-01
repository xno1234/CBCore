package de.cbnetwork.cbcore.modules.home;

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
import org.bukkit.event.HandlerList;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class HomeModule implements Module {

    private static final String MODULE_NAME = "home";
    private static final String MESSAGES_PATH = "modules/home/messages.yml";
    private static final String DATA_PATH = "modules/home/homes.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private HomeMessages messages;
    private HomeGui homeGui;
    private File homesDataFile;
    private FileConfiguration homesDataConfig;
    private final Map<UUID, Map<String, Location>> playerHomes = new HashMap<>();
    private int maxHomes;

    public HomeModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var moduleConfig = configManager.loadConfig("modules/home/config.yml");
        this.maxHomes = moduleConfig.getInt("max-homes", 5);

        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new HomeMessages(messagesConfig);

        this.homesDataFile = new File(plugin.getDataFolder(), DATA_PATH);
        loadHomes();

        this.homeGui = new HomeGui(plugin, messages, this);
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(homeGui, plugin));

        plugin.getCommand("home").setExecutor(new HomeCommand(plugin, messages, this, homeGui));
        plugin.getCommand("home").setTabCompleter(new HomeCommand(plugin, messages, this, homeGui));
        plugin.getCommand("sethome").setExecutor(new SetHomeCommand(plugin, messages, this));
        plugin.getCommand("delhome").setExecutor(new DelHomeCommand(plugin, messages, this));
        plugin.getCommand("delhome").setTabCompleter(new DelHomeCommand(plugin, messages, this));
        plugin.getCommand("homes").setExecutor(new HomesCommand(plugin, messages, this));

        plugin.getSLF4JLogger().info("Home module enabled (max homes: {})", maxHomes);
    }

    @Override
    public void disable() {
        plugin.getCommand("home").setExecutor(null);
        plugin.getCommand("home").setTabCompleter(null);
        HandlerList.unregisterAll(homeGui);
        plugin.getCommand("sethome").setExecutor(null);
        plugin.getCommand("delhome").setExecutor(null);
        plugin.getCommand("delhome").setTabCompleter(null);
        plugin.getCommand("homes").setExecutor(null);

        playerHomes.clear();

        plugin.getSLF4JLogger().info("Home module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public HomeMessages getMessages() {
        return messages;
    }

    public int getMaxHomes() {
        return maxHomes;
    }

    public Set<String> getHomeNames(UUID playerId) {
        Map<String, Location> homes = playerHomes.get(playerId);
        if (homes == null) return Collections.emptySet();
        return Collections.unmodifiableSet(homes.keySet());
    }

    public int getHomeCount(UUID playerId) {
        Map<String, Location> homes = playerHomes.get(playerId);
        return homes == null ? 0 : homes.size();
    }

    public Location getHome(UUID playerId, String name) {
        Map<String, Location> homes = playerHomes.get(playerId);
        if (homes == null) return null;
        return homes.get(name.toLowerCase());
    }

    public boolean homeExists(UUID playerId, String name) {
        Map<String, Location> homes = playerHomes.get(playerId);
        return homes != null && homes.containsKey(name.toLowerCase());
    }

    public void setHome(UUID playerId, String name, Location location) {
        playerHomes.computeIfAbsent(playerId, k -> new HashMap<>())
                .put(name.toLowerCase(), location);
        saveHomes();
    }

    public boolean removeHome(UUID playerId, String name) {
        Map<String, Location> homes = playerHomes.get(playerId);
        if (homes == null) return false;
        Location removed = homes.remove(name.toLowerCase());
        if (removed != null) {
            saveHomes();
            return true;
        }
        return false;
    }

    private void loadHomes() {
        if (!homesDataFile.exists()) return;
        homesDataConfig = YamlConfiguration.loadConfiguration(homesDataFile);

        ConfigurationSection section = homesDataConfig.getConfigurationSection("homes");
        if (section == null) return;

        for (String uuidStr : section.getKeys(false)) {
            UUID playerId = UUID.fromString(uuidStr);
            ConfigurationSection playerSection = section.getConfigurationSection(uuidStr);
            if (playerSection == null) continue;

            Map<String, Location> homes = new HashMap<>();
            for (String homeName : playerSection.getKeys(false)) {
                String worldName = playerSection.getString(homeName + ".world");
                if (worldName == null) continue;
                World world = Bukkit.getWorld(worldName);
                if (world == null) continue;

                double x = playerSection.getDouble(homeName + ".x");
                double y = playerSection.getDouble(homeName + ".y");
                double z = playerSection.getDouble(homeName + ".z");
                float yaw = (float) playerSection.getDouble(homeName + ".yaw");
                float pitch = (float) playerSection.getDouble(homeName + ".pitch");

                homes.put(homeName, new Location(world, x, y, z, yaw, pitch));
            }
            playerHomes.put(playerId, homes);
        }
    }

    private void saveHomes() {
        if (homesDataConfig == null) {
            homesDataConfig = new YamlConfiguration();
        }

        homesDataConfig.set("homes", null);
        for (Map.Entry<UUID, Map<String, Location>> playerEntry : playerHomes.entrySet()) {
            String playerPath = "homes." + playerEntry.getKey().toString();
            for (Map.Entry<String, Location> homeEntry : playerEntry.getValue().entrySet()) {
                String path = playerPath + "." + homeEntry.getKey();
                Location loc = homeEntry.getValue();
                homesDataConfig.set(path + ".world", loc.getWorld().getName());
                homesDataConfig.set(path + ".x", loc.getX());
                homesDataConfig.set(path + ".y", loc.getY());
                homesDataConfig.set(path + ".z", loc.getZ());
                homesDataConfig.set(path + ".yaw", (double) loc.getYaw());
                homesDataConfig.set(path + ".pitch", (double) loc.getPitch());
            }
        }

        try {
            homesDataFile.getParentFile().mkdirs();
            homesDataConfig.save(homesDataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().warn("Could not save homes data", e);
        }
    }
}

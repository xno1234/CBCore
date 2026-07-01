package de.cbnetwork.cbcore.modules.rtp;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.database.DatabaseManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.HandlerList;

import java.sql.ResultSet;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class RTPModule implements Module {

    private static final String MODULE_NAME = "rtp";
    private static final String MESSAGES_PATH = "modules/rtp/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private DatabaseManager database;
    private RTPMessages messages;
    private RTPGui gui;
    private final Set<String> disabledWorlds = new HashSet<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    private double centerX;
    private double centerZ;
    private int defaultMinRadius;
    private int defaultMaxRadius;
    private int cooldownSeconds;
    private boolean useWorldborder;
    private int maxAttempts;
    private boolean useDeluxeMenus;
    private String overworldName;
    private String netherName;
    private String endName;

    public RTPModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var moduleConfig = configManager.loadConfig("modules/rtp/config.yml");
        this.centerX = moduleConfig.getDouble("center.x", 0);
        this.centerZ = moduleConfig.getDouble("center.z", 0);
        this.defaultMinRadius = moduleConfig.getInt("min-radius", 500);
        this.defaultMaxRadius = moduleConfig.getInt("max-radius", 10000);
        this.cooldownSeconds = moduleConfig.getInt("cooldown-seconds", 60);
        this.useWorldborder = moduleConfig.getBoolean("use-worldborder", true);
        this.maxAttempts = moduleConfig.getInt("max-attempts", 20);
        this.useDeluxeMenus = moduleConfig.getBoolean("deluxemenu", true);
        this.overworldName = moduleConfig.getString("worlds.overworld", "world");
        this.netherName = moduleConfig.getString("worlds.nether", "world_nether");
        this.endName = moduleConfig.getString("worlds.end", "world_the_end");

        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new RTPMessages(messagesConfig);

        this.database = plugin.getDatabaseManager();
        database.createTable("rtp_disabled_worlds",
                "world_name VARCHAR(255) PRIMARY KEY");
        loadData();

        this.gui = new RTPGui(plugin, messages, this, configManager);
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(gui, plugin));

        var rtpCmd = plugin.getCommand("rtp");
        if (rtpCmd != null) {
            rtpCmd.setExecutor(new RTPCommand(plugin, messages, this, gui, useDeluxeMenus));
        }

        plugin.getSLF4JLogger().info("RTP module enabled");
    }

    @Override
    public void disable() {
        var rtpCmd = plugin.getCommand("rtp");
        if (rtpCmd != null) {
            rtpCmd.setExecutor(null);
        }

        HandlerList.unregisterAll(gui);
        cooldowns.clear();

        plugin.getSLF4JLogger().info("RTP module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public RTPMessages getMessages() {
        return messages;
    }

    public String getOverworldName() {
        return overworldName;
    }

    public String getNetherName() {
        return netherName;
    }

    public String getEndName() {
        return endName;
    }

    public String getDisplayName(String worldName) {
        if (worldName.equalsIgnoreCase(overworldName)) return "Oberwelt";
        if (worldName.equalsIgnoreCase(netherName)) return "Nether";
        if (worldName.equalsIgnoreCase(endName)) return "End";
        return worldName;
    }

    public boolean isWorldDisabled(String worldName) {
        return disabledWorlds.contains(worldName.toLowerCase());
    }

    public void setWorldDisabled(String worldName, boolean disabled) {
        if (disabled) {
            disabledWorlds.add(worldName.toLowerCase());
        } else {
            disabledWorlds.remove(worldName.toLowerCase());
        }
        saveData();
    }

    public Set<String> getDisabledWorlds() {
        return Collections.unmodifiableSet(disabledWorlds);
    }

    public boolean isOnCooldown(UUID playerId) {
        Long expiry = cooldowns.get(playerId);
        if (expiry == null) return false;
        if (System.currentTimeMillis() > expiry) {
            cooldowns.remove(playerId);
            return false;
        }
        return true;
    }

    public int getRemainingCooldown(UUID playerId) {
        Long expiry = cooldowns.get(playerId);
        if (expiry == null) return 0;
        long remaining = (expiry - System.currentTimeMillis()) / 1000;
        return (int) Math.max(0, remaining);
    }

    public void setCooldown(UUID playerId) {
        if (cooldownSeconds > 0) {
            cooldowns.put(playerId, System.currentTimeMillis() + (cooldownSeconds * 1000L));
        }
    }

    public CompletableFuture<Location> findSafeLocationAsync(World world) {
        String worldName = world.getName();
        var moduleConfig = configManager.getConfig("modules/rtp/config.yml");
        String worldPath = "world-settings." + worldName;

        int minRadius = moduleConfig.isSet(worldPath + ".min-radius")
                ? moduleConfig.getInt(worldPath + ".min-radius") : defaultMinRadius;
        int maxRadius = moduleConfig.isSet(worldPath + ".max-radius")
                ? moduleConfig.getInt(worldPath + ".max-radius") : defaultMaxRadius;

        double worldCenterX = centerX;
        double worldCenterZ = centerZ;

        if (useWorldborder && world.getWorldBorder() != null) {
            var border = world.getWorldBorder();
            double borderSize = border.getSize() / 2.0;
            maxRadius = Math.min(maxRadius, (int) borderSize - 10);
        }

        if (maxRadius <= minRadius) {
            maxRadius = minRadius + 100;
        }

        Random random = new Random();
        return tryLocation(world, worldCenterX, worldCenterZ, minRadius, maxRadius, maxAttempts, 0, random);
    }

    private CompletableFuture<Location> tryLocation(World world, double centerX, double centerZ,
                                                    int minRadius, int maxRadius, int maxAttempts, int attempt, Random random) {
        if (attempt >= maxAttempts) {
            return CompletableFuture.completedFuture(null);
        }

        double angle = random.nextDouble() * 2 * Math.PI;
        int radius = minRadius + random.nextInt(maxRadius - minRadius);
        int x = (int) (centerX + radius * Math.cos(angle));
        int z = (int) (centerZ + radius * Math.sin(angle));
        int chunkX = x >> 4;
        int chunkZ = z >> 4;

        return world.getChunkAtAsync(chunkX, chunkZ).thenApply(chunk -> {
            int y = world.getHighestBlockYAt(x, z);
            if (y <= 0) return null;

            Location loc = new Location(world, x + 0.5, y + 1, z + 0.5);
            Block block = loc.getBlock();
            Block below = loc.clone().subtract(0, 1, 0).getBlock();

            if (block.isLiquid() || below.isLiquid()) return null;
            if (!block.getType().isAir() && !block.getType().name().contains("GRASS")
                    && !block.getType().name().contains("SNOW")) return null;
            if (below.getType().isAir()) return null;

            return loc;
        }).thenCompose(loc -> {
            if (loc != null) return CompletableFuture.completedFuture(loc);
            return tryLocation(world, centerX, centerZ, minRadius, maxRadius, maxAttempts, attempt + 1, random);
        });
    }

    private void loadData() {
        disabledWorlds.clear();
        database.query("SELECT world_name FROM rtp_disabled_worlds",
                (ResultSet rs) -> {
                    disabledWorlds.add(rs.getString("world_name").toLowerCase());
                    return null;
                });
    }

    private void saveData() {
        database.execute("DELETE FROM rtp_disabled_worlds");
        for (String world : disabledWorlds) {
            database.execute("INSERT INTO rtp_disabled_worlds (world_name) VALUES (?)", world);
        }
    }
}

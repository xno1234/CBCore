package de.cbnetwork.cbcore.modules.gamemode;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FlyManager {

    private static final String FILE_NAME = "fly-data.yml";
    private static final int DEFAULT_SPEED = 5;

    private final CBCore plugin;
    private final File dataFile;
    private final Map<UUID, Boolean> flyStates;
    private final Map<UUID, Integer> flySpeeds;

    public FlyManager(CBCore plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), FILE_NAME);
        this.flyStates = new HashMap<>();
        this.flySpeeds = new HashMap<>();
        load();
    }

    public void restorePlayer(Player player) {
        Boolean shouldFly = flyStates.get(player.getUniqueId());
        if (Boolean.TRUE.equals(shouldFly)) {
            player.setAllowFlight(true);
            player.setFlying(true);
            int speed = flySpeeds.getOrDefault(player.getUniqueId(), DEFAULT_SPEED);
            player.setFlySpeed(speedToFloat(speed));
        }
    }

    public boolean toggle(Player player) {
        boolean newState = !player.getAllowFlight();
        player.setAllowFlight(newState);
        player.setFlying(newState);
        if (newState) {
            int speed = flySpeeds.getOrDefault(player.getUniqueId(), DEFAULT_SPEED);
            player.setFlySpeed(speedToFloat(speed));
        }
        flyStates.put(player.getUniqueId(), newState);
        save();
        return newState;
    }

    public int getSpeed(Player player) {
        return flySpeeds.getOrDefault(player.getUniqueId(), DEFAULT_SPEED);
    }

    public void setSpeed(Player player, int speed) {
        flySpeeds.put(player.getUniqueId(), speed);
        player.setFlySpeed(speedToFloat(speed));
        save();
    }

    public void removePlayer(UUID uuid) {
        flyStates.remove(uuid);
        flySpeeds.remove(uuid);
    }

    public void saveAll() {
        save();
    }

    private void load() {
        if (!dataFile.exists()) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(dataFile);
        for (String key : config.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                Object value = config.get(key);
                if (value instanceof ConfigurationSection section) {
                    flyStates.put(uuid, section.getBoolean("enabled", false));
                    flySpeeds.put(uuid, section.getInt("speed", DEFAULT_SPEED));
                } else if (value instanceof Boolean b) {
                    flyStates.put(uuid, b);
                    flySpeeds.put(uuid, DEFAULT_SPEED);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private void save() {
        YamlConfiguration config = new YamlConfiguration();
        for (UUID uuid : flyStates.keySet()) {
            String path = uuid.toString();
            config.set(path + ".enabled", flyStates.get(uuid));
            config.set(path + ".speed", flySpeeds.getOrDefault(uuid, DEFAULT_SPEED));
        }
        try {
            config.save(dataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().warn("Could not save fly-data.yml", e);
        }
    }

    public static float speedToFloat(int speed) {
        return Math.max(0.01f, Math.min(1.0f, speed / 10.0f));
    }

    public static int floatToSpeed(float value) {
        return Math.max(1, Math.min(10, Math.round(value * 10)));
    }
}

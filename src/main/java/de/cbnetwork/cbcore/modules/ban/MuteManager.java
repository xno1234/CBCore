package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MuteManager {

    private final CBCore plugin;
    private final Map<UUID, MuteEntry> mutes;
    private final File dataFile;
    private FileConfiguration dataConfig;

    public MuteManager(CBCore plugin) {
        this.plugin = plugin;
        this.mutes = new HashMap<>();
        this.dataFile = new File(plugin.getDataFolder(), "mutes.yml");
        load();
    }

    public void mute(UUID uuid, String playerName, String reason, String mutedBy) {
        long createdAt = System.currentTimeMillis();
        MuteEntry entry = new MuteEntry(playerName, reason, mutedBy, createdAt);
        mutes.put(uuid, entry);
        save();
    }

    public void unmute(UUID uuid) {
        mutes.remove(uuid);
        save();
    }

    public boolean isMuted(UUID uuid) {
        return mutes.containsKey(uuid);
    }

    public MuteEntry getMute(UUID uuid) {
        return mutes.get(uuid);
    }

    public Map<UUID, MuteEntry> getActiveMutes() {
        return Map.copyOf(mutes);
    }

    public void save() {
        dataConfig = new YamlConfiguration();
        for (var entry : mutes.entrySet()) {
            MuteEntry mute = entry.getValue();
            String path = entry.getKey().toString() + ".";
            dataConfig.set(path + "name", mute.playerName());
            dataConfig.set(path + "reason", mute.reason());
            dataConfig.set(path + "mutedBy", mute.mutedBy());
            dataConfig.set(path + "createdAt", mute.createdAt());
        }
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().warn("Could not save mutes", e);
        }
    }

    public void load() {
        if (!dataFile.exists()) return;
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        for (String key : dataConfig.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                ConfigurationSection section = dataConfig.getConfigurationSection(key);
                if (section == null) continue;
                String name = section.getString("name", "Unknown");
                String reason = section.getString("reason", "Kein Grund angegeben");
                String mutedBy = section.getString("mutedBy", "Console");
                long createdAt = section.getLong("createdAt");
                MuteEntry mute = new MuteEntry(name, reason, mutedBy, createdAt);
                mutes.put(uuid, mute);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public record MuteEntry(String playerName, String reason, String mutedBy, long createdAt) {
        public String formattedCreated() {
            return Instant.ofEpochMilli(createdAt).toString().replace("T", " ").substring(0, 19);
        }
    }
}

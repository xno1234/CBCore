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

public class BanManager {

    private final CBCore plugin;
    private final Map<UUID, BanEntry> bans;
    private final File dataFile;
    private FileConfiguration dataConfig;

    public BanManager(CBCore plugin) {
        this.plugin = plugin;
        this.bans = new HashMap<>();
        this.dataFile = new File(plugin.getDataFolder(), "bans.yml");
        load();
    }

    public void ban(UUID uuid, String playerName, String reason, String bannedBy, long durationMillis) {
        long createdAt = System.currentTimeMillis();
        long expiresAt = durationMillis > 0 ? createdAt + durationMillis : -1;
        BanEntry entry = new BanEntry(playerName, reason, bannedBy, createdAt, expiresAt);
        bans.put(uuid, entry);
        save();
    }

    public void unban(UUID uuid) {
        bans.remove(uuid);
        save();
    }

    public boolean isBanned(UUID uuid) {
        BanEntry entry = bans.get(uuid);
        if (entry == null) return false;
        if (entry.isExpired()) {
            bans.remove(uuid);
            save();
            return false;
        }
        return true;
    }

    public BanEntry getBan(UUID uuid) {
        BanEntry entry = bans.get(uuid);
        if (entry != null && entry.isExpired()) {
            bans.remove(uuid);
            save();
            return null;
        }
        return entry;
    }

    public Map<UUID, BanEntry> getActiveBans() {
        Map<UUID, BanEntry> active = new HashMap<>();
        for (var entry : bans.entrySet()) {
            if (!entry.getValue().isExpired()) {
                active.put(entry.getKey(), entry.getValue());
            }
        }
        return active;
    }

    public void save() {
        dataConfig = new YamlConfiguration();
        for (var entry : bans.entrySet()) {
            BanEntry ban = entry.getValue();
            String path = entry.getKey().toString() + ".";
            dataConfig.set(path + "name", ban.playerName());
            dataConfig.set(path + "reason", ban.reason());
            dataConfig.set(path + "bannedBy", ban.bannedBy());
            dataConfig.set(path + "createdAt", ban.createdAt());
            dataConfig.set(path + "expiresAt", ban.expiresAt());
        }
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().warn("Could not save bans", e);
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
                String bannedBy = section.getString("bannedBy", "Console");
                long createdAt = section.getLong("createdAt");
                long expiresAt = section.getLong("expiresAt", -1);
                BanEntry ban = new BanEntry(name, reason, bannedBy, createdAt, expiresAt);
                if (!ban.isExpired()) {
                    bans.put(uuid, ban);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public record BanEntry(String playerName, String reason, String bannedBy, long createdAt, long expiresAt) {

        public boolean isExpired() {
            return expiresAt > 0 && System.currentTimeMillis() >= expiresAt;
        }

        public boolean isPermanent() {
            return expiresAt <= 0;
        }

        public String formattedExpires() {
            if (isPermanent()) return "Permanent";
            long remaining = expiresAt - System.currentTimeMillis();
            if (remaining <= 0) return "Abgelaufen";
            long days = remaining / 86400000;
            long hours = (remaining % 86400000) / 3600000;
            long minutes = (remaining % 3600000) / 60000;
            if (days > 0) return days + " Tag(e)";
            if (hours > 0) return hours + " Stunde(n)";
            return minutes + " Minute(n)";
        }

        public String formattedCreated() {
            return Instant.ofEpochMilli(createdAt).toString().replace("T", " ").substring(0, 19);
        }
    }
}

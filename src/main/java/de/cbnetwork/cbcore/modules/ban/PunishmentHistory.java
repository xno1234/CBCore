package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PunishmentHistory {

    private final CBCore plugin;
    private final File dataFile;
    private FileConfiguration dataConfig;

    public PunishmentHistory(CBCore plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "history.yml");
        load();
    }

    public void addEntry(UUID uuid, String type, String reason, String sender) {
        if (dataConfig == null) {
            dataConfig = new YamlConfiguration();
        }
        String path = uuid.toString() + ".";
        int next = dataConfig.getConfigurationSection(uuid.toString()) == null
                ? 0
                : dataConfig.getConfigurationSection(uuid.toString()).getKeys(false).size();

        String entryPath = path + next + ".";
        dataConfig.set(entryPath + "type", type);
        dataConfig.set(entryPath + "reason", reason);
        dataConfig.set(entryPath + "sender", sender);
        dataConfig.set(entryPath + "date", Instant.now().toString().replace("T", " ").substring(0, 19));
        save();
    }

    public List<HistoryEntry> getHistory(UUID uuid) {
        List<HistoryEntry> entries = new ArrayList<>();
        if (dataConfig == null) return entries;

        ConfigurationSection section = dataConfig.getConfigurationSection(uuid.toString());
        if (section == null) return entries;

        for (String key : section.getKeys(false)) {
            String path = uuid.toString() + "." + key + ".";
            String type = dataConfig.getString(path + "type", "Unknown");
            String reason = dataConfig.getString(path + "reason", "Kein Grund");
            String sender = dataConfig.getString(path + "sender", "Console");
            String date = dataConfig.getString(path + "date", "Unbekannt");
            entries.add(new HistoryEntry(type, reason, sender, date));
        }
        return entries;
    }

    public void save() {
        if (dataConfig == null) return;
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().warn("Could not save punishment history", e);
        }
    }

    public void load() {
        if (!dataFile.exists()) return;
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
    }

    public record HistoryEntry(String type, String reason, String sender, String date) {
    }
}

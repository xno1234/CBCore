package de.cbnetwork.cbcore.modules.economy;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EconomyManager {

    private static final double START_BALANCE = 0.0;

    private final CBCore plugin;
    private final Map<UUID, Double> balances;
    private final File dataFile;
    private FileConfiguration dataConfig;

    public EconomyManager(CBCore plugin) {
        this.plugin = plugin;
        this.balances = new HashMap<>();
        this.dataFile = new File(plugin.getDataFolder(), "economy.yml");
        load();
    }

    public double getBalance(UUID uuid) {
        return balances.getOrDefault(uuid, START_BALANCE);
    }

    public void setBalance(UUID uuid, double amount) {
        balances.put(uuid, Math.max(0, amount));
    }

    public boolean hasEnough(UUID uuid, double amount) {
        return getBalance(uuid) >= amount;
    }

    public boolean deposit(UUID uuid, double amount) {
        if (amount < 0) return false;
        balances.merge(uuid, amount, Double::sum);
        return true;
    }

    public boolean withdraw(UUID uuid, double amount) {
        if (amount < 0) return false;
        double current = getBalance(uuid);
        if (current < amount) return false;
        balances.put(uuid, current - amount);
        return true;
    }

    public boolean transfer(UUID from, UUID to, double amount) {
        if (amount < 0) return false;
        if (!withdraw(from, amount)) return false;
        deposit(to, amount);
        return true;
    }

    public void save() {
        dataConfig = new YamlConfiguration();
        for (var entry : balances.entrySet()) {
            dataConfig.set(entry.getKey().toString(), entry.getValue());
        }
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().warn("Could not save economy data", e);
        }
    }

    public void load() {
        if (!dataFile.exists()) {
            return;
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        for (String key : dataConfig.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                balances.put(uuid, dataConfig.getDouble(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }
}

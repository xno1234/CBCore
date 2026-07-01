package de.cbnetwork.cbcore.modules.juwelen;

import de.cbnetwork.cbcore.database.DatabaseManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class JuwelenManager {

    private static final String TABLE = "juwelen";

    private final DatabaseManager db;
    private final Map<UUID, Double> cache = new HashMap<>();

    public JuwelenManager(DatabaseManager db) {
        this.db = db;
    }

    public void initTable() {
        db.createTable(TABLE, "uuid VARCHAR(36) PRIMARY KEY, balance DOUBLE NOT NULL DEFAULT 0");
    }

    public double getBalance(UUID uuid) {
        return cache.computeIfAbsent(uuid, u -> {
            Double val = db.queryFirst(
                    "SELECT balance FROM " + TABLE + " WHERE uuid = ?",
                    rs -> rs.getDouble("balance"),
                    u.toString()
            );
            return val != null ? val : 0.0;
        });
    }

    public void setBalance(UUID uuid, double amount) {
        cache.put(uuid, amount);
        String sql = "INSERT INTO " + TABLE + " (uuid, balance) VALUES (?, ?) "
                + "ON CONFLICT(uuid) DO UPDATE SET balance = ?";
        db.update(sql, uuid.toString(), amount, amount);
    }

    public boolean hasEnough(UUID uuid, double amount) {
        return getBalance(uuid) >= amount;
    }

    public double deposit(UUID uuid, double amount) {
        double current = getBalance(uuid);
        double updated = current + amount;
        setBalance(uuid, updated);
        return updated;
    }

    public boolean withdraw(UUID uuid, double amount) {
        double current = getBalance(uuid);
        if (current < amount) return false;
        setBalance(uuid, current - amount);
        return true;
    }
}

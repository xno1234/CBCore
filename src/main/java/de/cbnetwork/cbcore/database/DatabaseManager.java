package de.cbnetwork.cbcore.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import de.cbnetwork.cbcore.CBCore;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.function.Consumer;

public class DatabaseManager implements AutoCloseable {

    private static final String SQLITE_CREATE = "CREATE TABLE IF NOT EXISTS `%s` (%s)";
    private static final String MYSQL_CREATE = "CREATE TABLE IF NOT EXISTS `%s` (%s) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

    private HikariDataSource dataSource;
    private boolean mysql;

    public DatabaseManager(CBCore plugin, FileConfiguration config) {
        String type = config.getString("database.type", "sqlite");
        this.mysql = type.equalsIgnoreCase("mysql");

        HikariConfig hikariConfig = new HikariConfig();

        if (mysql) {
            String host = config.getString("database.mysql.host", "localhost");
            int port = config.getInt("database.mysql.port", 3306);
            String database = config.getString("database.mysql.database", "cbcore");
            String username = config.getString("database.mysql.username", "root");
            String password = config.getString("database.mysql.password", "");
            int poolSize = config.getInt("database.mysql.pool-size", 10);

            hikariConfig.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database
                    + "?useSSL=false&allowPublicKeyRetrieval=true");
            hikariConfig.setUsername(username);
            hikariConfig.setPassword(password);
            hikariConfig.setMaximumPoolSize(poolSize);
            hikariConfig.setDriverClassName("com.mysql.cj.jdbc.Driver");
        } else {
            String fileName = config.getString("database.sqlite.file", "database.db");
            File dbFile = new File(plugin.getDataFolder(), fileName);
            plugin.getDataFolder().mkdirs();

            hikariConfig.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
            hikariConfig.setDriverClassName("org.sqlite.JDBC");
            hikariConfig.setMaximumPoolSize(1);
        }

        hikariConfig.setConnectionTimeout(5000);
        hikariConfig.setIdleTimeout(30000);
        hikariConfig.setMaxLifetime(60000);
        hikariConfig.setPoolName("cbcore-hikari");

        this.dataSource = new HikariDataSource(hikariConfig);
    }

    public boolean isMysql() {
        return mysql;
    }

    public void createTable(String name, String columns) {
        String sql = String.format(mysql ? MYSQL_CREATE : SQLITE_CREATE, name, columns);
        execute(sql);
    }

    public void execute(String sql, Object... args) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = prepare(conn, sql, args)) {
            stmt.execute();
        } catch (SQLException e) {
            throw new RuntimeException("Database execute failed: " + sql, e);
        }
    }

    public int update(String sql, Object... args) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = prepare(conn, sql, args)) {
            return stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Database update failed: " + sql, e);
        }
    }

    public <T> T queryFirst(String sql, RowMapper<T> mapper, Object... args) {
        List<T> results = query(sql, mapper, args);
        return results.isEmpty() ? null : results.get(0);
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... args) {
        List<T> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = prepare(conn, sql, args);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                results.add(mapper.map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database query failed: " + sql, e);
        }
        return results;
    }

    public void transaction(Consumer<Connection> callback) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                callback.accept(conn);
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database transaction failed", e);
        }
    }

    private PreparedStatement prepare(Connection conn, String sql, Object... args) throws SQLException {
        PreparedStatement stmt = conn.prepareStatement(sql);
        for (int i = 0; i < args.length; i++) {
            stmt.setObject(i + 1, args[i]);
        }
        return stmt;
    }

    @Override
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }
}

package com.example.landclaim.storage;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.config.ConfigManager;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class StorageManager {

    private final ClaimPlugin plugin;
    private HikariDataSource dataSource;

    public StorageManager(ClaimPlugin plugin) {
        this.plugin = plugin;
        connect();
    }

    /** (Re)builds the connection pool from whatever storage.* config currently says. Called on setup and on /waradmin reload if storage settings changed. */
    public void connect() {
        if (dataSource != null && !dataSource.isClosed()) dataSource.close();

        ConfigManager config = plugin.getConfigManager();
        HikariConfig hikari = new HikariConfig();

        if (config.getStorageType().equalsIgnoreCase("mysql")) {
            String jdbcUrl = "jdbc:mysql://" + config.getMysqlHost() + ":" + config.getMysqlPort()
                    + "/" + config.getMysqlDatabase() + "?useSSL=" + config.getMysqlUseSSL();
            hikari.setJdbcUrl(jdbcUrl);
            hikari.setUsername(config.getMysqlUsername());
            hikari.setPassword(config.getMysqlPassword());
            hikari.setMaximumPoolSize(config.getMysqlPoolSize());
        } else {
            File dbFile = new File(plugin.getDataFolder(), "data.db");
            hikari.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
            hikari.setMaximumPoolSize(1); // SQLite is single-writer; keep the pool small
        }

        this.dataSource = new HikariDataSource(hikari);
        runMigrations();
    }

    private void runMigrations() {
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS claims (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    world VARCHAR(64) NOT NULL,
                    min_x INTEGER NOT NULL, min_z INTEGER NOT NULL,
                    max_x INTEGER NOT NULL, max_z INTEGER NOT NULL,
                    owner_player CHAR(36),
                    owner_team CHAR(36)
                )""");
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS claim_trust (
                    claim_id INTEGER NOT NULL,
                    player CHAR(36) NOT NULL,
                    trust_level VARCHAR(16) NOT NULL,
                    PRIMARY KEY (claim_id, player)
                )""");
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS teams (
                    id CHAR(36) PRIMARY KEY,
                    name VARCHAR(32) NOT NULL,
                    leader CHAR(36) NOT NULL
                )""");
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS team_members (
                    team_id CHAR(36) NOT NULL,
                    player CHAR(36) NOT NULL,
                    PRIMARY KEY (team_id, player)
                )""");
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to run storage migrations: " + e.getMessage());
        }
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public void shutdown() {
        if (dataSource != null) dataSource.close();
    }
}

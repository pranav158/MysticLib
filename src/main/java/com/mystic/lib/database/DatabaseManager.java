package com.mystic.lib.database;

import com.mystic.lib.MysticLib;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;

/**
 * Shared database connection pool manager for all Mystic plugins.
 * 
 * Uses HikariCP for high-performance connection pooling.
 * Plugins access this through MysticLib.getInstance().getDatabaseManager()
 */
public class DatabaseManager {

    private final MysticLib lib;
    private HikariDataSource dataSource;
    private boolean connected = false;

    public DatabaseManager(@NotNull MysticLib lib) {
        this.lib = lib;
    }

    /**
     * Initializes the database connection pool.
     * 
     * @return true if connection was successful
     */
    public boolean initialize() {
        String host = lib.getConfig().getString("database.host", "localhost");
        int port = lib.getConfig().getInt("database.port", 3306);
        String database = lib.getConfig().getString("database.database", "mystic");
        String username = lib.getConfig().getString("database.username", "root");
        String password = lib.getConfig().getString("database.password", "");
        int poolSize = lib.getConfig().getInt("database.pool-size", 10);
        int maxLifetime = lib.getConfig().getInt("database.max-lifetime", 1800000);
        int connectionTimeout = lib.getConfig().getInt("database.connection-timeout", 30000);
        boolean useSSL = lib.getConfig().getBoolean("database.use-ssl", false);

        try {
            HikariConfig config = new HikariConfig();

            // Build JDBC URL
            String jdbcUrl = String.format(
                    "jdbc:mysql://%s:%d/%s?useSSL=%s&autoReconnect=true&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8",
                    host, port, database, useSSL);

            config.setJdbcUrl(jdbcUrl);
            config.setUsername(username);
            config.setPassword(password);

            // Pool settings
            config.setMaximumPoolSize(poolSize);
            config.setMaxLifetime(maxLifetime);
            config.setConnectionTimeout(connectionTimeout);
            config.setMinimumIdle(2);
            config.setIdleTimeout(600000);

            // Connection test query
            config.setConnectionTestQuery("SELECT 1");

            // Pool name
            config.setPoolName("MysticLib-HikariPool");

            // Additional MySQL properties for performance
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            config.addDataSourceProperty("useServerPrepStmts", "true");
            config.addDataSourceProperty("useLocalSessionState", "true");
            config.addDataSourceProperty("rewriteBatchedStatements", "true");
            config.addDataSourceProperty("cacheResultSetMetadata", "true");
            config.addDataSourceProperty("cacheServerConfiguration", "true");
            config.addDataSourceProperty("elideSetAutoCommits", "true");
            config.addDataSourceProperty("maintainTimeStats", "false");

            dataSource = new HikariDataSource(config);
            connected = true;

            return true;
        } catch (Exception e) {
            lib.getMysticLogger().error("Failed to initialize database connection!", e);
            connected = false;
            return false;
        }
    }

    /**
     * Gets a connection from the pool.
     * 
     * @return A database connection
     * @throws SQLException if unable to get connection
     */
    @NotNull
    public Connection getConnection() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            throw new SQLException("Database connection pool is not initialized!");
        }
        return dataSource.getConnection();
    }

    /**
     * Executes a database operation asynchronously.
     * 
     * @param operation The operation to execute
     * @return CompletableFuture that completes when done
     */
    public CompletableFuture<Void> executeAsync(@NotNull DatabaseOperation operation) {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = getConnection()) {
                operation.execute(conn);
            } catch (SQLException e) {
                lib.getMysticLogger().error("Database operation failed!", e);
            }
        });
    }

    /**
     * Executes a database query asynchronously.
     * 
     * @param query The query to execute
     * @param <T>   The return type
     * @return CompletableFuture with the result
     */
    public <T> CompletableFuture<T> queryAsync(@NotNull DatabaseQuery<T> query) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = getConnection()) {
                return query.execute(conn);
            } catch (SQLException e) {
                lib.getMysticLogger().error("Database query failed!", e);
                return null;
            }
        });
    }

    /**
     * Checks if the database is connected.
     * 
     * @return true if connected
     */
    public boolean isConnected() {
        return connected && dataSource != null && !dataSource.isClosed();
    }

    /**
     * Closes the database connection pool.
     */
    public void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            connected = false;
            lib.getMysticLogger().info("Database connection pool closed");
        }
    }

    /**
     * Gets the HikariDataSource for advanced usage.
     */
    public HikariDataSource getDataSource() {
        return dataSource;
    }

    /**
     * Functional interface for database operations (no return value).
     */
    @FunctionalInterface
    public interface DatabaseOperation {
        void execute(Connection connection) throws SQLException;
    }

    /**
     * Functional interface for database queries (with return value).
     */
    @FunctionalInterface
    public interface DatabaseQuery<T> {
        T execute(Connection connection) throws SQLException;
    }
}

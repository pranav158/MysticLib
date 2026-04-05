package com.mystic.lib.database;

import com.mystic.lib.MysticLib;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Shared database connection pool manager for all Mystic plugins.
 * 
 * Uses HikariCP for high-performance connection pooling.
 * Plugins access this through MysticLib.getInstance().getDatabaseManager()
 */
public class DatabaseManager {

    private final MysticLib lib;
    private HikariDataSource dataSource;
    // CRIT-3: Dedicated executor for async DB operations instead of ForkJoinPool.commonPool()
    private ExecutorService asyncExecutor;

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

        // MED-8: Validate config values to prevent JDBC URL injection
        if (!host.matches("[a-zA-Z0-9._\\-]+")) {
            lib.getMysticLogger().error("Invalid database host configuration: " + host);
            return false;
        }
        if (!database.matches("[a-zA-Z0-9_]+")) {
            lib.getMysticLogger().error("Invalid database name configuration: " + database);
            return false;
        }

        try {
            HikariConfig config = new HikariConfig();

            // MED-9: Removed autoReconnect=true (deprecated, HikariCP handles reconnection)
            String jdbcUrl = String.format(
                    "jdbc:mysql://%s:%d/%s?useSSL=%s&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8",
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

            // HIGH-1: Leak detection threshold - logs warning for connections held > 15s
            config.setLeakDetectionThreshold(15000);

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

            // CRIT-3: Dedicated thread pool with bounded queue + backpressure
            int executorSize = Math.max(2, poolSize / 2);
            asyncExecutor = new ThreadPoolExecutor(
                    executorSize, executorSize,
                    60L, TimeUnit.SECONDS,
                    new LinkedBlockingQueue<>(10000),
                    r -> {
                        Thread t = new Thread(r, "MysticDB-Async");
                        t.setDaemon(true);
                        return t;
                    },
                    new ThreadPoolExecutor.CallerRunsPolicy()
            );

            return true;
        } catch (Exception e) {
            lib.getMysticLogger().error("Failed to initialize database connection!", e);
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
     * Executes a database operation asynchronously using the dedicated executor.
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
        }, asyncExecutor);
    }

    /**
     * Executes a database query asynchronously using the dedicated executor.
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
        }, asyncExecutor);
    }

    /**
     * Checks if the database is connected.
     * MED-10: Relies solely on dataSource state instead of redundant boolean.
     * 
     * @return true if connected
     */
    public boolean isConnected() {
        return dataSource != null && !dataSource.isClosed();
    }

    /**
     * Gets the dedicated async executor for database operations.
     * Dependent plugins should use this instead of ForkJoinPool.commonPool().
     * 
     * @return The async executor
     */
    @NotNull
    public ExecutorService getAsyncExecutor() {
        return asyncExecutor;
    }

    /**
     * Closes the async executor and database connection pool.
     */
    public void shutdown() {
        // Shutdown executor first, allowing pending tasks to complete
        if (asyncExecutor != null && !asyncExecutor.isShutdown()) {
            asyncExecutor.shutdown();
            try {
                if (!asyncExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                    asyncExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                asyncExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        // Then close the connection pool
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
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

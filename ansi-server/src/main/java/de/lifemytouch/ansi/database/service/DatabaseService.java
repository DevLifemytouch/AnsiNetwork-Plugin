package de.lifemytouch.ansi.database.service;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import de.lifemytouch.ansi.database.config.DatabaseConfig;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public class DatabaseService implements AutoCloseable {

    private final JavaPlugin javaPlugin;
    private final HikariDataSource dataSource;
    private final ThreadPoolExecutor databaseExecutor;

    public DatabaseService(JavaPlugin javaPlugin, DatabaseConfig databaseConfig) {
        this.javaPlugin = javaPlugin;

        try {
            Class.forName("org.mariadb.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("MariaDB JDBC-Treiber fehlt im Plugin-JAR!", e);
        }

        HikariConfig hikariConfig = new HikariConfig();

        hikariConfig.setJdbcUrl(
                "jdbc:mariadb://"
                        + databaseConfig.getHost()
                        + ":"
                        + databaseConfig.getPort()
                        + "/"
                        + databaseConfig.getDatabase()
                        + "?sslMode=disable"
        );


        hikariConfig.setUsername(databaseConfig.getUsername());
        hikariConfig.setPassword(databaseConfig.getPassword());

        hikariConfig.setPoolName("AnsiDatabasePool");

        hikariConfig.setMaximumPoolSize(10);
        hikariConfig.setMinimumIdle(0);

        hikariConfig.setConnectionTimeout(5000);
        hikariConfig.setInitializationFailTimeout(-1);
        hikariConfig.setIdleTimeout(600000);
        hikariConfig.setMaxLifetime(1800000);

        hikariConfig.setLeakDetectionThreshold(10000);

        try {
            this.dataSource = new HikariDataSource(hikariConfig);
        } catch (RuntimeException exception) {
            throw new IllegalStateException(
                    "Der MariaDB-Verbindungspool konnte nicht initialisiert werden. Prüfe database.yml.",
                    exception
            );
        }

        AtomicInteger threadNumber = new AtomicInteger();
        ThreadFactory threadFactory = task -> {
            Thread thread = new Thread(task, "ansi-database-" + threadNumber.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
        this.databaseExecutor = new ThreadPoolExecutor(
                4,
                4,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(256),
                threadFactory,
                new ThreadPoolExecutor.AbortPolicy()
        );
    }

    public <T> CompletableFuture<T> executeAsync(Supplier<T> operation) {
        try {
            return CompletableFuture.supplyAsync(operation, databaseExecutor);
        } catch (RejectedExecutionException exception) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Datenbank-Executor ist geschlossen oder ausgelastet.", exception)
            );
        }
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void close() {
        databaseExecutor.shutdown();
        try {
            if (!databaseExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                databaseExecutor.shutdownNow();
            }
        } catch (InterruptedException exception) {
            databaseExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        if (!dataSource.isClosed()) {
            dataSource.close();
            javaPlugin.getLogger().info("MariaDB-Verbindungspool geschlossen.");
        }
    }
}

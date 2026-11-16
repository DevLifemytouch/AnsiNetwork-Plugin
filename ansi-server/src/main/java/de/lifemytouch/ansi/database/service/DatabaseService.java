package de.lifemytouch.ansi.database.service;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import de.lifemytouch.ansi.database.config.DatabaseConfig;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseService implements AutoCloseable {

    private final JavaPlugin javaPlugin;
    private final HikariDataSource dataSource;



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
                        + "?allowPublicKeyRetrieval=true"
        );

        hikariConfig.setUsername(databaseConfig.getUsername());
        hikariConfig.setPassword(databaseConfig.getPassword());

        hikariConfig.setPoolName("AnsiDatabasePool");

        hikariConfig.setMaximumPoolSize(10);
        hikariConfig.setMinimumIdle(2);

        hikariConfig.setConnectionTimeout(5000);
        hikariConfig.setIdleTimeout(600000);
        hikariConfig.setMaxLifetime(1800000);

        hikariConfig.setLeakDetectionThreshold(10000);

        this.dataSource = new HikariDataSource(hikariConfig);
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void close() {
        if(dataSource.isClosed()) return;

        dataSource.close();
        javaPlugin.getLogger().info("MariaDB-Connection geschlossen.");
    }
}

package de.lifemytouch.ansi.database.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;

public class DatabaseConfig {

    private final String host;
    private final int port;
    private final String database;
    private final String username;
    private final String password;

    public DatabaseConfig(JavaPlugin javaPlugin) {
        File file = new File(javaPlugin.getDataFolder(), "database.yml");

        if(!file.exists()) {
            try {
                javaPlugin.saveResource("database.yml", false);
            } catch (IllegalArgumentException exception) {
                throw new IllegalStateException("Die eingebettete database.yml fehlt im Plugin-JAR.", exception);
            }
        }

        YamlConfiguration yamlConfiguration = new YamlConfiguration();
        try {
            yamlConfiguration.load(file);
        } catch (IOException | InvalidConfigurationException exception) {
            throw new IllegalStateException("database.yml ist nicht lesbar oder enthält ungültiges YAML.");
        }

        DatabaseConfig validated = from(yamlConfiguration);
        this.host = validated.host;
        this.port = validated.port;
        this.database = validated.database;
        this.username = validated.username;
        this.password = validated.password;

        javaPlugin.getLogger().info("Datenbankkonfiguration geladen.");
    }

    static DatabaseConfig from(YamlConfiguration yamlConfiguration) {
        String host = requiredString(yamlConfiguration, "host");
        if (host.chars().anyMatch(Character::isWhitespace) || host.contains("/") || host.contains("?")) {
            throw new IllegalArgumentException("database.host enthält einen ungültigen Hostnamen.");
        }

        if (!yamlConfiguration.isInt("port")) {
            throw new IllegalArgumentException("database.port muss eine Zahl zwischen 1 und 65535 sein.");
        }
        int port = yamlConfiguration.getInt("port");
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("database.port muss eine Zahl zwischen 1 und 65535 sein.");
        }

        String database = requiredString(yamlConfiguration, "database");
        if (!database.matches("[A-Za-z0-9_$-]+")) {
            throw new IllegalArgumentException("database.database enthält einen ungültigen Datenbanknamen.");
        }

        String username = requiredString(yamlConfiguration, "username");
        String password = yamlConfiguration.getString("password");
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("database.password muss in database.yml gesetzt werden.");
        }

        return new DatabaseConfig(host, port, database, username, password);
    }

    private static String requiredString(YamlConfiguration yamlConfiguration, String key) {
        String value = yamlConfiguration.getString(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("database." + key + " muss in database.yml gesetzt werden.");
        }
        return value.trim();
    }

    private DatabaseConfig(String host, int port, String database, String username, String password) {
        this.host = host;
        this.port = port;
        this.database = database;
        this.username = username;
        this.password = password;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getDatabase() {
        return database;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}

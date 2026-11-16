package de.lifemytouch.ansi.admin.permission.repository;

import de.lifemytouch.ansi.database.service.DatabaseService;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PermissionRepository implements IPermissionRepository {

    private final JavaPlugin javaPlugin;
    private final DatabaseService databaseService;

    public PermissionRepository(JavaPlugin javaPlugin, DatabaseService databaseService) {
        this.javaPlugin = javaPlugin;
        this.databaseService = databaseService;
        createTables();
    }

    private void createTables() {
        String ranksSql = """
                CREATE TABLE IF NOT EXISTS ansi_ranks (
                    rank_name VARCHAR(32) PRIMARY KEY,
                    permissions TEXT
                )
               """;
        String playerRanksSql = """
                CREATE TABLE IF NOT EXISTS ansi_player_ranks (
                    uuid VARCHAR(36) PRIMARY KEY,
                    rank_name VARCHAR(32) NOT NULL,
                    FOREIGN KEY (rank_name) REFERENCES ansi_ranks(rank_name)
                )
               """;

        try (Connection connection = databaseService.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(ranksSql);
            statement.execute(playerRanksSql);
        } catch (SQLException exception) {
            javaPlugin.getLogger().severe("Konnte Permission-Tabellen nicht erstellen: " + exception.getMessage());
        }
    }

    @Override
    public void setPlayerRank(UUID uuid, String rank) {
        String sql = "INSERT INTO ansi_player_ranks (uuid, rank_name) VALUES (?, ?) ON DUPLICATE KEY UPDATE rank_name = ?";
        try (Connection connection = databaseService.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            statement.setString(2, rank);
            statement.setString(3, rank);
            statement.executeUpdate();
        } catch (SQLException exception) {
            javaPlugin.getLogger().severe("Konnte Spieler-Rang nicht setzen: " + exception.getMessage());
        }
    }

    @Override
    public String getPlayerRank(UUID uuid) {
        String sql = "SELECT rank_name FROM ansi_player_ranks WHERE uuid = ?";
        try (Connection connection = databaseService.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getString("rank_name");
                }
            }
        } catch (SQLException exception) {
            javaPlugin.getLogger().severe("Konnte Spieler-Rang nicht abrufen: " + exception.getMessage());
        }
        return "DEFAULT";
    }

    @Override
    public void createRank(String rankName) {
        String sql = "INSERT IGNORE INTO ansi_ranks (rank_name, permissions) VALUES (?, '')";
        try (Connection connection = databaseService.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, rankName);
            statement.executeUpdate();
        } catch (SQLException exception) {
            javaPlugin.getLogger().severe("Konnte Rang nicht erstellen: " + exception.getMessage());
        }
    }

    @Override
    public void deleteRank(String rankName) {
        String sql = "DELETE FROM ansi_ranks WHERE rank_name = ?";
        try (Connection connection = databaseService.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, rankName);
            statement.executeUpdate();
        } catch (SQLException exception) {
            javaPlugin.getLogger().severe("Konnte Rang nicht löschen: " + exception.getMessage());
        }
    }

    @Override
    public List<String> getRankPermissions(String rankName) {
        String sql = "SELECT permissions FROM ansi_ranks WHERE rank_name = ?";
        try (Connection connection = databaseService.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, rankName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    String perms = resultSet.getString("permissions");
                    if (perms == null || perms.isEmpty()) return new ArrayList<>();
                    return new ArrayList<>(List.of(perms.split(",")));
                }
            }
        } catch (SQLException exception) {
            javaPlugin.getLogger().severe("Konnte Rang-Permissions nicht abrufen: " + exception.getMessage());
        }
        return new ArrayList<>();
    }

    @Override
    public void addPermissionToRank(String rankName, String permission) {
        List<String> perms = getRankPermissions(rankName);
        if (!perms.contains(permission)) {
            perms.add(permission);
            updateRankPermissions(rankName, perms);
        }
    }

    @Override
    public void removePermissionFromRank(String rankName, String permission) {
        List<String> perms = getRankPermissions(rankName);
        if (perms.remove(permission)) {
            updateRankPermissions(rankName, perms);
        }
    }

    private void updateRankPermissions(String rankName, List<String> perms) {
        String sql = "UPDATE ansi_ranks SET permissions = ? WHERE rank_name = ?";
        try (Connection connection = databaseService.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, String.join(",", perms));
            statement.setString(2, rankName);
            statement.executeUpdate();
        } catch (SQLException exception) {
            javaPlugin.getLogger().severe("Konnte Rang-Permissions nicht aktualisieren: " + exception.getMessage());
        }
    }

    @Override
    public List<String> getAllRanks() {
        String sql = "SELECT rank_name FROM ansi_ranks";
        List<String> ranks = new ArrayList<>();
        try (Connection connection = databaseService.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            while (resultSet.next()) {
                ranks.add(resultSet.getString("rank_name"));
            }
        } catch (SQLException exception) {
            javaPlugin.getLogger().severe("Konnte Ränge nicht abrufen: " + exception.getMessage());
        }
        return ranks;
    }
}
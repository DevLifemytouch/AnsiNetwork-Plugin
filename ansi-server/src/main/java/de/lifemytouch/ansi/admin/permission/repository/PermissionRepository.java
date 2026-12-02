package de.lifemytouch.ansi.admin.permission.repository;

import de.lifemytouch.ansi.database.service.DatabaseService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PermissionRepository implements IPermissionRepository {

    private final DatabaseService databaseService;

    public PermissionRepository(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }

    @Override
    public CompletableFuture<Void> setPlayerRank(UUID uuid, String rank) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         INSERT INTO ansi_player_ranks (uuid, rank_name)
                         VALUES (?, ?)
                         ON DUPLICATE KEY UPDATE rank_name = VALUES(rank_name)
                         """)) {
                statement.setString(1, uuid.toString());
                statement.setString(2, rank);
                statement.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public CompletableFuture<String> getPlayerRank(UUID uuid) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT rank_name FROM ansi_player_ranks WHERE uuid = ?")) {
                statement.setString(1, uuid.toString());
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? resultSet.getString("rank_name") : "DEFAULT";
                }
            }
        });
    }

    @Override
    public CompletableFuture<Void> createRank(String rankName) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "INSERT IGNORE INTO ansi_ranks (rank_name, permissions) VALUES (?, '')")) {
                statement.setString(1, rankName);
                statement.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public CompletableFuture<Void> deleteRank(String rankName) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM ansi_ranks WHERE rank_name = ?")) {
                statement.setString(1, rankName);
                statement.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public CompletableFuture<List<String>> getRankPermissions(String rankName) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT permissions FROM ansi_ranks WHERE rank_name = ?")) {
                statement.setString(1, rankName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) return List.of();
                    String permissions = resultSet.getString("permissions");
                    if (permissions == null || permissions.isEmpty()) return List.of();
                    return List.of(permissions.split(","));
                }
            }
        });
    }

    @Override
    public CompletableFuture<Void> addPermissionToRank(String rankName, String permission) {
        return updateRankPermission(rankName, permission, true);
    }

    @Override
    public CompletableFuture<Void> removePermissionFromRank(String rankName, String permission) {
        return updateRankPermission(rankName, permission, false);
    }

    private CompletableFuture<Void> updateRankPermission(String rankName, String permission, boolean add) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection()) {
                connection.setAutoCommit(false);
                try {
                    List<String> permissions;
                    try (PreparedStatement select = connection.prepareStatement(
                            "SELECT permissions FROM ansi_ranks WHERE rank_name = ? FOR UPDATE")) {
                        select.setString(1, rankName);
                        try (ResultSet resultSet = select.executeQuery()) {
                            if (!resultSet.next()) throw new IllegalArgumentException("Rang existiert nicht.");
                            String stored = resultSet.getString("permissions");
                            permissions = stored == null || stored.isEmpty()
                                    ? new ArrayList<>()
                                    : new ArrayList<>(List.of(stored.split(",")));
                        }
                    }

                    if (add && !permissions.contains(permission)) permissions.add(permission);
                    if (!add) permissions.remove(permission);

                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE ansi_ranks SET permissions = ? WHERE rank_name = ?")) {
                        update.setString(1, String.join(",", permissions));
                        update.setString(2, rankName);
                        update.executeUpdate();
                    }
                    connection.commit();
                    return null;
                } catch (SQLException | RuntimeException exception) {
                    connection.rollback();
                    throw exception;
                } finally {
                    connection.setAutoCommit(true);
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<String>> getAllRanks() {
        return executeSql(() -> {
            List<String> ranks = new ArrayList<>();
            try (Connection connection = databaseService.getConnection();
                 Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery("SELECT rank_name FROM ansi_ranks")) {
                while (resultSet.next()) ranks.add(resultSet.getString("rank_name"));
            }
            return List.copyOf(ranks);
        });
    }

    private <T> CompletableFuture<T> executeSql(SqlOperation<T> operation) {
        return databaseService.executeAsync(() -> {
            try {
                return operation.execute();
            } catch (SQLException exception) {
                throw new IllegalStateException("Permission-Datenbankoperation fehlgeschlagen.", exception);
            }
        });
    }

    @FunctionalInterface
    private interface SqlOperation<T> {
        T execute() throws SQLException;
    }
}
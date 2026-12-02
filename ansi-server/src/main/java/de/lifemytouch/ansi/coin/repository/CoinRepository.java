package de.lifemytouch.ansi.coin.repository;

import de.lifemytouch.ansi.database.service.DatabaseService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class CoinRepository implements ICoinRepository {

    private final DatabaseService databaseService;

    public CoinRepository(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }

    @Override
    public CompletableFuture<Long> getCoins(UUID uuid) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT coins FROM player_coins WHERE uuid = ?")) {
                statement.setString(1, uuid.toString());
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? resultSet.getLong("coins") : 0L;
                }
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> setCoins(UUID uuid, long amount) {
        if (amount < 0) return CompletableFuture.failedFuture(new IllegalArgumentException("Coin-Betrag darf nicht negativ sein."));
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "UPDATE player_coins SET coins = ? WHERE uuid = ?")) {
                statement.setLong(1, amount);
                statement.setString(2, uuid.toString());
                if (statement.executeUpdate() == 1) return true;
                try (PreparedStatement exists = connection.prepareStatement(
                        "SELECT 1 FROM player_coins WHERE uuid = ?")) {
                    exists.setString(1, uuid.toString());
                    try (ResultSet resultSet = exists.executeQuery()) {
                        return resultSet.next();
                    }
                }
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> addCoins(UUID uuid, long amount) {
        if (amount <= 0) return CompletableFuture.failedFuture(new IllegalArgumentException("Coin-Betrag muss positiv sein."));
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "UPDATE player_coins SET coins = coins + ? WHERE uuid = ? AND coins <= ?")) {
                statement.setLong(1, amount);
                statement.setString(2, uuid.toString());
                statement.setLong(3, Long.MAX_VALUE - amount);
                return statement.executeUpdate() == 1;
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> removeCoins(UUID uuid, long amount) {
        if (amount <= 0) return CompletableFuture.failedFuture(new IllegalArgumentException("Coin-Betrag muss positiv sein."));
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "UPDATE player_coins SET coins = coins - ? WHERE uuid = ? AND coins >= ?")) {
                statement.setLong(1, amount);
                statement.setString(2, uuid.toString());
                statement.setLong(3, amount);
                return statement.executeUpdate() == 1;
            }
        });
    }

    @Override
    public CompletableFuture<TransferResult> transferCoins(UUID transferId, UUID senderUuid, String senderName,
                                                            UUID recipientUuid, String recipientName, long amount) {
        if (transferId == null || senderUuid == null || recipientUuid == null || senderName == null
                || recipientName == null || amount <= 0 || senderUuid.equals(recipientUuid)) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Transferbetrag oder Empfänger ist ungültig."));
        }

        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection()) {
                connection.setAutoCommit(false);
                try {
                    try (PreparedStatement transfer = connection.prepareStatement("""
                            INSERT IGNORE INTO ansi_coin_transfers
                                (transfer_id, sender_uuid, recipient_uuid, amount)
                            VALUES (?, ?, ?, ?)
                            """)) {
                        transfer.setString(1, transferId.toString());
                        transfer.setString(2, senderUuid.toString());
                        transfer.setString(3, recipientUuid.toString());
                        transfer.setLong(4, amount);
                        if (transfer.executeUpdate() == 0) {
                            connection.rollback();
                            return TransferResult.ALREADY_PROCESSED;
                        }
                    }

                    upsertPlayer(connection, senderUuid, senderName);
                    upsertPlayer(connection, recipientUuid, recipientName);

                    try (PreparedStatement debit = connection.prepareStatement(
                            "UPDATE player_coins SET coins = coins - ? WHERE uuid = ? AND coins >= ?")) {
                        debit.setLong(1, amount);
                        debit.setString(2, senderUuid.toString());
                        debit.setLong(3, amount);
                        if (debit.executeUpdate() != 1) {
                            connection.rollback();
                            return TransferResult.INSUFFICIENT_FUNDS;
                        }
                    }

                    try (PreparedStatement credit = connection.prepareStatement(
                            "UPDATE player_coins SET coins = coins + ? WHERE uuid = ? AND coins <= ?")) {
                        credit.setLong(1, amount);
                        credit.setString(2, recipientUuid.toString());
                        credit.setLong(3, Long.MAX_VALUE - amount);
                        if (credit.executeUpdate() != 1) {
                            connection.rollback();
                            return TransferResult.RECIPIENT_BALANCE_LIMIT;
                        }
                    }

                    connection.commit();
                    return TransferResult.SUCCESS;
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
    public CompletableFuture<Boolean> isHidden(UUID uuid) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT hidden FROM player_coins WHERE uuid = ?")) {
                statement.setString(1, uuid.toString());
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() && resultSet.getBoolean("hidden");
                }
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> setHidden(UUID uuid, boolean hidden) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "UPDATE player_coins SET hidden = ? WHERE uuid = ?")) {
                statement.setBoolean(1, hidden);
                statement.setString(2, uuid.toString());
                return statement.executeUpdate() == 1;
            }
        });
    }

    @Override
    public CompletableFuture<UUID> findUuidByName(String name) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT uuid FROM player_coins WHERE name = ?")) {
                statement.setString(1, name);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? UUID.fromString(resultSet.getString("uuid")) : null;
                }
            }
        });
    }

    @Override
    public CompletableFuture<Void> updatePlayerName(UUID uuid, String name) {
        return executeSql(() -> {
            try (Connection connection = databaseService.getConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         INSERT INTO player_coins (uuid, name)
                         VALUES (?, ?)
                         ON DUPLICATE KEY UPDATE name = VALUES(name)
                         """)) {
                statement.setString(1, uuid.toString());
                statement.setString(2, name);
                statement.executeUpdate();
                return null;
            }
        });
    }

    private void upsertPlayer(Connection connection, UUID uuid, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO player_coins (uuid, name)
                VALUES (?, ?)
                ON DUPLICATE KEY UPDATE name = VALUES(name)
                """)) {
            statement.setString(1, uuid.toString());
            statement.setString(2, name);
            statement.executeUpdate();
        }
    }

    private <T> CompletableFuture<T> executeSql(SqlOperation<T> operation) {
        return databaseService.executeAsync(() -> {
            try {
                return operation.execute();
            } catch (SQLException exception) {
                throw new IllegalStateException("Coin-Datenbankoperation fehlgeschlagen.", exception);
            }
        });
    }

    @FunctionalInterface
    private interface SqlOperation<T> {
        T execute() throws SQLException;
    }
}

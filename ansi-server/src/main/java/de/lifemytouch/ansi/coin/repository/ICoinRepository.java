package de.lifemytouch.ansi.coin.repository;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ICoinRepository {
    CompletableFuture<Long> getCoins(UUID uuid);
    CompletableFuture<Boolean> setCoins(UUID uuid, long amount);
    CompletableFuture<Boolean> addCoins(UUID uuid, long amount);
    CompletableFuture<Boolean> removeCoins(UUID uuid, long amount);
    CompletableFuture<TransferResult> transferCoins(UUID transferId, UUID senderUuid, String senderName,
                                                    UUID recipientUuid, String recipientName, long amount);
    CompletableFuture<Boolean> isHidden(UUID uuid);
    CompletableFuture<Boolean> setHidden(UUID uuid, boolean hidden);
    CompletableFuture<UUID> findUuidByName(String name);
    CompletableFuture<Void> updatePlayerName(UUID uuid, String name);

    enum TransferResult {
        SUCCESS,
        INSUFFICIENT_FUNDS,
        RECIPIENT_NOT_FOUND,
        RECIPIENT_BALANCE_LIMIT,
        ALREADY_PROCESSED
    }
}

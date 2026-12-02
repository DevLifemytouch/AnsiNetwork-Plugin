package de.lifemytouch.ansi.coin.service;

import de.lifemytouch.ansi.coin.repository.ICoinRepository;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class CoinService {

    private final ICoinRepository repository;
    private final JavaPlugin javaPlugin;
    private Consumer<Player> scoreboardUpdater;

    public CoinService(ICoinRepository repository, JavaPlugin javaPlugin) {
        this.repository = repository;
        this.javaPlugin = javaPlugin;
    }

    public void setScoreboardUpdater(Consumer<Player> scoreboardUpdater) {
        this.scoreboardUpdater = scoreboardUpdater;
    }

    public CompletableFuture<Long> getCoins(UUID uuid) {
        return repository.getCoins(uuid);
    }

    public CompletableFuture<Boolean> setCoins(UUID uuid, long amount) {
        if (amount < 0) return CompletableFuture.failedFuture(new IllegalArgumentException("Coin-Betrag darf nicht negativ sein."));
        return repository.setCoins(uuid, amount).thenApply(updated -> {
            if (updated) updateScoreboard(uuid);
            return updated;
        });
    }

    public CompletableFuture<Boolean> addCoins(UUID uuid, long amount) {
        if (amount <= 0) return CompletableFuture.failedFuture(new IllegalArgumentException("Coin-Betrag muss positiv sein."));
        return repository.addCoins(uuid, amount).thenApply(updated -> {
            if (updated) updateScoreboard(uuid);
            return updated;
        });
    }

    public CompletableFuture<Boolean> removeCoins(UUID uuid, long amount) {
        if (amount <= 0) return CompletableFuture.failedFuture(new IllegalArgumentException("Coin-Betrag muss positiv sein."));
        return repository.removeCoins(uuid, amount).thenApply(updated -> {
            if (updated) updateScoreboard(uuid);
            return updated;
        });
    }

    public CompletableFuture<ICoinRepository.TransferResult> transferCoins(UUID transferId, UUID senderUuid,
                                                                           String senderName, UUID recipientUuid,
                                                                           String recipientName, long amount) {
        if (transferId == null || senderUuid == null || recipientUuid == null || senderName == null
                || recipientName == null || amount <= 0 || senderUuid.equals(recipientUuid)) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Transferbetrag oder Empfänger ist ungültig."));
        }
        return repository.transferCoins(transferId, senderUuid, senderName, recipientUuid, recipientName, amount)
                .thenApply(result -> {
                    if (result == ICoinRepository.TransferResult.SUCCESS) {
                        updateScoreboard(senderUuid);
                        updateScoreboard(recipientUuid);
                    }
                    return result;
                });
    }

    public CompletableFuture<Boolean> hasCoins(UUID uuid, long amount) {
        if (amount < 0) return CompletableFuture.completedFuture(false);
        return getCoins(uuid).thenApply(coins -> coins >= amount);
    }

    public CompletableFuture<Boolean> isHidden(UUID uuid) {
        return repository.isHidden(uuid);
    }

    public CompletableFuture<Boolean> setHidden(UUID uuid, boolean hidden) {
        return repository.setHidden(uuid, hidden);
    }

    private void updateScoreboard(UUID uuid) {
        if (!javaPlugin.isEnabled()) return;
        javaPlugin.getServer().getScheduler().runTask(javaPlugin, () -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline() && scoreboardUpdater != null) {
                scoreboardUpdater.accept(player);
            }
        });
    }

    public CompletableFuture<UUID> findUuidByName(String name) {
        return repository.findUuidByName(name);
    }

    public CompletableFuture<Void> updatePlayerName(UUID uuid, String name) {
        return repository.updatePlayerName(uuid, name);
    }
}
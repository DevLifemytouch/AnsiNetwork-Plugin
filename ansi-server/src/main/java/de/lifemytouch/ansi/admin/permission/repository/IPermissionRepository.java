package de.lifemytouch.ansi.admin.permission.repository;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface IPermissionRepository {
    CompletableFuture<Void> setPlayerRank(UUID uuid, String rank);
    CompletableFuture<String> getPlayerRank(UUID uuid);

    CompletableFuture<Void> createRank(String rankName);
    CompletableFuture<Void> deleteRank(String rankName);
    CompletableFuture<List<String>> getRankPermissions(String rankName);
    CompletableFuture<Void> addPermissionToRank(String rankName, String permission);
    CompletableFuture<Void> removePermissionFromRank(String rankName, String permission);

    CompletableFuture<List<String>> getAllRanks();
}

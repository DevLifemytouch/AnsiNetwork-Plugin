package de.lifemytouch.ansi.admin.permission.service;

import de.lifemytouch.ansi.admin.permission.repository.IPermissionRepository;
import de.lifemytouch.ansi.core.text.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.BiConsumer;

public class PermissionService {

    private final IPermissionRepository permissionRepository;
    private final JavaPlugin javaPlugin;

    public PermissionService(IPermissionRepository permissionRepository, JavaPlugin javaPlugin) {
        this.permissionRepository = permissionRepository;
        this.javaPlugin = javaPlugin;
    }

    public CompletableFuture<Void> setPlayerRank(UUID uuid, String rank) {
        return permissionRepository.setPlayerRank(uuid, rank);
    }

    public CompletableFuture<String> getPlayerRank(UUID uuid) {
        return permissionRepository.getPlayerRank(uuid);
    }

    public CompletableFuture<Boolean> hasPermission(UUID uuid, String permission, boolean operator) {
        if (operator) return CompletableFuture.completedFuture(true);

        return getPlayerRank(uuid).thenCompose(rank -> {
            if (rank.equalsIgnoreCase("DEVELOPER")) return CompletableFuture.completedFuture(true);
            return permissionRepository.getRankPermissions(rank).thenApply(permissions -> permissions.contains(permission));
        });
    }

    public CompletableFuture<Void> createRank(String rankName) {
        return permissionRepository.createRank(rankName);
    }

    public CompletableFuture<Void> deleteRank(String rankName) {
        return permissionRepository.deleteRank(rankName);
    }

    public CompletableFuture<Void> addPermissionToRank(String rankName, String permission) {
        return permissionRepository.addPermissionToRank(rankName, permission);
    }

    public CompletableFuture<Void> removePermissionFromRank(String rankName, String permission) {
        return permissionRepository.removePermissionFromRank(rankName, permission);
    }

    public CompletableFuture<List<String>> getAllRanks() {
        return permissionRepository.getAllRanks();
    }

    public void runOnMainThread(Runnable task) {
        if (!javaPlugin.isEnabled()) return;
        if (Bukkit.isPrimaryThread()) task.run();
        else Bukkit.getScheduler().runTask(javaPlugin, task);
    }

    public <T> void handleCompletion(CompletableFuture<T> future, BiConsumer<T, Throwable> callback) {
        future.whenComplete((result, error) -> runOnMainThread(() -> callback.accept(result, unwrap(error))));
    }

    private Throwable unwrap(Throwable error) {
        while (error instanceof CompletionException && error.getCause() != null) {
            error = error.getCause();
        }
        return error;
    }

    public boolean handleCommand(Player player, String[] args) {
        if (args.length == 0) return sendHelp(player);

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "setrank" -> {
                handleSetRank(player, args);
            }

            case "create" -> {
                handleCreateRank(player, args);
            }

            case "info" -> {
                handleInfo(player, args);
            }

            case "addperm" -> {
                handleAddPerm(player, args);
            }

            default -> {
                sendHelp(player);
            }
        }

        return true;
    }

    public boolean sendHelp(Player player) {

        player.sendMessage("-------------------------------");
        player.sendMessage(Messages.getPREFIX() + "§7/permission §8- §7Zeigt diese Ansicht.");
        player.sendMessage(Messages.getPREFIX() + "§7/permission setrank <Spieler> <Rang> §8- " +
                "§7Ändert den Rang eines Spielers.");
        player.sendMessage(Messages.getPREFIX() + "§7/permission create <Rang> §8- " +
                "§7Erstellt einen neuen Rang.");
        player.sendMessage(Messages.getPREFIX() + "§7/permission info <Spieler> §8- " +
                "§7Zeigt dir Informationen zum Rang einen Spielers.");
        player.sendMessage(Messages.getPREFIX() + "§7/permission addperm <Rang> <Permission> §8- " +
                "§7Zeigt dir Informationen zum Rang einen Spielers.");
        player.sendMessage("-------------------------------");

        return true;
    }

    private void handleSetRank(Player player, String[] args) {
        if (args.length != 3) {
            sendHelp(player);
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);

        if (target == null) {
            player.sendMessage(Messages.getPLAYER_NOT_ONLINE());
            return;
        }

        String rank = args[2];
        UUID targetUuid = target.getUniqueId();
        String targetName = target.getName();
        handleCompletion(setPlayerRank(targetUuid, rank), (ignored, error) -> {
            if (error != null) {
                sendDatabaseError(player);
            } else {
                player.sendMessage(Messages.getPREFIX() + "§7Rang von §6" + targetName +
                        "§7 auf §6" + rank.toUpperCase() + "§7 gesetzt.");
            }
        });
    }

    private void handleCreateRank(Player player, String[] args) {
        if (args.length != 2) {
            sendHelp(player);
            return;
        }

        String rankName = args[1];
        handleCompletion(createRank(rankName), (ignored, error) -> {
            if (error != null) sendDatabaseError(player);
            else player.sendMessage(Messages.getPREFIX() + "§aRang §6" + rankName + "§a erstellt.");
        });
    }

    private void handleInfo(Player player, String[] args) {
        if (args.length != 2) {
            sendHelp(player);
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);

        if (target == null) {
            player.sendMessage(Messages.getPLAYER_NOT_ONLINE());
            return;
        }

        UUID targetUuid = target.getUniqueId();
        String targetName = target.getName();
        handleCompletion(getPlayerRank(targetUuid), (targetRank, error) -> {
            if (error != null) sendDatabaseError(player);
            else player.sendMessage(Messages.getPREFIX() + "§6" + targetName + "§7 hat den Rang §6" + targetRank + "§7.");
        });
    }

    private void handleAddPerm(Player player, String[] args) {
        if (args.length != 3) {
            sendHelp(player);
            return;
        }

        String rank = args[1];
        String permission = args[2];
        handleCompletion(addPermissionToRank(rank, permission), (ignored, error) -> {
            if (error != null) sendDatabaseError(player);
            else player.sendMessage(Messages.getPREFIX() + "§aPermission wurde dem Rang §6" + rank + "§a hinzugefügt.");
        });
    }

    private void sendDatabaseError(Player player) {
        player.sendMessage(Messages.getPREFIX() + "§cDatenbankfehler. Bitte versuche es später erneut.");
    }

}

// codex resume 01a17a73-6efd-75a2-80df-e657fc3a8a03
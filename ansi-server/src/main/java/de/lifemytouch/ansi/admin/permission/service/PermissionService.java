package de.lifemytouch.ansi.admin.permission.service;

import de.lifemytouch.ansi.admin.permission.repository.IPermissionRepository;
import de.lifemytouch.ansi.core.text.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PermissionService {

    private final IPermissionRepository permissionRepository;

    private final Map<UUID, String> rankCache = new ConcurrentHashMap<>();
    private final Map<String, List<String>> permissionCache = new ConcurrentHashMap<>();

    public PermissionService(IPermissionRepository permissionRepository) {
        this.permissionRepository = permissionRepository;
    }

    public void setPlayerRank(Player player, String rank) {
        permissionRepository.setPlayerRank(player.getUniqueId(), rank);
        rankCache.put(player.getUniqueId(), rank);
    }

    public String getPlayerRank(Player player) {
        return rankCache.computeIfAbsent(player.getUniqueId(), permissionRepository::getPlayerRank);
    }

    public boolean hasPermission(Player player, String permission) {
        String rank = getPlayerRank(player);
        List<String> rankPermissions = permissionCache.computeIfAbsent(rank, permissionRepository::getRankPermissions);

        if (rank.equalsIgnoreCase("DEVELOPER")) return true;

        return rankPermissions.contains(permission);
    }

    public void createRank(String rankName) {
        permissionRepository.createRank(rankName);
        permissionCache.remove(rankName);
    }

    public void addPermissionToRank(String rankName, String permission) {
        permissionRepository.addPermissionToRank(rankName, permission);
        permissionCache.remove(rankName);
    }

    public void removePermissionFromRank(String rankName, String permission) {
        permissionRepository.removePermissionFromRank(rankName, permission);
        permissionCache.remove(rankName);
    }

    public List<String> getAllRanks() {
        return permissionRepository.getAllRanks();
    }

    public void clearCache(Player player) {
        rankCache.remove(player.getUniqueId());
    }

    public void clearAllCaches() {
        rankCache.clear();
        permissionCache.clear();
    }

    public boolean handleCommand(Player player, String[] args) {

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "setrank" -> {
                return handleSetRank(player, args);
            }

            case "create" -> {
                return handleCreateRank(player, args);
            }

            case "info" -> {
                return handleInfo(player, args);
            }

            case "addperm" -> {
                return handleAddPerm(player, args);
            }
        }

        return sendHelp(player);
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

    private boolean handleSetRank(Player player, String[] args) {

        if (args.length < 3) return sendHelp(player);

        Player target = Bukkit.getPlayer(args[1]);

        if (target == null) {
            player.sendMessage(Messages.getPLAYER_NOT_ONLINE());
            return true;
        }

        String rank = args[2];

        setPlayerRank(target, rank);
        player.sendMessage(Messages.getPREFIX() + "§7Rang von §6" + target.getName() +
                "§7 auf §6" + rank.toUpperCase() + "§7 gesetzt.");

        return true;
    }

    private boolean handleCreateRank(Player player, String[] args) {

        if (args.length < 2) return sendHelp(player);

        String rankName = args[1];
        createRank(rankName);
        player.sendMessage(Messages.getPREFIX() + "§aRang §6" + rankName + "§a erstellt.");

        return true;
    }

    private boolean handleInfo(Player player, String[] args) {

        if (args.length < 2) return sendHelp(player);

        Player target = Bukkit.getPlayer(args[1]);

        if (target == null) {
            player.sendMessage(Messages.getPLAYER_NOT_ONLINE());
            return true;
        }

        String targetRank = getPlayerRank(target);

        player.sendMessage(Messages.getPREFIX() + "§6" + target.getName() + "§7 hat den Rang §6" + targetRank + "§7.");

        return true;
    }

    private boolean handleAddPerm(Player player, String[] args) {

        if (args.length < 3) return sendHelp(player);

        String rank = args[1];
        String permission = args[2];

        addPermissionToRank(rank, permission);

        return true;
    }

}

// codex resume 01a17a73-6efd-75a2-80df-e657fc3a8a03
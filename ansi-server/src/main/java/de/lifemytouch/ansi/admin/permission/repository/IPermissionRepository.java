package de.lifemytouch.ansi.admin.permission.repository;

import java.util.List;
import java.util.UUID;

public interface IPermissionRepository {
    void setPlayerRank(UUID uuid, String rank);
    String getPlayerRank(UUID uuid);

    void createRank(String rankName);
    void deleteRank(String rankName);
    List<String> getRankPermissions(String rankName);
    void addPermissionToRank(String rankName, String permission);
    void removePermissionFromRank(String rankName, String permission);

    List<String> getAllRanks();
}

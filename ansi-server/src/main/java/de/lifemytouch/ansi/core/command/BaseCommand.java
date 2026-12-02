package de.lifemytouch.ansi.core.command;

import de.lifemytouch.ansi.admin.permission.service.PermissionService;
import de.lifemytouch.ansi.core.text.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

public abstract class BaseCommand implements CommandExecutor {

    protected PermissionService permissionService;

    public BaseCommand(PermissionService permissionService) {

        this.permissionService = permissionService;
    }

    public abstract boolean onCommand(Player player, String[] args);

    public abstract String getPermission();

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NonNull [] args) {
        if (!(sender instanceof Player player)) return true;

        UUID playerUuid = player.getUniqueId();
        boolean operator = player.isOp();
        permissionService.handleCompletion(
                permissionService.hasPermission(playerUuid, getPermission(), operator),
                (allowed, error) -> {
                    if (!player.isOnline()) return;
                    if (error != null) {
                        player.sendMessage(Messages.getPREFIX() + "§cBerechtigungen konnten nicht überprüft werden.");
                    } else if (!allowed) {
                        player.sendMessage(Messages.getNO_PERMS());
                    } else {
                        onCommand(player, args);
                    }
                }
        );
        return true;
    }
}


package de.lifemytouch.ansi.admin.permission.command;

import de.lifemytouch.ansi.admin.permission.service.PermissionService;
import de.lifemytouch.ansi.core.command.BaseCommand;
import org.bukkit.entity.Player;

public class PermissionCommand extends BaseCommand {

    private final PermissionService permissionService;

    public PermissionCommand(PermissionService permissionService) {
        super(permissionService);
        this.permissionService = permissionService;
    }

    @Override
    public String getPermission() {
        return "ansi.commands.permission.admin";
    }

    @Override
    public boolean onCommand(Player player, String[] args) {

        if (args.length != 0) return permissionService.handleCommand(player, args);

        return permissionService.sendHelp(player);
    }
}

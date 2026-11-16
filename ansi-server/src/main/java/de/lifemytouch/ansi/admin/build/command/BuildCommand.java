package de.lifemytouch.ansi.admin.build.command;

import de.lifemytouch.ansi.admin.build.service.BuildService;
import de.lifemytouch.ansi.admin.permission.service.PermissionService;
import de.lifemytouch.ansi.core.command.BaseCommand;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class BuildCommand extends BaseCommand {

    private final BuildService buildService;

    public BuildCommand(BuildService buildService, PermissionService permissionService) {
        super(permissionService);
        this.buildService = buildService;
    }

    @Override
    public String getPermission() {
        return "ansi.commands.build";
    }

    @Override
    public boolean onCommand(@NotNull Player player, String @NotNull [] args) {

        if(args.length != 0) return buildService.sendHelp(player);

        return buildService.setBuildMode(player, !buildService.buildList.contains(player));
    }
}

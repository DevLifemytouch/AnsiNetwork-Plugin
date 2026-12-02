package de.lifemytouch.ansi.admin.gamemode.command;

import de.lifemytouch.ansi.admin.gamemode.service.GamemodeService;
import de.lifemytouch.ansi.admin.permission.service.PermissionService;
import de.lifemytouch.ansi.core.command.BaseCommand;
import de.lifemytouch.ansi.core.text.Messages;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public class GamemodeCommand extends BaseCommand {

    private final GamemodeService gamemodeService;

    public GamemodeCommand(GamemodeService gamemodeService, PermissionService permissionService) {
        super(permissionService);
        this.gamemodeService = gamemodeService;
    }

    @Override
    public String getPermission() {
        return "ansi.commands.gm";
    }

    @Override
    public boolean onCommand(@NotNull Player player, String @NotNull [] args) {
        if (args.length < 1 || args.length > 2) {
            player.sendMessage(Messages.getPREFIX() + "§7Nutze: /gm <SURVIVAL | CREATIVE | " +
                    "ADVENTURE | SPECTATOR> §8[Spieler]");
            return true;
        }

        Player target = player;

        if (args.length == 2) {
            String targetName = args[1];
            permissionService.handleCompletion(
                    permissionService.hasPermission(player.getUniqueId(), "ansi.commands.gm.others", player.isOp()),
                    (allowed, error) -> {
                        if (!player.isOnline()) return;
                        if (error != null) {
                            player.sendMessage(Messages.getPREFIX() + "§cBerechtigungen konnten nicht überprüft werden.");
                        } else if (!allowed) {
                            player.sendMessage(Messages.getNO_PERMS());
                        } else {
                            Player targetPlayer = Bukkit.getPlayerExact(targetName);
                            if (targetPlayer == null) {
                                player.sendMessage(Messages.getPLAYER_NOT_ONLINE());
                                return;
                            }
                            applyGameMode(player, targetPlayer, args[0]);
                        }
                    }
            );
            return true;
        }

        applyGameMode(player, target, args[0]);
        return true;
    }

    private void applyGameMode(Player player, Player target, String input) {
        GameMode gameMode = gamemodeService.parseGameMode(input).orElse(null);
        if (gameMode == null) {
            player.sendMessage(Messages.getPREFIX() + "§cUngültiger Spielmodus. Nutze SURVIVAL, CREATIVE, " +
                    "ADVENTURE oder SPECTATOR.");
            return;
        }

        gamemodeService.setGameMode(target, gameMode);
        target.sendMessage(Messages.getPREFIX() + "§7Dein Spielmodus wurde auf §e"
                + gameMode.name().toUpperCase(Locale.ROOT) + "§7 gesetzt.");
        if (target != player) {
            player.sendMessage(Messages.getPREFIX() + "§7Der Spielmodus von §e" + target.getName()
                    + "§7 wurde auf §e" + gameMode.name().toUpperCase(Locale.ROOT) + "§7 gesetzt.");
        }

    }

}

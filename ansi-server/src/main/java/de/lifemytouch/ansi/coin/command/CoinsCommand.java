package de.lifemytouch.ansi.coin.command;

import de.lifemytouch.ansi.admin.permission.service.PermissionService;
import de.lifemytouch.ansi.coin.service.CoinService;
import de.lifemytouch.ansi.core.text.Messages;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class CoinsCommand implements CommandExecutor {

    private final CoinService coinService;
    private final PermissionService permissionService;

    public CoinsCommand(CoinService coinService, PermissionService permissionService) {
        this.coinService = coinService;
        this.permissionService = permissionService;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {

        if(!(sender instanceof Player player)) return true;

        if(args.length == 0) {
            handleOwnBalance(player);
            return true;
        }

        if(args[0].equalsIgnoreCase("hide")) {
            handleHide(player, args);
            return true;
        }

        if(args[0].equalsIgnoreCase("set")
                || args[0].equalsIgnoreCase("add")
                || args[0].equalsIgnoreCase("remove")) {
            handleModify(player, args);
            return true;
        }

        if(args[0].equalsIgnoreCase("see")) {
            handleOtherBalance(player, args);
        }
        return true;
    }

    private void handleOwnBalance(Player player) {
        complete(player, coinService.getCoins(player.getUniqueId()), coins ->
                player.sendMessage(Messages.getPREFIX() + "§7Du hast §e" + coins + " Coins§7."));
    }

    private void handleOtherBalance(Player player, String[] args) {

        if (args.length != 2) {
            sendHelp(player);
            return;
        }

        CompletableFuture<PlayerBalance> balance = coinService.findUuidByName(args[1])
                .thenCompose(uuid -> {
                    if (uuid == null) return CompletableFuture.completedFuture(null);
                    return coinService.isHidden(uuid)
                            .thenCombine(coinService.getCoins(uuid), (hidden, coins) -> new PlayerBalance(hidden, coins));
                });
        complete(player, balance, result -> {
            if (result == null) {
                player.sendMessage(Messages.getPREFIX() + "§cDieser Spieler wurde nicht gefunden.");
            } else if (result.hidden()) {
                player.sendMessage(Messages.getPREFIX() + "§6" + args[1] + "§7 hat seine Coins versteckt.");
            } else {
                player.sendMessage(Messages.getPREFIX() + "§6" + args[1] + "§7 hat §e" + result.coins() + " Coins§7.");
            }
        });
    }

    private void handleHide(Player player, String[] args) {

        if(args.length != 1) {
            player.sendMessage(Messages.getPREFIX() + "Nutze: /coins hide");
            return;
        }

        CompletableFuture<Boolean> hidden = coinService.isHidden(player.getUniqueId())
                .thenCompose(current -> coinService.setHidden(player.getUniqueId(), !current)
                        .thenApply(updated -> updated ? !current : null));
        complete(player, hidden, nowHidden -> {
            if (nowHidden == null) {
                player.sendMessage(Messages.getPREFIX() + "§cDein Coin-Status konnte nicht geändert werden.");
            } else if (nowHidden) {
                player.sendMessage(Messages.getPREFIX() + "§cDeine Coins sind jetzt versteckt.");
            } else {
                player.sendMessage(Messages.getPREFIX() + "§aDeine Coins sind jetzt wieder sichtbar.");
            }
        });
    }

    private void handleModify(Player player, String[] args) {
        if(args.length != 3) {
            sendModifyHelp(player);
            return;
        }

        permissionService.handleCompletion(
                permissionService.hasPermission(player.getUniqueId(), "ansi.commands.coins.modify", player.isOp()),
                (allowed, error) -> {
                    if (!player.isOnline()) return;
                    if (error != null) {
                        sendDatabaseError(player);
                    } else if (!allowed) {
                        player.sendMessage(Messages.getNO_PERMS());
                    } else {
                        modifyCoins(player, args);
                    }
                }
        );
    }

    private void modifyCoins(Player player, String[] args) {
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);

        if(!target.hasPlayedBefore() && !target.isOnline()) {
            player.sendMessage(Messages.getPLAYER_NOT_ONLINE());
            return;
        }

        long amount;

        try {
            amount = Long.parseLong(args[2]);
        } catch (NumberFormatException exception) {
            player.sendMessage(Messages.getPREFIX() + "§cDie Anzahl muss eine gültige Zahl sein!");
            return;
        }

        if(amount <= 0) {
            player.sendMessage(Messages.getPREFIX() + "§cDie Anzahl muss größer als 0 sein.");
            return;
        }

        UUID targetUuid = target.getUniqueId();
        String targetName = target.getName() == null ? args[1] : target.getName();
        CompletableFuture<Boolean> operation = switch (args[0].toLowerCase()) {
            case "set" -> coinService.setCoins(targetUuid, amount);
            case "add" -> coinService.addCoins(targetUuid, amount);
            case "remove" -> coinService.removeCoins(targetUuid, amount);
            default -> CompletableFuture.completedFuture(false);
        };

        complete(player, operation, updated -> {
            if (!updated) {
                player.sendMessage(Messages.getPREFIX() + "§cDie Coins konnten nicht geändert werden (Spieler unbekannt oder Guthaben zu niedrig).");
                return;
            }
            complete(player, coinService.getCoins(targetUuid), balance -> {
                switch (args[0].toLowerCase()) {
                    case "set" -> player.sendMessage(Messages.getPREFIX() + "§7Die Coins von §6" +
                            targetName + "§7 wurden auf §e" + amount + " Coins §7gesetzt.");
                    case "add" -> player.sendMessage(Messages.getPREFIX() + "§7Du hast §6" +
                            targetName + "§e " + amount + " Coins §7gegeben.");
                    case "remove" -> player.sendMessage(Messages.getPREFIX() + "§7Du hast §6" +
                            targetName + "§e " + amount + " Coins §7entfernt.");
                }
                player.sendMessage(Messages.getPREFIX() + "§6" + targetName + "§7 hat nun §e" + balance + " Coins§7.");
            });
        });
    }

    private <T> void complete(Player player, CompletableFuture<T> future, Consumer<T> callback) {
        permissionService.handleCompletion(future, (value, error) -> {
            if (!player.isOnline()) return;
            if (error != null) sendDatabaseError(player);
            else callback.accept(value);
        });
    }

    private void sendDatabaseError(Player player) {
        player.sendMessage(Messages.getPREFIX() + "§cDatenbankfehler. Bitte versuche es später erneut.");
    }

    private record PlayerBalance(boolean hidden, long coins) {
    }

    private void sendModifyHelp(Player player) {
        player.sendMessage(
                Messages.getPREFIX()
                        + "§7/coins §eset §7<Spieler> <Anzahl>"
        );

        player.sendMessage(
                Messages.getPREFIX()
                        + "§7/coins §aadd §7<Spieler> <Anzahl>"
        );

        player.sendMessage(
                Messages.getPREFIX()
                        + "§7/coins §cremove §7<Spieler> <Anzahl>"
        );
    }

    private void sendHelp(Player player) {
        player.sendMessage(Messages.getPREFIX() + "§7/coins §esee §7<Spieler>");
        player.sendMessage(Messages.getPREFIX() + "§7/coins");
    }
}

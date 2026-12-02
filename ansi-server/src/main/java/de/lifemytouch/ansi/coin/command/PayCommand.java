package de.lifemytouch.ansi.coin.command;

import de.lifemytouch.ansi.admin.permission.service.PermissionService;
import de.lifemytouch.ansi.coin.repository.ICoinRepository;
import de.lifemytouch.ansi.coin.service.CoinService;
import de.lifemytouch.ansi.core.text.Messages;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class PayCommand implements CommandExecutor {

    private final CoinService coinService;
    private final PermissionService permissionService;

    public PayCommand(CoinService coinService, PermissionService permissionService) {
        this.coinService = coinService;
        this.permissionService = permissionService;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) return true;

        if (args.length != 2) {
            player.sendMessage(Messages.getPREFIX() + "§7Nutze: §e/pay <Spieler> <Betrag>");
            return true;
        }

        long amount;
        try {
            amount = Long.parseLong(args[1]);
        } catch (NumberFormatException exception) {
            player.sendMessage(Messages.getPREFIX() + "§cDer Betrag muss eine gültige Zahl sein.");
            return true;
        }
        if (amount <= 0) {
            player.sendMessage(Messages.getPREFIX() + "§cDer Betrag muss größer als 0 sein.");
            return true;
        }

        Player recipient = Bukkit.getPlayerExact(args[0]);
        if (recipient == null) {
            player.sendMessage(Messages.getPLAYER_NOT_ONLINE());
            return true;
        }
        if (recipient.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage(Messages.getPREFIX() + "§cDu kannst dir selbst keine Coins überweisen.");
            return true;
        }

        coinService.transferCoins(
                        UUID.randomUUID(),
                        player.getUniqueId(),
                        player.getName(),
                        recipient.getUniqueId(),
                        recipient.getName(),
                        amount
                )
                .whenComplete((result, error) -> permissionService.runOnMainThread(() -> {
                    if (!player.isOnline()) return;
                    if (error != null) {
                        player.sendMessage(Messages.getPREFIX() + "§cDie Überweisung ist fehlgeschlagen. Bitte versuche es später erneut.");
                        return;
                    }

                    if (result == ICoinRepository.TransferResult.SUCCESS) {
                        player.sendMessage(Messages.getPREFIX() + "§7Du hast §e" + amount + " Coins §7an §6"
                                + recipient.getName() + "§7 überwiesen.");
                        if (recipient.isOnline()) {
                            recipient.sendMessage(Messages.getPREFIX() + "§7Du hast §e" + amount + " Coins §7von §6"
                                    + player.getName() + "§7 erhalten.");
                        }
                    } else if (result == ICoinRepository.TransferResult.INSUFFICIENT_FUNDS) {
                        player.sendMessage(Messages.getPREFIX() + "§cDu hast nicht genügend Coins.");
                    } else if (result == ICoinRepository.TransferResult.ALREADY_PROCESSED) {
                        player.sendMessage(Messages.getPREFIX() + "§cDiese Überweisung wurde bereits verarbeitet.");
                    } else if (result == ICoinRepository.TransferResult.RECIPIENT_BALANCE_LIMIT) {
                        player.sendMessage(Messages.getPREFIX() + "§cDas Coin-Konto des Empfängers ist voll.");
                    } else {
                        player.sendMessage(Messages.getPREFIX() + "§cDer Empfänger konnte nicht gefunden werden.");
                    }
                }));
        return true;
    }
}

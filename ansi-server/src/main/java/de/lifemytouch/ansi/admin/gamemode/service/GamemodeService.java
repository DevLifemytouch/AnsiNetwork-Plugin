package de.lifemytouch.ansi.admin.gamemode.service;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Optional;

public class GamemodeService {

    public Optional<GameMode> parseGameMode(String input) {
        if (input == null) return Optional.empty();

        return switch (input.toLowerCase(Locale.ROOT)) {
            case "0", "s", "survival" -> Optional.of(GameMode.SURVIVAL);
            case "1", "c", "creative" -> Optional.of(GameMode.CREATIVE);
            case "2", "a", "adventure" -> Optional.of(GameMode.ADVENTURE);
            case "3", "sp", "spectator" -> Optional.of(GameMode.SPECTATOR);
            default -> Optional.empty();
        };
    }

    public void setGameMode(Player player, GameMode gameMode) {
        player.setGameMode(gameMode);
    }
}

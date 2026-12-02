package de.lifemytouch.ansi.coin.listener;

import de.lifemytouch.ansi.coin.service.CoinService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class CoinListener implements Listener {

    private final CoinService coinService;
    private final JavaPlugin javaPlugin;

    public CoinListener(CoinService coinService, JavaPlugin javaPlugin) {
        this.coinService = coinService;
        this.javaPlugin = javaPlugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        coinService.updatePlayerName(event.getPlayer().getUniqueId(), event.getPlayer().getName())
                .whenComplete((ignored, error) -> {
                    if (error != null) javaPlugin.getLogger().warning("Spielername konnte nicht in der Datenbank aktualisiert werden.");
                });
    }

}

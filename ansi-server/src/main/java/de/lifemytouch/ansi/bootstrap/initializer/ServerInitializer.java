package de.lifemytouch.ansi.bootstrap.initializer;

import de.lifemytouch.ansi.admin.misc.freeze.listener.FreezeListener;
import de.lifemytouch.ansi.bootstrap.registry.CommandRegistry;
import de.lifemytouch.ansi.coin.listener.CoinListener;
import de.lifemytouch.ansi.database.migration.SchemaMigrator;
import de.lifemytouch.ansi.dependency.ServerContext;
import org.bukkit.Bukkit;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.CompletableFuture;

public class ServerInitializer {

    private final JavaPlugin javaPlugin;
    private ServerContext serverContext;
    private CommandRegistry commandRegistry;

    public ServerInitializer(JavaPlugin javaPlugin) {
        this.javaPlugin = javaPlugin;
    }

    public void initialize() {
        serverContext = new ServerContext(javaPlugin);
        new SchemaMigrator(javaPlugin, serverContext.getDatabaseService()).migrate()
                .whenComplete((ignored, error) -> {
                    if (!javaPlugin.isEnabled()) return;
                    Bukkit.getScheduler().runTask(javaPlugin, () -> {
                        if (!javaPlugin.isEnabled()) return;
                        if (error != null) {
                            javaPlugin.getLogger().severe(
                                    "Datenbankinitialisierung fehlgeschlagen. Ursache: "
                                            + describeFailure(error, serverContext.getDatabaseConfig().getPassword())
                            );
                            javaPlugin.getServer().getPluginManager().disablePlugin(javaPlugin);
                            return;
                        }

                        try {
                            registerListeners();
                            synchronizeOnlinePlayers();
                        } catch (RuntimeException exception) {
                            javaPlugin.getLogger().severe("ansi-server konnte nicht vollständig initialisiert werden.");
                            javaPlugin.getServer().getPluginManager().disablePlugin(javaPlugin);
                        }
                    });
                });
    }

    private void synchronizeOnlinePlayers() {
        CompletableFuture<?>[] playerUpdates = javaPlugin.getServer().getOnlinePlayers().stream()
                .map(player -> serverContext.getCoinService()
                        .updatePlayerName(player.getUniqueId(), player.getName()))
                .toArray(CompletableFuture<?>[]::new);

        CompletableFuture.allOf(playerUpdates).whenComplete((ignored, error) -> {
            if (!javaPlugin.isEnabled()) return;
            Bukkit.getScheduler().runTask(javaPlugin, () -> {
                if (!javaPlugin.isEnabled()) return;
                if (error != null) {
                    javaPlugin.getLogger().severe("Spielerdaten konnten beim Start nicht initialisiert werden.");
                    javaPlugin.getServer().getPluginManager().disablePlugin(javaPlugin);
                    return;
                }

                try {
                    commandRegistry = new CommandRegistry(javaPlugin, serverContext);
                    commandRegistry.register();
                    javaPlugin.getLogger().info("ansi-server wurde erfolgreich initialisiert.");
                } catch (RuntimeException exception) {
                    javaPlugin.getLogger().severe("ansi-server konnte nicht vollständig initialisiert werden.");
                    javaPlugin.getServer().getPluginManager().disablePlugin(javaPlugin);
                }
            });
        });
    }

    static String describeFailure(Throwable error, String password) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }

        String message = cause.getMessage();
        if (message == null || message.isBlank()) return cause.getClass().getSimpleName();
        if (password != null && !password.isEmpty()) message = message.replace(password, "[REDACTED]");
        return cause.getClass().getSimpleName() + ": " + message;
    }

    public void registerListeners() {
        PluginManager pluginManager = javaPlugin.getServer().getPluginManager();

        pluginManager.registerEvents(new CoinListener(serverContext.getCoinService(), javaPlugin), javaPlugin);
        pluginManager.registerEvents(new FreezeListener(serverContext.getFreezeService()), javaPlugin);
    }

    public void shutdown() {
        if (serverContext != null) serverContext.getDatabaseService().close();
    }

    public ServerContext getServerContext() {
        return serverContext;
    }
}

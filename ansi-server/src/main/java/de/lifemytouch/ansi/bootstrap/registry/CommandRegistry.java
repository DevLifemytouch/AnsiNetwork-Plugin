package de.lifemytouch.ansi.bootstrap.registry;

import de.lifemytouch.ansi.admin.build.command.BuildCommand;
import de.lifemytouch.ansi.admin.location.command.LocationCommand;
import de.lifemytouch.ansi.admin.misc.freeze.command.FreezeCommand;
import de.lifemytouch.ansi.admin.permission.command.PermissionCommand;
import de.lifemytouch.ansi.admin.system.reload.command.AnsiReloadCommand;
import de.lifemytouch.ansi.coin.command.CoinsCommand;
import de.lifemytouch.ansi.coin.command.PayCommand;
import de.lifemytouch.ansi.coin.completer.CoinsCompleter;
import de.lifemytouch.ansi.dependency.ServerContext;
import de.lifemytouch.ansi.admin.fly.command.FlyCommand;
import de.lifemytouch.ansi.admin.gamemode.command.GamemodeCommand;
import de.lifemytouch.ansi.misc.discord.DiscordCommand;
import de.lifemytouch.ansi.admin.misc.food.FoodCommand;
import de.lifemytouch.ansi.admin.misc.heal.HealCommand;
import de.lifemytouch.ansi.admin.misc.teleport.command.TeleportCommand;
import de.lifemytouch.ansi.admin.misc.uuid.command.UUIDCommand;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;

public class CommandRegistry {

    static final Set<String> ACTIVE_COMMAND_NAMES = Set.of(
            "gm", "fly", "build", "coins", "pay", "discord", "uuid", "heal", "food",
            "teleport", "location", "freeze", "ansi-reload", "permission"
    );

    private final JavaPlugin javaPlugin;
    private final ServerContext serverContext;
    private final Set<String> registeredCommandNames = new HashSet<>();

    public CommandRegistry(JavaPlugin javaPlugin, ServerContext serverContext) {
        this.javaPlugin = javaPlugin;
        this.serverContext = serverContext;
    }

    public void register() {
        register("gm", new GamemodeCommand(serverContext.getGamemodeService(), serverContext.getPermissionService()));
        register("fly", new FlyCommand(serverContext.getFlyService(), serverContext.getPermissionService()));
        register("build", new BuildCommand(serverContext.getBuildService(), serverContext.getPermissionService()));
        register("coins", new CoinsCommand(serverContext.getCoinService(), serverContext.getPermissionService()), new CoinsCompleter());
        register("pay", new PayCommand(serverContext.getCoinService(), serverContext.getPermissionService()));
        register("discord", new DiscordCommand());
        register("uuid", new UUIDCommand(serverContext.getUuidService(), serverContext.getPermissionService()));
        register("heal", new HealCommand(serverContext.getPermissionService()));
        register("food", new FoodCommand(serverContext.getPermissionService()));
        register("teleport", new TeleportCommand(serverContext.getTeleportService(),
                serverContext.getPermissionService()));
        register("location", new LocationCommand(serverContext.getLocationService(),
                serverContext.getPermissionService()));
        register("freeze", new FreezeCommand(serverContext.getFreezeService(), serverContext.getPermissionService()));
        register("ansi-reload", new AnsiReloadCommand(serverContext.getAnsiReloadService(),
                serverContext.getPermissionService()));
        register("permission", new PermissionCommand(serverContext.getPermissionService()));

        Set<String> declaredCommandNames = javaPlugin.getDescription().getCommands().keySet();
        if (!registeredCommandNames.equals(ACTIVE_COMMAND_NAMES)
                || !declaredCommandNames.equals(ACTIVE_COMMAND_NAMES)) {
            throw new IllegalStateException("Commands in plugin.yml, CommandRegistry und aktivem Angebot stimmen nicht überein.");
        }
    }


    private void register(String name, CommandExecutor commandExecutor) {
        register(name, commandExecutor, null);
    }

    private void register(String name, CommandExecutor executor, TabCompleter completer) {
        PluginCommand command = javaPlugin.getCommand(name);

        if (command == null) {
            throw new IllegalStateException(
                    "Command '" + name + "' ist nicht in plugin.yml definiert."
            );
        }

        command.setExecutor(executor);
        registeredCommandNames.add(name);

        if (completer != null) command.setTabCompleter(completer);
    }
}

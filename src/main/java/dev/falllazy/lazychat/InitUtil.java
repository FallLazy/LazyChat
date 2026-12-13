package dev.falllazy.lazychat;

import dev.falllazy.lazychat.commands.brigadier.*;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

import java.util.List;
import java.util.logging.Logger;

public class InitUtil {
    private final LazyChat plugin;

    public InitUtil(LazyChat plugin) {
        this.plugin = plugin;
    }

    @SuppressWarnings("UnstableApiUsage")
    public void initPermissions() {
        PluginManager manager = plugin.getServer().getPluginManager();

        List<Permission> permissions = List.of(
                new Permission(
                        "l-chat.reload",
                        "Allows to reload plugin",
                        PermissionDefault.OP
                ),
                new Permission(
                        "l-chat.broadcast",
                        "Gives access to make broadcasts in chat",
                        PermissionDefault.OP
                ),
                new Permission(
                        "l-chat.mute",
                        "Gives access for mute players",
                        PermissionDefault.OP
                ),
                new Permission(
                        "l-chat.global-mute",
                        "Gives access to mute EVERYONE in EVERY chat",
                        PermissionDefault.OP
                ),
                new Permission(
                        "l-chat.advance-format",
                        "Allows to use MM anywhere, where it can used",
                        PermissionDefault.OP
                ),
                new Permission(
                        "l-chat.full-format-use",
                        "Allows to use all features of MiniMessage formatting",
                        PermissionDefault.OP
                ),
                new Permission(
                        "l-chat.format-book",
                        "Allows to format book with MiniMessage via command",
                        PermissionDefault.OP
                ),
                new Permission(
                        "l-chat.format-sign",
                        "Allows to use MiniMessage on signs",
                        PermissionDefault.OP
                ),
                new Permission(
                        "l-chat.mini-title",
                        "Allows to use mini-title command",
                        PermissionDefault.OP
                )
        );

        manager.addPermissions(permissions);
    }

    public void initCmd() {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, e -> {
            Commands registrar = e.registrar();
            registrar.register(GlobalMuteCommand.createCommand());
            registrar.register(
                    DirectMessagesCommand.createCommand(),
                    List.of(
                            "tell",
                            "w"
                    )
            );
            registrar.register(MiniTitleCommand.createCommand());
            registrar.register(FormatBookCommand.createCommand());
            registrar.register(
                    new BroadcastCommand(plugin).createCommand(),
                    List.of(
                            "broadcast",
                            "lbroadcast",
                            "bc"
                    )
            );
            registrar.register(
                    new LazyChatCommand(plugin).createCommand(),
                    List.of(
                            "lc",
                            "lchat",
                            "chat"
                    )
            );
            registrar.register(new MuteCommand(plugin).createCommand());
        });
    }

    public void saveFiles() {
        plugin.saveResource("lang/English.yml", true);
        plugin.saveResource("lang/Russian.yml", true);
        plugin.saveResource("lang/Ukrainian.yml", true);
        plugin.saveResource("data/ban-words.yml", false);
        if (getConfig().getBoolean("options.save-internal-chats")) {
            plugin.saveResource("templates/admin.yml", false);
            plugin.saveResource("templates/business.json", false);
            plugin.saveResource("templates/global.yml", false);
            plugin.saveResource("templates/local.yml", false);
            plugin.saveResource("templates/whisper.yml", false);
        }
    }

    public void convertConfig() {
        if (!getConfig().contains("config-version") || getConfig().getInt("config-version") < 5) {
            getLogger().severe("Unknown config version or not supported. Deleting it and creating default");

            plugin.saveResource("config.yml", true);
            plugin.reloadConfig();
            return;
        }

        int currentVersion = getConfig().getInt("config-version");

        if (currentVersion < 8) {
            getLogger().warning("Config version is lower than 7. Converting it");

            boolean databaseForMutes = getConfig().getBoolean("options.experiments.databasesForMutes");
            boolean mentionsEnabled = getConfig().getBoolean("options.experiments.mentions");

            getConfig().set("config-version", 7);
            getConfig().set("options.deprecations.ymlForMute", !databaseForMutes);
            getConfig().set("options.experiments.databasesForMutes", null);
            getConfig().set("options.experiments.mentions.enabled", mentionsEnabled);

            getConfig().options().copyDefaults(true);

            plugin.saveConfig();
            getLogger().info("Converted!");
        }
        else if (currentVersion == 8) {
            getLogger().info("Config version is actual!");
        }
    }

    private Logger getLogger() {
        return plugin.getLogger();
    }
    private FileConfiguration getConfig() {
        return plugin.getConfig();
    }
}

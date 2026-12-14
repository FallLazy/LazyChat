package dev.falllazy.lazychat.commands.brigadier;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.falllazy.lazychat.LazyChat;
import dev.falllazy.lazychat.language.LanguageManager;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LazyChatCommand {
    private final LazyChat plugin;

    public LazyChatCommand(LazyChat plugin) {
        this.plugin = plugin;
    }

    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("lazychat")
                .then(
                        Commands.argument("action", StringArgumentType.word())
                                .suggests((ctx, builder) -> builder
                                        .suggest(
                                                "info",
                                                LanguageManager.getMessage("lazychat.tooltip.info")
                                        )
                                        .suggest(
                                                "reload",
                                                LanguageManager.getMessage("lazychat.tooltip.reload")
                                        )
                                        .suggest(
                                                "clear",
                                                LanguageManager.getMessage("lazychat.tooltip.clear")
                                        )
                                        .buildFuture())
                        .executes(this::execute)
                )
                .build();
    }
    public int execute(CommandContext<CommandSourceStack> ctx) {
        String argument = ctx.getArgument("action", String.class).toLowerCase();

        CommandSender sender = ctx.getSource().getSender();

        switch (argument) {
            case "info" -> sender.sendMessage(LanguageManager.get("lazychat.messages.info"));
            case "reload" -> {
                if (!sender.hasPermission("l-chat.reload")) {
                    sender.sendMessage(LanguageManager.get("not-enough-rights-cmd"));
                    return 1;
                }
                sender.sendMessage(LanguageManager.get("lazychat.messages.reload.reloading"));
                try {
                    plugin.reloadConfig();
                    plugin.getLang().loadLanguages(plugin);
                    plugin.getChatManager().reload();
                    plugin.muteManager.reload();
                    plugin.getAutoMessages().load();

                    sender.sendMessage(LanguageManager.get("lazychat.messages.reload.success"));
                    plugin.getLogger().info("Successfully reloaded plugin");
                } catch (Exception e) {
                    sender.sendMessage(LanguageManager.get("lazychat.messages.reload.error",
                            Placeholder.parsed("e_message", e.getMessage())
                    ));
                    plugin.getLogger().severe("While plugin reloads, plugin was meets error - " + e.getMessage());
                }
            }
            case "clear" -> {
                if (!sender.hasPermission("l-chat.clear-chat")) {
                    sender.sendMessage(LanguageManager.get("other.not-enough-rights-cmd"));
                    return 1;
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    for (int i = 0; i < 199; i++) {
                        player.sendMessage(Component.empty());
                    }
                }
                sender.sendMessage(LanguageManager.get("lazychat.messages.cleared"));
            }
            default -> sender.sendMessage(LanguageManager.get("lazychat.messages.usage"));
        }

        return 1;
    }
}

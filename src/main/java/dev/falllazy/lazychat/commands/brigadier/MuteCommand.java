package dev.falllazy.lazychat.commands.brigadier;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.falllazy.lazychat.LazyChat;
import dev.falllazy.lazychat.language.LanguageManager;
import dev.falllazy.lazychat.mute.MuteManager;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.concurrent.CompletableFuture;

public class MuteCommand {
    private final MuteManager muteManager;
    private final LazyChat plugin;

    public MuteCommand(LazyChat plugin) {
        muteManager = plugin.muteManager;
        this.plugin = plugin;
    }

    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("mute")
                .requires(ctx -> ctx.getSender().hasPermission("l-chat.mute"))
                .then(Commands.argument("action", StringArgumentType.word())
                        .suggests(this::buildSuggestionsAction)
                                .then(Commands.argument("target", ArgumentTypes.player())
                                        .executes(this::execute)
                                        .then(Commands.argument("time", IntegerArgumentType.integer(1, 99999))
                                                        .then(Commands.argument("time-unit", StringArgumentType.word())
                                                                .suggests(this::buildSuggestionsTimeUnit)
                                                                .executes(this::execute)
                                                                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                                                                                .executes(this::execute)
                                                                        )
                                                                )

                                                )
                                )
                )
                .build();
    }

    private CompletableFuture<Suggestions> buildSuggestionsAction(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        return builder
                .suggest("mute")
                .suggest("unmute")
                .buildFuture();
    }
    private CompletableFuture<Suggestions> buildSuggestionsTimeUnit(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        return builder
                // minutes
                .suggest("minutes")
                .suggest("minute")
                .suggest("m")
                // hours
                .suggest("hours")
                .suggest("hour")
                .suggest("h")
                // days
                .suggest("days")
                .suggest("day")
                .suggest("d")
                .buildFuture();
    }

    private int execute(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSender sender = ctx.getSource().getSender();

        String action = StringArgumentType.getString(ctx, "action").toLowerCase();
        Player target = ctx.getArgument("target", PlayerSelectorArgumentResolver.class).resolve(ctx.getSource()).getFirst();

        switch (action) {
            case "unmute" -> {
                if (!muteManager.isMuted(target.getUniqueId())) {
                    sender.sendMessage(LanguageManager.get(
                            "mute.messages.not_muted",
                            Placeholder.parsed("player", target.getName())
                    ));
                    return 0;
                }
                muteManager.unmute(target.getUniqueId());
                sender.sendMessage(LanguageManager.get(
                        "mute.messages.unmuted",
                        Placeholder.parsed("player", target.getName())
                ));
                if (target.isOnline()) {
                    target.sendMessage(LanguageManager.get("mute.messages.yj_unmuted"));
                }
                plugin.getLogger().warning("Player " + target.getName() + " just unmuted by " + sender.getName());
                return 1;
            }
            case "mute" -> {
                int time = ctx.getArgument("time", Integer.class);
                if (time <=0 ) {
                    sender.sendMessage(LanguageManager.get("mute.command.set_time"));
                    return 0;
                }
                String timeUnit = StringArgumentType.getString(ctx, "time-unit").toLowerCase();
                long millis = parseTime(time, timeUnit);
                if (millis < 0) {
                    sender.sendMessage(LanguageManager.get("mute.command.unknown_format"));
                    return 0;
                }

                String rawReason = StringArgumentType.getString(ctx, "reason");
                if (rawReason.isBlank()) rawReason = LanguageManager.getRaw("other.no-reason");

                muteManager.mute(target.getUniqueId(), millis, rawReason);

                String timeStr = time + " " + timeUnit;
                Component reason = MiniMessage.miniMessage().deserialize(rawReason);
                if (target.isOnline()) {
                    target.sendMessage(
                            LanguageManager.get(
                                    "mute.messages.yj_muted",
                                    Placeholder.parsed("time", timeStr),
                                    Placeholder.parsed("admin", sender.getName()),
                                    Placeholder.component("reason", reason)
                            )
                    );
                }
                sender.sendMessage(LanguageManager.get("mute.messages.muted",
                        Placeholder.parsed("player", target.getName()),
                        Placeholder.parsed("time", timeStr),
                        Placeholder.component("reason", reason)
                ));
                plugin.getLogger().warning(sender.getName() + " muted " + target.getName() + " for " + timeStr + " with reason `" + PlainTextComponentSerializer.plainText().serialize(reason) + "`!");
            }
            default -> {
                sender.sendMessage(LanguageManager.get("mute.command.usage"));
                return 0;
            }
        }

        return 1;
    }

    private long parseTime(int amount, String unit) {
        return switch (unit.toLowerCase()) {
            case "minutes", "m", "minute" -> (long) amount * 60 * 1000;
            case "hours", "h", "hour"  -> (long) amount * 60 * 60 * 1000;
            case "days", "d", "day"    -> (long) amount * 24 * 60 * 60 * 1000;
            default -> -1;
        };
    }
}

package dev.falllazy.lazychat.commands.brigadier;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MiniTitleCommand {
    private static final MiniMessage mm = MiniMessage.miniMessage();

    // Буферы привязаны к UUID целевых игроков
    private static final Map<UUID, Component> playerSubtitles = new HashMap<>();
    private static final Map<UUID, Title.Times> playerTimes = new HashMap<>();

    public static LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("mini-title")
                .requires(src -> src.getSender().hasPermission("l-chat.mini-title"))
                .then(
                        Commands.argument("targets", ArgumentTypes.players())
                                .then(
                                        Commands.literal("title")
                                                .then(Commands.argument("text", StringArgumentType.greedyString())
                                                        .executes(MiniTitleCommand::executeTitle)
                                                )
                                )
                                .then(
                                        Commands.literal("subtitle")
                                                .then(Commands.argument("text", StringArgumentType.greedyString())
                                                        .executes(MiniTitleCommand::executeSubtitle)
                                                )
                                )
                                .then(
                                        Commands.literal("actionbar")
                                                .then(Commands.argument("text", StringArgumentType.greedyString())
                                                        .executes(MiniTitleCommand::executeActionBar)
                                                )
                                )
                                .then(
                                        Commands.literal("times")
                                                .then(Commands.argument("fadeIn", IntegerArgumentType.integer(0))
                                                        .then(Commands.argument("stay", IntegerArgumentType.integer(0))
                                                                .then(Commands.argument("fadeOut", IntegerArgumentType.integer(0))
                                                                        .executes(MiniTitleCommand::executeTimes)
                                                                )
                                                        )
                                                )
                                )
                                .then(
                                        Commands.literal("clear")
                                                .executes(MiniTitleCommand::executeClear)
                                )
                                .then(
                                        Commands.literal("reset")
                                                .executes(MiniTitleCommand::executeReset)
                                )
                )
                .build();
    }

    private static List<Player> resolveTargets(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return ctx.getArgument("targets", PlayerSelectorArgumentResolver.class).resolve(ctx.getSource());
    }

    private static int executeTitle(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        List<Player> players = resolveTargets(ctx);
        Component parsedTitle = mm.deserialize(StringArgumentType.getString(ctx, "text"));

        for (Player target : players) {
            UUID uuid = target.getUniqueId();
            Component subtitle = playerSubtitles.remove(uuid);
            if (subtitle == null) subtitle = Component.empty();

            Title.Times times = playerTimes.getOrDefault(uuid, Title.DEFAULT_TIMES);
            target.showTitle(Title.title(parsedTitle, subtitle, times));
        }

        return players.size();
    }

    private static int executeSubtitle(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        List<Player> players = resolveTargets(ctx);
        Component parsedSubtitle = mm.deserialize(StringArgumentType.getString(ctx, "text"));

        for (Player target : players) {
            playerSubtitles.put(target.getUniqueId(), parsedSubtitle);
        }

        return players.size();
    }

    private static int executeActionBar(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        List<Player> players = resolveTargets(ctx);
        Component parsedActionBar = mm.deserialize(StringArgumentType.getString(ctx, "text"));

        for (Player target : players) {
            target.sendActionBar(parsedActionBar);
        }

        return players.size();
    }

    private static int executeTimes(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        List<Player> players = resolveTargets(ctx);

        int fadeIn = IntegerArgumentType.getInteger(ctx, "fadeIn");
        int stay = IntegerArgumentType.getInteger(ctx, "stay");
        int fadeOut = IntegerArgumentType.getInteger(ctx, "fadeOut");

        Title.Times times = Title.Times.times(
                Duration.ofMillis(fadeIn * 50L),
                Duration.ofMillis(stay * 50L),
                Duration.ofMillis(fadeOut * 50L)
        );

        for (Player target : players) {
            playerTimes.put(target.getUniqueId(), times);
        }

        return players.size();
    }

    private static int executeClear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        List<Player> players = resolveTargets(ctx);
        for (Player target : players) {
            target.clearTitle();
        }
        return players.size();
    }

    private static int executeReset(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        List<Player> players = resolveTargets(ctx);
        for (Player target : players) {
            UUID uuid = target.getUniqueId();
            target.resetTitle();
            playerSubtitles.remove(uuid);
            playerTimes.remove(uuid);
        }
        return players.size();
    }
}

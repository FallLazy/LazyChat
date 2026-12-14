package dev.falllazy.lazychat.commands.brigadier;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.falllazy.lazychat.language.LanguageManager;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Objects;

public class DirectMessagesCommand {
    private static final MiniMessage mm = MiniMessage.builder()
            .tags(TagResolver.builder()
                    .resolvers(
                            StandardTags.color(),
                            StandardTags.decorations(),
                            StandardTags.keybind(),
                            StandardTags.translatable()
                    )
                    .build())
            .build();

    public static LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("msg")
                .then(Commands.argument("message receiver", ArgumentTypes.player())
                        .then(Commands.argument("message content", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    final PlayerSelectorArgumentResolver targetResolver = ctx.getArgument("message receiver", PlayerSelectorArgumentResolver.class);
                                    final Player target = targetResolver.resolve(ctx.getSource()).getFirst();
                                    final String content = StringArgumentType.getString(ctx, "message content");
                                    return execute(ctx, target, content);
                                })
                        )
                )
                .build();
    }

    private static int execute(CommandContext<CommandSourceStack> ctx, Player target, String message) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player player)) {
            sender.sendMessage(LanguageManager.get("other.ofp"));
            return Command.SINGLE_SUCCESS;
        }
        if (message.isBlank()) {
            return 1;
        }

        Component formatted = mm.deserialize(message,
                Placeholder.component("item", itemTag(player))
        );

        target.sendMessage(
                Component.translatable("commands.message.display.incoming",
                        player.name(),
                        formatted
                )
        );

        player.sendMessage(
                Component.translatable("commands.message.display.outgoing",
                        target.name(),
                        formatted
                )
        );

        return Command.SINGLE_SUCCESS;
    }
    private static Component itemTag(Player player) {
        ItemStack itemStack = player.getInventory().getItemInMainHand();

        if (itemStack.getType().isAir()) {
            return Component.empty();
        }

        ItemMeta meta = itemStack.getItemMeta();

        Component name = (meta != null && meta.hasItemName())
                ? meta.itemName()
                : Component.translatable(itemStack.translationKey());

        Component result = Component.text("[")
                .append(name)
                .append(Component.text("]"))
                .color(NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false);

        if (meta != null && meta.hasLore() && meta.lore() != null) {
            Component hoverContent = Component.join(JoinConfiguration.newlines(), Objects.requireNonNull(meta.lore()));
            result = result.hoverEvent(HoverEvent.showText(hoverContent));
        }

        return result;
    }
}

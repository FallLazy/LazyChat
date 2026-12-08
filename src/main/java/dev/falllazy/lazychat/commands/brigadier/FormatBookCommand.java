package dev.falllazy.lazychat.commands.brigadier;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.falllazy.lazychat.api.tools.FeatureChecker;
import dev.falllazy.lazychat.language.LanguageManager;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.WritableBookContent;
import io.papermc.paper.datacomponent.item.WrittenBookContent;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import io.papermc.paper.text.Filtered;
import net.kyori.adventure.inventory.BookLike;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class FormatBookCommand {
    private static final MiniMessage mm = MiniMessage.miniMessage();
    public static LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("format-book")
                .requires(
                        ctx ->
                                ctx.getSender().hasPermission("l-chat.advance-format") ||
                                        ctx.getSender().hasPermission("l-chat.format-book")
                )
                .executes(ctx -> execute(ctx, false))
                .then(
                        Commands.argument("force", BoolArgumentType.bool())
                                .executes(ctx -> {
                                    final boolean force = BoolArgumentType.getBool(ctx, "force");
                                    return execute(ctx, force);
                                })
                )
                .build();
    }
    public static int execute(CommandContext<CommandSourceStack> ctx, boolean force) {
        CommandSender sender = ctx.getSource().getSender();
        if (!(sender instanceof Player player)) {
            sender.sendMessage(LanguageManager.get("other.ofp"));
            return 0;
        }

        if (force) {
            return executeForce(ctx);
        }

        Component sureBtnText = LanguageManager.get("books-format.buttons.sure");

        if (!FeatureChecker.Dialogs.isSupported()) {
            player.sendMessage(LanguageManager.get("books-format.messages.are-u-sure"));
            player.sendMessage(LanguageManager.get("books-format.messages.about"));
            player.sendMessage(sureBtnText.clickEvent(ClickEvent.runCommand("/format-book true")));
            return 1;
        }

        if (!FeatureChecker.Dialogs.isSupportedByPlayer(player)) {
            player.sendMessage(LanguageManager.get("books-format.messages.are-u-sure"));
            player.sendMessage(LanguageManager.get("books-format.messages.about"));
            player.sendMessage(sureBtnText.clickEvent(ClickEvent.runCommand("/format-book true")));
            return 1;
        }

        ActionButton sureAction = ActionButton.builder(sureBtnText)
                .action(DialogAction.staticAction(ClickEvent.runCommand("/format-book true")))
                .build();

        @SuppressWarnings("UnstableApiUsage")
        Dialog sureDialog = Dialog.create(builder -> builder.empty()
                .base(
                        DialogBase.builder(LanguageManager.get("books-format.dialog.are-u-sure"))
                                .canCloseWithEscape(true)
                                .body(List.of(
                                        DialogBody.plainMessage(LanguageManager.get("books-format.dialog.are-u-sure")),
                                        DialogBody.plainMessage(LanguageManager.get("books-format.dialog.about"))
                                ))
                                .build()
                )
                .type(DialogType.notice(sureAction))
        );

        player.showDialog(sureDialog);
        return 1;
    }
    @SuppressWarnings("UnstableApiUsage")
    private static int executeForce(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getSender() instanceof Player player)) return 0;

        ItemStack heldStack = player.getInventory().getItemInMainHand();
        if (heldStack.getType() != Material.WRITABLE_BOOK) {
            player.sendMessage(LanguageManager.get("books-format.commands.hold-not-right-item"));
            return 0;
        }

        WritableBookContent writableContent = heldStack.getData(DataComponentTypes.WRITABLE_BOOK_CONTENT);
        if (writableContent == null) return 0;

        List<Filtered<? extends ComponentLike>> formattedPages = new ArrayList<>();

        for (Filtered<String> page : writableContent.pages()) {
            String rawText = page.raw();
            Component parsedComponent = mm.deserialize(rawText);
            formattedPages.add(Filtered.of(parsedComponent, null));
        }

        ItemStack writtenBook = ItemStack.of(Material.WRITTEN_BOOK, heldStack.getAmount());

        BookLike bookLike = (BookLike) writtenBook;
        String title = PlainTextComponentSerializer.plainText().serialize(bookLike.asBook().title());

        WrittenBookContent writtenContent = WrittenBookContent.writtenBookContent(title, player.getName())
                .addFilteredPages(formattedPages)
                .build();

        writtenBook.setData(DataComponentTypes.WRITTEN_BOOK_CONTENT, writtenContent);

        player.getInventory().setItemInMainHand(writtenBook);

        return 1;
    }
}

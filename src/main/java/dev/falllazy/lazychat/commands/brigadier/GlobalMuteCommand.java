package dev.falllazy.lazychat.commands.brigadier;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.falllazy.lazychat.chatSystem.ChatListener;
import dev.falllazy.lazychat.language.LanguageManager;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

public class GlobalMuteCommand {
    public static LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("global-mute")
                .requires(src -> src.getSender().hasPermission("l-chat.global-mute"))
                .executes(GlobalMuteCommand::execute)
                .build();
    }
    @SuppressWarnings("UnstableApiUsage")
    private static int execute(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!ChatListener.isGlobalMute()) {
            ChatListener.setGlobalMute(true);
            sender.sendMessage(LanguageManager.get("mute.command.global.enabled"));
            Bukkit.getLogger().warning(sender.getName() + " muted whole server!");
        } else {
            ChatListener.setGlobalMute(false);
            sender.sendMessage(LanguageManager.get("mute.command.global.enabled"));
            Bukkit.getLogger().warning(sender.getName() + " unmuted whole server");
        }

        return Command.SINGLE_SUCCESS;
    }
}

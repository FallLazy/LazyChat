package dev.falllazy.lazychat.commands.brigadier;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.falllazy.lazychat.LazyChat;
import dev.falllazy.lazychat.language.LanguageManager;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.platform.PlayerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import javax.annotation.Nullable;
import java.util.UUID;

public class BroadcastCommand {
    private final LazyChat plugin;
    private LuckPerms lp;

    public BroadcastCommand(LazyChat plugin) {
        this.plugin = plugin;
        if (plugin.getServer().getPluginManager().isPluginEnabled("LuckPerms")) this.lp = LuckPermsProvider.get();
    }

    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("lbc")
                .requires(ctx -> ctx.getSender().hasPermission("l-chat.broadcast"))
                .then(
                        Commands.argument("broadcast-message", StringArgumentType.greedyString())
                                .executes(this::execute)
                )
                .build();
    }
    private int execute(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        final String rawMessage = ctx.getArgument("broadcast-message", String.class);

        double broadcastCooldown = plugin.getConfig().getDouble("options.broadcast-cooldown", 70.0);

        if (broadcastCooldown > 0) {
            UUID senderId = sender instanceof Player ? ((Player) sender).getUniqueId() : null;
            if (senderId != null) {
                if (!plugin.getBroadcastCooldown().checkAndUpdate(senderId, broadcastCooldown)) {
                    double remaining = plugin.getBroadcastCooldown().getRemaining(senderId, broadcastCooldown);
                    sender.sendMessage(LanguageManager.get("other.cooldown",
                            Placeholder.parsed("seconds", String.format("%.1f", remaining))
                    ));
                    return 0;
                }
            }
        }

        UUID uuid = plugin.getServer().getPlayerUniqueId(sender.getName());
        if (plugin.muteManager.isMuted(uuid)) {
            sender.sendMessage(LanguageManager.get("mute.messages.you_muted"));
            return 1;
        }
        int totalPlayers = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendMessage(LanguageManager.get("broadcast.messages.new-broadcast",
                    Placeholder.parsed("m", rawMessage)));
            p.sendMessage(LanguageManager.get("broadcast.messages.broadcast-by",
                            Placeholder.parsed("player", sender.getName()),
                            Placeholder.parsed("prefix", prefix((Player) sender)),
                            Placeholder.parsed("suffix", suffix((Player) sender))
                    )
            );
            totalPlayers++;
        }

        return totalPlayers;
    }

    public String prefix(Player player) {
        if (lp == null) {
            return "";
        }
        @Nullable PlayerAdapter<Player> adapter = lp.getPlayerAdapter(Player.class);
        @Nullable CachedMetaData metaData = adapter.getMetaData(player);
        @Nullable String prefix = metaData.getPrefix();
        return prefix != null ? prefix : "";
    }
    public String suffix(Player player) {
        if (lp == null) {
            return "";
        }
        @Nullable PlayerAdapter<Player> adapter = lp.getPlayerAdapter(Player.class);
        @Nullable CachedMetaData metaData = adapter.getMetaData(player);
        @Nullable String suffix = metaData.getSuffix();
        return suffix != null ? suffix : "";
    }
}

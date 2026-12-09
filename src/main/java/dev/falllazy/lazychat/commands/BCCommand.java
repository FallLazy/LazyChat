package dev.falllazy.lazychat.commands;

import dev.falllazy.lazychat.LazyChat;
import dev.falllazy.lazychat.language.LanguageManager;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.platform.PlayerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import javax.annotation.Nullable;
import java.util.UUID;

// Deprecated since 2.12.0. Will be replaced with brigadier command
public class BCCommand implements CommandExecutor {
    private final LazyChat plugin;
    private LuckPerms lp;
    public BCCommand(LazyChat plugin) {
        this.plugin = plugin;
        if (plugin.getServer().getPluginManager().isPluginEnabled("LuckPerms")) this.lp = LuckPermsProvider.get();
    }

    @Override
    public boolean onCommand(@NonNull CommandSender source, @NonNull Command command, @NonNull String label, String @NonNull [] args) {
        if (!source.hasPermission("l-chat.broadcast")) {
            source.sendMessage(LanguageManager.get("other.not-enough-rights-cmd"));
            return true;
        }
        double broadcastCooldown = plugin.getConfig().getDouble("options.broadcast-cooldown", 70.0);
        if (broadcastCooldown > 0) {
            UUID senderId = source instanceof Player ? ((Player) source).getUniqueId() : null;
            if (senderId != null) {
                if (!plugin.getBroadcastCooldown().checkAndUpdate(senderId, broadcastCooldown)) {
                    double remaining = plugin.getBroadcastCooldown().getRemaining(senderId, broadcastCooldown);
                    source.sendMessage(LanguageManager.get("other.cooldown",
                            Placeholder.parsed("seconds", String.format("%.1f", remaining))
                    ));
                    return true;
                }
            }
        }
        if (args.length == 0) {
            source.sendMessage(LanguageManager.get("broadcast.command.usage"));
            return true;
        }
        UUID uuid = plugin.getServer().getPlayerUniqueId(source.getName());
        if (plugin.muteManager.isMuted(uuid)) {
            source.sendMessage(LanguageManager.get("mute.messages.you_muted"));
            return true;
        }
        String raw = String.join(" ", args);

        for (Player p : Bukkit.getOnlinePlayers()) {
           p.sendMessage(LanguageManager.get("broadcast.messages.new-broadcast",
                   Placeholder.parsed("m", raw)));
           p.sendMessage(LanguageManager.get("broadcast.messages.broadcast-by",
                   Placeholder.parsed("player", source.getName()),
                   Placeholder.parsed("prefix", prefix((Player) source)),
                   Placeholder.parsed("suffix", suffix((Player) source))
                   )
           );
        }
        return true;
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
// by LazyCato0o
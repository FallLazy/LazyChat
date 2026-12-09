package dev.falllazy.lazychat.commands.muteCommand;

import dev.falllazy.lazychat.LazyChat;
import dev.falllazy.lazychat.language.LanguageManager;
import dev.falllazy.lazychat.mute.MuteManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Arrays;
import java.util.Objects;

// Deprecated since 2.12.0. Will be replaced with brigadier command
@SuppressWarnings("UnstableApiUsage")
public class MuteCommand implements CommandExecutor {
    private final MuteManager muteManager;
    private long parseTime(long amount, String unit) {
        return switch (unit.toLowerCase()) {
            case "minutes", "m", "min" -> amount * 60 * 1000;
            case "hours", "h", "hour"  -> amount * 60 * 60 * 1000;
            case "days", "d", "day"    -> amount * 24 * 60 * 60 * 1000;
            default -> -1;
        };
    }

    public MuteCommand(LazyChat plugin) {
        this.muteManager = plugin.muteManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NonNull [] args) {
        if (!(sender instanceof Player)) return true;
        if (args.length < 2) {
            sender.sendMessage(LanguageManager.get("mute.command.usage"));
            return true;
        }
        String action = args[0].toLowerCase();
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);

        if (action.equals("unmute")) {
            muteManager.unmute(target.getUniqueId());
            sender.sendMessage(LanguageManager.get("mute.messages.unmuted",
                    Placeholder.parsed("player", Objects.requireNonNull(target.getName()))
            ));
            if (target.isOnline()) {
                Objects.requireNonNull(target.getPlayer()).sendMessage(LanguageManager.get("mute.messages.yj_unmuted"));
            }
            Bukkit.getLogger().warning(sender.getName() + " unmuted " + target.getName());
        }
        if (action.equals("mute")) {
            if (args.length < 4) {
                sender.sendMessage(LanguageManager.get("mute.command.set_time"));
                return true;
            }
            try {
                long amount = Long.parseLong(args[2]);
                String unit = args[3];
                long duration = parseTime(amount, unit);

                if (duration <= 0) {
                    sender.sendMessage(LanguageManager.get("mute.command.set_time"));
                    return true;
                }
                String raw;
                if (args.length > 4) {
                    raw = String.join(" ", Arrays.copyOfRange(args, 4, args.length));
                } else raw = LanguageManager.getRaw("other.no-reason");

                muteManager.mute(target.getUniqueId(), duration, raw);

                String timeStr = amount + " " + unit;
                Component reason = MiniMessage.miniMessage().deserialize(raw);

                if (target.isOnline() && target.getPlayer() != null) {
                    Objects.requireNonNull(target.getPlayer()).sendMessage(LanguageManager.get(
                            "mute.messages.yj_muted",
                            Placeholder.parsed("time", timeStr),
                            Placeholder.parsed("admin", sender.getName()),
                            Placeholder.component("reason", reason)

                    ));

                    if (target.getName() == null) {
                        sender.sendMessage(LanguageManager.get("mute.command.usage"));
                        return true;
                    }

                    sender.sendMessage(LanguageManager.get("mute.messages.muted",
                            Placeholder.parsed("player", target.getName()),
                            Placeholder.parsed("time", timeStr),
                            Placeholder.component("reason", reason)
                            ));
                    Bukkit.getLogger().warning(sender.getName() + " muted " + target.getName() + " with reason + " + reason + "!");
                }
            } catch (NumberFormatException e) {
                sender.sendMessage(e.getMessage());
            }
        }
        return true;
    }
}
// By LazyCato0o
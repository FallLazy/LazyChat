package dev.falllazy.lazychat.chatSystem;

import dev.falllazy.lazychat.LazyChat;
import dev.falllazy.lazychat.api.events.MentionEvent;
import dev.falllazy.lazychat.api.events.MessageSentEvent;
import dev.falllazy.lazychat.chatSystem.configs.BlacklistConfig;
import dev.falllazy.lazychat.language.LanguageManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.platform.PlayerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class ChatListener implements Listener {
    private final LazyChat plugin;
    private final CManager chatManager;
    private LuckPerms luckPerms = null;

    private static boolean globalMute = false;

    private static final Pattern TAG_PATTERN = Pattern.compile("<(/?)([a-zA-Z0-9_\\-]+)(:[^>]*)?>");
    private static final Pattern GRADIENT_PATTERN = Pattern.compile("<(gradient|rainbow)(:[^>]*)?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern MENTION_PATTERN = Pattern.compile("@([a-zA-Z0-9_]{1,16})");

    private File banWordsFile;
    private volatile CachedBanWords cachedBanWords;

    private record CachedBanWords(long mtime, Pattern pattern, List<String> words) {}

    private final String soundKey;

    public ChatListener(LazyChat plugin, CManager chatManager) {
        this.plugin = plugin;
        this.chatManager = chatManager;
        if (plugin.getServer().getPluginManager().isPluginEnabled("LuckPerms")) {
            this.luckPerms = LuckPermsProvider.get();
        }
        final String rawKey = plugin.getConfig().getString("options.experiments.mentions.sound");
        if (rawKey == null) {
            soundKey = "minecraft:entity.experience_orb.pickup";
        } else {
            if (!rawKey.contains("minecraft:")) soundKey = "minecraft:" + rawKey.toLowerCase();
            else soundKey = rawKey.toLowerCase();
        }
    }

    @SuppressWarnings("PatternValidation")
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        if (globalMute) {
            event.setCancelled(true);
            return;
        }
        Player player = event.getPlayer();

        MiniMessage mm = MiniMessage.miniMessage();

        Component originalMessage = event.message();
        String plainText = PlainTextComponentSerializer.plainText().serialize(originalMessage);

        MessageSentEvent messageSentEvent = new MessageSentEvent(player, false, originalMessage, null);

        if (plugin.muteManager.isMuted(player.getUniqueId())) {
            player.sendMessage(LanguageManager.get("mute.messages.you_muted"));
            event.setCancelled(true);
            messageSentEvent.setMuted(true);
            return;
        }

        Chat chat = chatManager.getChatForMessage(plainText);
        if (chat == null) {
            chat = chatManager.getDefaultChat();
        }
        if (chat == null) {
            return;
        }

        if (!chat.canUse(player)) {
            player.sendMessage(LanguageManager.get("other.not-enough-rights"));
            event.setCancelled(true);
            return;
        }
        messageSentEvent.setChat(chat);

        String messageContent = plainText;
        for (String prefix : chat.prefixes()) {
            if (plainText.startsWith(prefix)) {
                messageContent = plainText.substring(prefix.length()).trim();
                break;
            }
        }
        if (messageContent.isEmpty()) {
            player.sendMessage(LanguageManager.get("other.CSEM"));
            event.setCancelled(true);
            return;
        }

        BlacklistConfig blacklist = chat.template().blacklist();
        if (blacklist.isGlobal()) {
            blacklist = getGlobalBlacklist();
        }
        if (!isMessageAllowed(player, messageContent, blacklist)) {
            player.sendMessage(LanguageManager.get("other.CUNT_cause_DNHP"));
            event.setCancelled(true);
            return;
        }

        messageContent = banWordFilter(player, Pattern.quote(messageContent), event);
        if (event.isCancelled()) {
            return;
        }

        Set<Player> mentioned = new HashSet<>();
        messageContent = applyMentions(messageContent, mentioned);

        String prompt = chat.template().prompt();
        Component formatted = mm.deserialize(prompt,
                Placeholder.parsed("m", messageContent),
                Placeholder.parsed("nickname", player.getName()),
                Placeholder.parsed("prefix", getPrefix(player)),
                Placeholder.parsed("suffix", getSuffix(player)),
                Placeholder.component("item", itemTag(player))
        );

        double cooldownSec = chat.cooldown();
        if (cooldownSec > 0) {
            if (!plugin.getChatCooldown().checkAndUpdate(player.getUniqueId(), cooldownSec)) {
                double remaining = plugin.getChatCooldown().getRemaining(player.getUniqueId(), cooldownSec);
                player.sendMessage(LanguageManager.get("other.cooldown",
                        Placeholder.parsed("seconds", String.format("%.1f", remaining))
                ));
                event.setCancelled(true);
                return;
            }
        }

        messageSentEvent.setMessageContent(formatted);

        int radius = chat.radius();
        Set<UUID> recipientIds = new HashSet<>();

        Bukkit.getPluginManager().callEvent(messageSentEvent);

        formatted = messageSentEvent.getMessageContent();

        if (messageSentEvent.isCancelled()) {
            event.setCancelled(true);
            return;
        }

        for (Player p : Bukkit.getOnlinePlayers()) {
            boolean inRange = radius == -1 || (p.getWorld().equals(player.getWorld())
                    && p.getLocation().distance(player.getLocation()) <= radius);
            if (inRange) {
                p.sendMessage(formatted);
                recipientIds.add(p.getUniqueId());
            }
        }


        if (plugin.getConfig().getBoolean("options.experiments.mentions.enabled")) {
            if (!mentioned.isEmpty()) {
                Component finalFormatted = formatted;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    for (Player target : mentioned) {
                        MentionEvent mentionEvent = new MentionEvent(player, target, finalFormatted);
                        Bukkit.getPluginManager().callEvent(mentionEvent);

                        if (mentionEvent.isCancelled()) continue;
                        if (!target.isOnline()) continue;
                        if (!recipientIds.contains(target.getUniqueId())) continue;
                        if (target.equals(player)) {
                            if (!plugin.getConfig().getBoolean("options.experiments.mentions.allow-to-self")) continue;
                        }
                        target.sendActionBar(LanguageManager.get("other.you-mentioned"));
                        Sound sound = Sound.sound(Key.key(soundKey), Sound.Source.UI, 1f, 2f);
                        target.playSound(sound);
                    }
                });
            }
        }

        if (chat.template().chatBubble().isEnabled()) {
            Chat finalChat = chat;
            String finalMessageContent = messageContent;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;

                if (plugin.getChatBubbleTools().hasBubbles(player.getUniqueId())) {
                    TextDisplay bubble = plugin.getChatBubbleTools().getBubble(player.getUniqueId());
                    plugin.getChatBubbleTools().destroyBubble(bubble);
                    createBubble(player, finalChat, mm, finalMessageContent);
                } else {
                    createBubble(player, finalChat, mm, finalMessageContent);
                }
            });
        }

        if (plugin.getConfig().getBoolean("options.enable-logging", true)) {
            plugin.getServer().getConsoleSender().sendMessage(formatted);
        }

        event.setCancelled(true);
    }

    private void createBubble(Player player, Chat chat, MiniMessage mm, String messageContent) {
        Location location = player.getLocation();
        Location bubbleLoc = new Location(location.getWorld() ,location.getX(), location.getY() + 3, location.getZ());

        Component formattedBubble = mm.deserialize(chat.template().chatBubble().getPrompt(),
                Placeholder.parsed("m", messageContent),
                Placeholder.parsed("nickname", player.getName()),
                Placeholder.parsed("prefix", getPrefix(player)),
                Placeholder.parsed("suffix", getSuffix(player)),
                Placeholder.component("item", itemTag(player))
        );

        plugin.getChatBubbleTools().createBubble(formattedBubble, bubbleLoc, player);

        Bukkit.getScheduler().runTaskLater(plugin, task -> {
            TextDisplay bubble = plugin.getChatBubbleTools().getBubble(player.getUniqueId());
            plugin.getChatBubbleTools().destroyBubble(bubble);
        }, (long) (chat.template().chatBubble().getShowTime() * 20));
    }

    private Component itemTag(Player player) {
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

    private String applyMentions(String text, Set<Player> mentionedOut) {
        Matcher matcher = MENTION_PATTERN.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            if (plugin.getConfig().getBoolean("options.experiments.mentions.enabled")) {
                String name = matcher.group(1);
                Player target = Bukkit.getPlayerExact(name);
                if (target != null && target.isOnline()) {
                    mentionedOut.add(target);
                    matcher.appendReplacement(sb, Matcher.quoteReplacement("<yellow>@" + name + "</yellow>"));
                } else {
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group()));
                }
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private BlacklistConfig getGlobalBlacklist() {
        BlacklistConfig global = new BlacklistConfig();
        global.setGlobal(true);
        global.setMinimessage(plugin.getConfig().getBoolean("blacklist.chat.minimessage", false));
        global.setGradients(plugin.getConfig().getBoolean("blacklist.chat.gradients", false));
        global.setTags(plugin.getConfig().getStringList("blacklist.chat.tags"));
        return global;
    }

    private boolean isMessageAllowed(Player player, String message, BlacklistConfig blacklist) {
        if (blacklist.isMinimessage() && hasAnyTag(message)) {
            return false;
        }
        if (blacklist.isGradients() && hasGradientTag(message)) {
            return false;
        }
        if (!player.hasPermission("l-chat.advance_format")) {
            for (String tag : blacklist.getTags()) {
                if (hasSpecificTag(message, tag)) {
                    return false;
                }
            }
        }
        return true;
    }



    private CachedBanWords getBanWords() {
        if (banWordsFile == null) {
            banWordsFile = new File(plugin.getDataFolder(), "data/ban-words.yml");
        }
        long mtime = banWordsFile.lastModified();
        CachedBanWords cache = this.cachedBanWords;
        if (cache != null && cache.mtime() == mtime) {
            return cache;
        }
        cache = loadBanWords(banWordsFile, mtime);
        this.cachedBanWords = cache;
        return cache;
    }

    private CachedBanWords loadBanWords(File file, long mtime) {
        if (!file.exists()) {
            return new CachedBanWords(mtime, null, List.of());
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        List<String> words = config.getStringList("words").stream()
                .filter(w -> w != null && !w.isEmpty())
                .distinct()
                .toList();

        if (words.isEmpty()) {
            return new CachedBanWords(mtime, null, words);
        }

        String combined = words.stream()
                .sorted((a, b) -> Integer.compare(b.length(), a.length()))
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        Pattern pattern = Pattern.compile(combined, Pattern.CASE_INSENSITIVE);
        return new CachedBanWords(mtime, pattern, words);
    }

    private String banWordFilter(Player player, String message, AsyncChatEvent event) {
        CachedBanWords banWords = getBanWords();
        if (banWords.pattern() == null) {
            return message;
        }

        boolean sendMessage = plugin.getConfig().getBoolean("ban-words.send-message");
        String type = plugin.getConfig().getString("ban-words.type", "replacement")
                .toLowerCase(Locale.ROOT);

        return switch (type) {
            case "replacement" -> {
                String replacement = Matcher.quoteReplacement(LanguageManager.getRaw("other.ban-word-replacement"));
                yield banWords.pattern().matcher(message).replaceAll(replacement);
            }
            case "cancel" -> {
                if (banWords.pattern().matcher(message).find()) {
                    event.setCancelled(true);
                    if (sendMessage) player.sendMessage(LanguageManager.get("other.banned-word"));
                }
                yield message;
            }
            case "nothing" -> {
                if (banWords.pattern().matcher(message).find() && sendMessage) {
                    player.sendMessage(LanguageManager.get("other.banned-word"));
                }
                yield message;
            }
            default -> throw new RuntimeException("Unknown type of ban-word filter: " + type);
        };
    }




    private boolean hasAnyTag(String message) {
        return TAG_PATTERN.matcher(message).find();
    }

    private boolean hasGradientTag(String message) {
        return GRADIENT_PATTERN.matcher(message).find();
    }

    private boolean hasSpecificTag(String message, String tagName) {
        Pattern pattern = Pattern.compile("<(/?)(?i:" + Pattern.quote(tagName) + ")(:[^>]*)?>");
        return pattern.matcher(message).find();
    }



    private String getPrefix(Player player) {
        if (luckPerms == null) return "";
        PlayerAdapter<Player> adapter = luckPerms.getPlayerAdapter(Player.class);
        CachedMetaData meta = adapter.getMetaData(player);
        String prefix = meta.getPrefix();
        return prefix != null ? prefix : "";
    }

    private String getSuffix(Player player) {
        if (luckPerms == null) return "";
        PlayerAdapter<Player> adapter = luckPerms.getPlayerAdapter(Player.class);
        CachedMetaData meta = adapter.getMetaData(player);
        String suffix = meta.getSuffix();
        return suffix != null ? suffix : "";
    }

    // ›— public functions

    public static void setGlobalMute(boolean muted) {
        globalMute = muted;
    }
    public static boolean isGlobalMute() {
        return globalMute;
    }
}
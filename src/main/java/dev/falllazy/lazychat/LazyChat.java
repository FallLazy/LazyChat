package dev.falllazy.lazychat;

import dev.falllazy.lazychat.api.tools.ChatBubbleTools;
import dev.falllazy.lazychat.api.tools.FeatureChecker;
import dev.falllazy.lazychat.autoMessages.AutoMessages;
import dev.falllazy.lazychat.chatSystem.CManager;
import dev.falllazy.lazychat.chatSystem.ChatListener;
import dev.falllazy.lazychat.chatSystem.CooldownThings;
import dev.falllazy.lazychat.commands.brigadier.*;
import dev.falllazy.lazychat.language.LanguageManager;
import dev.falllazy.lazychat.mute.MuteManager;
import dev.falllazy.lazychat.commands.*;
import dev.falllazy.lazychat.listeners.FormatListener;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;

public final class LazyChat extends JavaPlugin {
    public String currentVersion = this.getPluginMeta().getVersion().toLowerCase();
    public MuteManager muteManager;
    private LanguageManager lang;
    private CManager chatManager;
    private CooldownThings chatCooldown;
    private CooldownThings broadcastCooldown;
    private AutoMessages autoMessages;
    private ChatBubbleTools chatBubbleTools;

    public boolean isPatchAvailable = false;

    @Override
    public void onEnable() {
        int currentJava = Runtime.version().feature();

        if (currentJava < 17) {
            throw new RuntimeException("LazyChat requires java 17 or newer!");
        }

        Bukkit.getScheduler().runTask(this, () -> {
            Map<String, Command> knownCommands = Bukkit.getCommandMap().getKnownCommands();
            knownCommands.remove("minecraft:msg");
            knownCommands.remove("minecraft:tell");
            knownCommands.remove("minecraft:w");

            Bukkit.getOnlinePlayers().forEach(Player::updateCommands);
        });

        if (!FeatureChecker.Bubble.isSupported()) {
            getLogger().severe("Chat bubbles cannot be used because it's not supported on your server!");
        }

        InitUtil initUtil = new InitUtil(this);

        chatBubbleTools = new ChatBubbleTools(this);
        saveDefaultConfig();
        sendLog();
        initUtil.saveFiles();
        //version
        new Checker(this).getLatestVersion(latest -> {
            switch (Checker.getUpdateType(currentVersion, latest)) {
                case NONE -> getLogger().info("You're using actual version: " + currentVersion);
                case PATCH -> {
                    getLogger().warning("There's an patch (fix) for plugin: " + currentVersion + " -> " + latest);
                    getLogger().warning("Download fix: https://modrinth.com/plugin/lazychat/versions/" + latest);
                    isPatchAvailable = true;
                }
                case MINOR -> {
                    getLogger().warning("There's new update with new features: " + currentVersion + " -> " + latest);
                    getLogger().warning("Download update: https://modrinth.com/plugin/lazychat/versions/" + latest);
                }
                case MAJOR -> {
                    getLogger().warning("There's new BIG update with new features: " + currentVersion + " -> " + latest);
                    getLogger().warning("Download update: https://modrinth.com/plugin/lazychat/versions/" + latest);
                }
            }
        });
        initUtil.convertConfig();
        //language
        lang = new LanguageManager(this);
        // Mute :P
        boolean yaml = getConfig().getBoolean("options.deprecations.yamlForMute", false); // just for support
        muteManager = new MuteManager(this, yaml);

        // Auto messages
        autoMessages = new AutoMessages(this);

        // Permission
        initUtil.initPermissions();

        // commands init
        initUtil.initCmd();

        // listeners
        getServer().getPluginManager().registerEvents(new FormatListener(), this);

        // cooldowns, hehe
        chatCooldown = new CooldownThings();
        broadcastCooldown = new CooldownThings();

        // And finally, CHAT!
        if (FeatureChecker.Bubble.isSupported()) getLogger().info("Tip: You can use Chat Bubbles!");
        chatManager = new CManager(this);
        getServer().getPluginManager().registerEvents(new ChatListener(this,chatManager), this);

        // and there bstats
        int pluginId = 35362;
        new Metrics(this, pluginId);
    }
    public LanguageManager getLang() {
        return lang;
    }
    public CManager getChatManager() {
        return chatManager;
    }
    public CooldownThings getChatCooldown() {
        return chatCooldown;
    }
    public CooldownThings getBroadcastCooldown() {
        return broadcastCooldown;
    }
    public AutoMessages getAutoMessages() {
        return autoMessages;
    }
    public ChatBubbleTools getChatBubbleTools() {
        return chatBubbleTools;
    }

    private void sendLog() {
        String asciiArt = """
            ##         #####    #########  ##      ##    ######   ##      ##   #####    #########
            ##        ##   ##          ##  ##      ##   ##    ##  ##      ##  ##   ##       ##
            ##       ##     ##        ##    ##    ##    ##        ##      ## ##     ##      ##
            ##       #########       ##      ##  ##     ##        ########## #########      ##
            ##       ##     ##      ##        ####      ##        ##      ## ##     ##      ##
            ##       ##     ##     ##          ##       ##    ##  ##      ## ##     ##      ##
            ##       ##     ##    ##           ##        #    #   ##      ## ##     ##      ##
            ######## ##     ##    #########    ##        ######   ##      ## ##     ##      ##
            """;
        for (String line : asciiArt.split("\n")) {
            getServer().getConsoleSender().sendMessage(line);
        }
    }

    @Override
    public void onDisable() {
        if (muteManager != null) {
            muteManager.close();
        }
        chatBubbleTools.shutdown();
    }
}
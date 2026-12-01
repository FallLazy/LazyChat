package dev.falllazy.lazychat.chatSystem;

import dev.falllazy.lazychat.chatSystem.configs.ChatTemplate;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public record Chat(String name, List<String> prefixes, int radius, String permission,
                   ChatTemplate template, double cooldown) {

    public Chat(String name, List<String> prefixes, int radius, String permission, ChatTemplate template, double cooldown) {
        this.name = name;
        this.prefixes = prefixes != null ? prefixes : Collections.emptyList();
        this.radius = radius;
        this.permission = permission;
        this.template = template;
        this.cooldown = cooldown;
    }

    public boolean canUse(Player player) {
        return permission == null || permission.isEmpty() || player.hasPermission(permission);
    }
}
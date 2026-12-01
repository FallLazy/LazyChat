package dev.falllazy.lazychat.mute;

import dev.falllazy.lazychat.LazyChat;
import dev.falllazy.lazychat.mute.storages.MuteStorage;
import dev.falllazy.lazychat.mute.storages.SqliteMuteStorage;
import dev.falllazy.lazychat.mute.storages.YamlMuteStorage;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@SuppressWarnings("unused")
public class MuteManager {
    private final MuteStorage storage;
    private final Map<UUID, MuteInfo> mutes = new ConcurrentHashMap<>();

    public MuteManager(LazyChat plugin, boolean yaml) {
        if (yaml) {
            storage = new YamlMuteStorage(plugin);
        } else {
            storage = new SqliteMuteStorage(plugin);
        }
        reload();
    }

    public void reload() {
        mutes.clear();
        Map<UUID, MuteInfo> loaded = storage.loadMutes();
        loaded.entrySet().removeIf(entry -> System.currentTimeMillis() > entry.getValue().expiry());
        mutes.putAll(loaded);
    }

    public void mute(UUID uuid, long durationMillis, String reason) {
        long expiry = System.currentTimeMillis() + durationMillis;
        MuteInfo info = new MuteInfo(expiry, reason);
        mutes.put(uuid, info);
        storage.saveMute(uuid, info);
    }

    public void unmute(UUID uuid) {
        mutes.remove(uuid);
        storage.removeMute(uuid);
    }

    public boolean isMuted(UUID uuid) {
        MuteInfo info = mutes.get(uuid);
        if (info == null) return false;
        if (System.currentTimeMillis() > info.expiry()) {
            unmute(uuid); // автоматическое снятие, дапс
            return false;
        }
        return true;
    }

    public String getMuteReason(UUID uuid) {
        MuteInfo info = mutes.get(uuid);
        if (info == null) return null;
        if (System.currentTimeMillis() > info.expiry()) {
            unmute(uuid);
            return null;
        }
        return info.reason();
    }

    public long getMuteExpiry(UUID uuid) {
        MuteInfo info = mutes.get(uuid);
        if (info == null) return -1;
        if (System.currentTimeMillis() > info.expiry()) {
            unmute(uuid);
            return -1;
        }
        return info.expiry();
    }

    public void close() {
        storage.close();
    }
}
package dev.falllazy.lazychat.mute.storages;

import dev.falllazy.lazychat.mute.MuteInfo;
import java.util.Map;
import java.util.UUID;

@SuppressWarnings("unused")
public interface MuteStorage {
    Map<UUID, MuteInfo> loadMutes();

    void saveMute(UUID uuid, MuteInfo info);

    void removeMute(UUID uuid);

    boolean isMuted(UUID uuid);

    MuteInfo getMuteInfo(UUID uuid);

    void close();
}
package dev.falllazy.lazychat.api.tools;

import org.bukkit.entity.Player;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class FeatureChecker {
    private FeatureChecker() {}
    public static class Bubble {
        private Bubble() {}
        public static boolean isSupported() {
            try {
                Class.forName(
                        "org.bukkit.entity.TextDisplay",
                        false,
                        FeatureChecker.class.getClassLoader()
                );

                return true;
            } catch (ClassNotFoundException e) {
                return false;
            }
        }
    }
    public static class Protocol {
        private Protocol() {}
        public static boolean isSupported() {
            try {
                Player.class.getMethod("getProtocolVersion");
                return true;
            } catch (NoSuchMethodException e) {
                return false;
            }
        }
    }
    public static class Dialogs {
        private Dialogs() {}
        public static boolean isSupported() {
            try {
                Class.forName(
                        "io.papermc.paper.dialog.Dialog",
                        false,
                        FeatureChecker.class.getClassLoader()
                );
                return true;
            } catch (ClassNotFoundException e) {
                return false;
            }
        }
        public static boolean isSupportedByPlayer(Player player) {
            if (Protocol.isSupported()) {
                try {
                    Method method = player.getClass().getMethod("getProtocolVersion");
                    int protocolVer = (int) method.invoke(player);
                    return protocolVer >= 772;
                } catch (IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
                    throw new RuntimeException(e);
                }
            }
            return false;
        }
    }
}

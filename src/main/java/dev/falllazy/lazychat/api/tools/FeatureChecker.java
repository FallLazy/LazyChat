package dev.falllazy.lazychat.api.tools;

public class FeatureChecker {
    public static class Bubble {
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
}

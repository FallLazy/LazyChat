package dev.falllazy.lazychat;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Checker {
    private final JavaPlugin plugin;
    private static final String MODRINTH_SLUG = "lazychat";

    private static final Pattern VERSION_PATTERN =
            Pattern.compile("(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?");

    public Checker(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void getLatestVersion(Consumer<String> consumer) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String baseUrl = "https://api.modrinth.com/v2/project/" + MODRINTH_SLUG + "/version";
                String query = "?loaders=" + URLEncoder.encode("[\"paper\"]", StandardCharsets.UTF_8);
                URL url = new URI(baseUrl + query).toURL();

                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("User-Agent",
                        "LazyCat0/LazyChat/" + plugin.getPluginMeta().getVersion()
                                + " (LazyCat.de@proton.me)");

                if (connection.getResponseCode() == 200) {
                    try (InputStreamReader reader = new InputStreamReader(connection.getInputStream())) {
                        JsonArray jsonArray = JsonParser.parseReader(reader).getAsJsonArray();

                        if (jsonArray.isEmpty()) {
                            plugin.getLogger().warning("No versions found for project " + MODRINTH_SLUG);
                            connection.disconnect();
                            return;
                        }

                        String latestVersion = null;
                        for (int i = 0; i < jsonArray.size(); i++) {
                            String v = jsonArray.get(i).getAsJsonObject()
                                    .get("version_number").getAsString();
                            if (latestVersion == null || compareVersions(latestVersion, v) < 0) {
                                latestVersion = v;
                            }
                        }

                        if (latestVersion != null) {
                            consumer.accept(latestVersion);
                        }
                    }
                } else {
                    plugin.getLogger().warning("Cannot check for updates. HTTP Code: "
                            + connection.getResponseCode());
                }
                connection.disconnect();
            } catch (Exception e) {
                plugin.getLogger().warning("Cannot check for updates: " + e.getMessage());
            }
        });
    }

    public static int compareVersions(String v1, String v2) {
        int[] a = parseVersion(v1);
        int[] b = parseVersion(v2);
        for (int i = 0; i < 3; i++) {
            int cmp = Integer.compare(a[i], b[i]);
            if (cmp != 0) return cmp;
        }
        return 0;
    }

    private static int[] parseVersion(String version) {
        int[] parts = {0, 0, 0};
        if (version == null) return parts;

        Matcher matcher = VERSION_PATTERN.matcher(version);
        if (matcher.find()) {
            parts[0] = Integer.parseInt(matcher.group(1));
            if (matcher.group(2) != null) parts[1] = Integer.parseInt(matcher.group(2));
            if (matcher.group(3) != null) parts[2] = Integer.parseInt(matcher.group(3));
        }
        return parts;
    }

    public static UpdateType getUpdateType(String current, String latest) {
        int[] c = parseVersion(current);
        int[] l = parseVersion(latest);
        int cmp = compareVersions(current, latest);
        if (cmp == 0) return UpdateType.NONE;
        if (l[0] != c[0]) return UpdateType.MAJOR;
        if (l[1] != c[1]) return UpdateType.MINOR;
        return UpdateType.PATCH;
    }

    public enum UpdateType {
        NONE,      // equal
        PATCH,     // major.minor same, patch different
        MINOR,     // major same, minor different
        MAJOR      // major different
    }
}
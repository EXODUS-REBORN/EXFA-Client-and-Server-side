package ru.vedamirs.exfa.browser;

import java.net.URI;
import java.util.Locale;

public final class SiteAddress {
    private static volatile String origin = "https://vedamirs-support.ru";
    private static volatile String host = "vedamirs-support.ru";

    private SiteAddress() {
    }

    public static void apply(String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        String value = raw.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            value = "https://" + value;
        }
        try {
            URI uri = URI.create(value);
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                return;
            }
            String normalized = uri.getHost().toLowerCase(Locale.ROOT);
            if (normalized.endsWith(".")) {
                normalized = normalized.substring(0, normalized.length() - 1);
            }
            int port = uri.getPort();
            origin = uri.getScheme() + "://" + normalized + (port > 0 ? ":" + port : "");
            host = normalized;
        } catch (IllegalArgumentException exception) {
            // Keep the previous address when the server sends something unreadable.
        }
    }

    public static String origin() {
        return origin;
    }

    public static String host() {
        return host;
    }

    public static String home() {
        return origin + "/minecraft/";
    }

    public static String skin() {
        return origin + "/profile/?tab=skin";
    }

    public static String profile(java.util.UUID uuid) {
        return origin + "/minecraft/players/" + uuid + "/";
    }

    public static String inventory(java.util.UUID uuid) {
        return origin + "/minecraft/inventories/now/?uuid=" + uuid;
    }
}

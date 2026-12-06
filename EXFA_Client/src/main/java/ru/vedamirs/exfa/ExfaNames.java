package ru.vedamirs.exfa;

import java.util.Locale;
import java.util.Set;

public final class ExfaNames {
    private static final Set<String> SHORT = Set.of(
            "tp", "tphere", "back", "heal", "feed", "god", "fly", "speed", "vanish", "server", "gamemode",
            "time", "weather");

    private ExfaNames() {
    }

    public static String line(String command) {
        String trimmed = command.trim();
        if (trimmed.isEmpty()) {
            return trimmed;
        }
        int space = trimmed.indexOf(' ');
        String head = space < 0 ? trimmed : trimmed.substring(0, space);
        String lower = head.toLowerCase(Locale.ROOT);
        if (lower.startsWith("exfa:") || SHORT.contains(lower)) {
            return trimmed;
        }
        return "exfa:" + trimmed;
    }
}

package ru.vedamirs.exfa;

import java.util.Locale;
import java.util.OptionalLong;

public final class Durations {
    private Durations() {
    }

    public static OptionalLong parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return OptionalLong.empty();
        }
        String text = raw.trim().toLowerCase(Locale.ROOT);
        char suffix = text.charAt(text.length() - 1);
        String number;
        long factor;
        if (Character.isLetter(suffix)) {
            number = text.substring(0, text.length() - 1).trim();
            factor = switch (suffix) {
                case 's' -> 1000L;
                case 'm' -> 60_000L;
                case 'h' -> 3_600_000L;
                case 'd' -> 86_400_000L;
                case 'y' -> 365L * 86_400_000L;
                default -> throw new IllegalArgumentException(raw);
            };
        } else {
            number = text;
            factor = 60_000L;
        }
        double value = Double.parseDouble(number.replace(',', '.'));
        return OptionalLong.of((long) (value * factor));
    }
}

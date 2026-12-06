package ru.vedamirs.exfa;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Inspection {
    public record Active(String id, int seconds, int level) {
    }

    public record Stack(String id, int count) {
    }

    private static String name = "";
    private static boolean ender;
    private static double hearts = 10.0D;
    private static double maxHearts = 10.0D;
    private static int food = 20;
    private static int armor;
    private static final List<Active> effects = new ArrayList<>();
    private static final Map<Integer, Stack> items = new LinkedHashMap<>();
    private static int revision;
    private static String error = "";

    private Inspection() {
    }

    public static void request(String player, boolean enderChest) {
        if (player == null || player.isBlank()) {
            return;
        }
        InspectPayload.send(enderChest ? "ender" : "inv", player.trim());
    }

    public static void accept(String text) {
        effects.clear();
        items.clear();
        error = "";
        if (text == null || text.isBlank() || text.startsWith("missing")) {
            error = "Игрок не найден";
            revision++;
            return;
        }
        if (text.startsWith("error")) {
            error = text.length() > 6 ? text.substring(6).trim() : "Не удалось прочитать";
            revision++;
            return;
        }
        for (String line : text.split("\n")) {
            String[] parts = line.trim().split(" ");
            if (parts.length == 0) {
                continue;
            }
            switch (parts[0]) {
                case "name" -> name = parts.length > 1 ? parts[1] : name;
                case "hearts" -> hearts = number(parts, 1, hearts);
                case "max" -> maxHearts = number(parts, 1, maxHearts);
                case "food" -> food = (int) Math.round(number(parts, 1, food));
                case "armor" -> armor = (int) Math.round(number(parts, 1, armor));
                case "effect" -> {
                    if (parts.length >= 4) {
                        effects.add(new Active(parts[1], (int) Math.round(number(parts, 2, 0)), (int) Math.round(number(parts, 3, 1))));
                    }
                }
                case "item" -> {
                    if (parts.length >= 4) {
                        int slot = (int) Math.round(number(parts, 1, -1));
                        int count = (int) Math.round(number(parts, 3, 1));
                        if (slot >= 0 && count > 0) {
                            items.put(slot, new Stack(parts[2], count));
                        }
                    }
                }
                default -> {
                }
            }
        }
        revision++;
    }

    public static String name() {
        return name;
    }

    public static void watch(String player, boolean enderChest) {
        name = player == null ? "" : player;
        ender = enderChest;
    }

    public static boolean ender() {
        return ender;
    }

    public static double hearts() {
        return hearts;
    }

    public static double maxHearts() {
        return maxHearts;
    }

    public static int food() {
        return food;
    }

    public static int armor() {
        return armor;
    }

    public static List<Active> effects() {
        return effects;
    }

    public static Stack item(int slot) {
        return items.get(slot);
    }

    public static int revision() {
        return revision;
    }

    public static String error() {
        return error;
    }

    public static String numberText(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.05D) {
            return Integer.toString((int) Math.rint(value));
        }
        return String.format(Locale.US, "%.1f", value);
    }

    private static double number(String[] parts, int index, double fallback) {
        if (index >= parts.length) {
            return fallback;
        }
        try {
            return Double.parseDouble(parts[index]);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}

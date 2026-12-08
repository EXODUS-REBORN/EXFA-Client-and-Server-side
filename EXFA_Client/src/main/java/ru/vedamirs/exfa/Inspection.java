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

    public record Attr(String key, double base, double value) {
    }

    private static String name = "";
    private static boolean ender;
    private static double hearts = 10.0D;
    private static double maxHearts = 10.0D;
    private static int food = 20;
    private static int armor;
    private static int walk = 1;
    private static int fly = 1;
    private static final List<Active> effects = new ArrayList<>();
    private static final Map<Integer, Stack> items = new LinkedHashMap<>();
    private static final Map<Integer, Stack> self = new LinkedHashMap<>();
    private static final List<Attr> attributes = new ArrayList<>();
    private static String holdId = "";
    private static int holdCount;
    private static String editId = "";
    private static int editCount;
    private static String editName = "";
    private static String editLore = "";
    private static String editSnbt = "";
    private static int revision;
    private static String error = "";

    private Inspection() {
    }

    public static void request(String player, boolean enderChest, boolean selfEnder, String server) {
        if (player == null || player.isBlank()) {
            return;
        }
        String view = (enderChest ? "ender" : "inv") + (selfEnder ? "+ender" : "+inv");
        if (server != null && !server.isBlank()) {
            view = server.trim() + "|" + view;
        }
        InspectPayload.send(view, player.trim());
    }

    public static void accept(String text) {
        effects.clear();
        items.clear();
        self.clear();
        attributes.clear();
        holdId = "";
        holdCount = 0;
        editId = "";
        editCount = 0;
        editName = "";
        editLore = "";
        editSnbt = "";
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
                case "walk" -> walk = (int) Math.round(number(parts, 1, walk));
                case "fly" -> fly = (int) Math.round(number(parts, 1, fly));
                case "effect" -> {
                    if (parts.length >= 4) {
                        effects.add(new Active(parts[1], (int) Math.round(number(parts, 2, 0)), (int) Math.round(number(parts, 3, 1))));
                    }
                }
                case "item" -> putStack(items, parts);
                case "self" -> putStack(self, parts);
                case "attr" -> {
                    if (parts.length >= 4) {
                        attributes.add(new Attr(parts[1], number(parts, 2, 0), number(parts, 3, 0)));
                    }
                }
                case "hold" -> {
                    if (parts.length >= 3 && !"none".equals(parts[1])) {
                        holdId = parts[1];
                        holdCount = (int) Math.round(number(parts, 2, 1));
                    }
                }
                case "edit" -> {
                    if (parts.length >= 3 && !"none".equals(parts[1])) {
                        editId = parts[1];
                        editCount = (int) Math.round(number(parts, 2, 1));
                    }
                }
                case "editname" -> editName = rest(line);
                case "editlore" -> editLore = rest(line);
                case "editsnbt" -> editSnbt = rest(line);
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

    public static int walk() {
        return Math.max(1, Math.min(10, walk));
    }

    public static int fly() {
        return Math.max(1, Math.min(10, fly));
    }

    public static List<Active> effects() {
        return effects;
    }

    public static Stack item(int slot) {
        return items.get(slot);
    }

    public static Stack self(int slot) {
        return self.get(slot);
    }

    public static List<Attr> attributes() {
        return attributes;
    }

    public static String holdId() {
        return holdId;
    }

    public static int holdCount() {
        return holdCount;
    }

    public static String editId() {
        return editId;
    }

    public static int editCount() {
        return editCount;
    }

    public static String editName() {
        return editName;
    }

    public static String editLore() {
        return editLore;
    }

    public static String editSnbt() {
        return editSnbt;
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

    private static String rest(String line) {
        int space = line.indexOf(' ');
        return space < 0 ? "" : line.substring(space + 1).trim();
    }

    private static void putStack(Map<Integer, Stack> target, String[] parts) {
        if (parts.length < 4) {
            return;
        }
        int slot = (int) Math.round(number(parts, 1, -1));
        int count = (int) Math.round(number(parts, 3, 1));
        if (slot >= 0 && count > 0) {
            target.put(slot, new Stack(parts[2], count));
        }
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

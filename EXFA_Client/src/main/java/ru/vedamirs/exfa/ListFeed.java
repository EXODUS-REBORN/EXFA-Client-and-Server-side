package ru.vedamirs.exfa;

import java.util.ArrayList;
import java.util.List;

public final class ListFeed {
    private static String kind = "";
    private static final List<String> lines = new ArrayList<>();

    private ListFeed() {
    }

    public static void accept(String text) {
        lines.clear();
        kind = "";
        if (text == null || text.isBlank()) {
            return;
        }
        String[] rows = text.split("\n");
        if (rows.length > 0 && rows[0].startsWith("list ")) {
            kind = rows[0].substring(5).trim();
        }
        for (int i = 1; i < rows.length; i++) {
            if (!rows[i].isBlank()) {
                lines.add(rows[i]);
            }
        }
    }

    public static String kind() {
        return kind;
    }

    public static List<String> lines() {
        return lines;
    }
}

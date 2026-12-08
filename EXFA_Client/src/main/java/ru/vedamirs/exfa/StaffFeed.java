package ru.vedamirs.exfa;

import java.util.ArrayList;
import java.util.List;

public final class StaffFeed {
    private static String kind = "";
    private static final List<String> lines = new ArrayList<>();
    private static String pageLabel = "";

    private StaffFeed() {
    }

    public static void accept(String text) {
        lines.clear();
        kind = "";
        pageLabel = "";
        if (text == null || text.isBlank()) {
            return;
        }
        String[] rows = text.split("\n");
        if (rows.length > 0 && rows[0].startsWith("feed ")) {
            kind = rows[0].substring(5).trim();
        }
        for (int i = 1; i < rows.length; i++) {
            String row = rows[i];
            if (row.startsWith("страница ")) {
                pageLabel = row;
            } else if (!row.isBlank()) {
                lines.add(row);
            }
        }
    }

    public static List<String> lines() {
        return lines;
    }

    public static String pageLabel() {
        return pageLabel;
    }

    public static String kind() {
        return kind;
    }

    public static void requestLog(int page) {
        InspectPayload.send("log", Integer.toString(Math.max(1, page)));
    }

    public static void requestChat(String name, int page) {
        if (name == null || name.isBlank()) {
            return;
        }
        InspectPayload.send("chat", name.trim() + " " + Math.max(1, page));
    }

    public static void requestAdmin(int page) {
        InspectPayload.send("admin", Integer.toString(Math.max(1, page)));
    }

    public static void requestCore(boolean rollback, String user, int seconds, int radius) {
        if (user == null || user.isBlank()) {
            return;
        }
        InspectPayload.send(rollback ? "rollback" : "co", user.trim() + " " + Math.max(1, seconds) + " " + Math.max(0, radius));
    }
}

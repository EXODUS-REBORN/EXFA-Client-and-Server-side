package ru.vedamirs.exfa;

import java.util.ArrayList;
import java.util.List;

public final class ListedWarps {
    public record Warp(String name, String server, String world, double x, double y, double z) {
        public String label() {
            return name;
        }

        public boolean local(String here) {
            return server == null || server.isBlank() || here == null || here.isBlank() || server.equalsIgnoreCase(here);
        }
    }

    private static volatile List<Warp> warps = List.of();

    private ListedWarps() {
    }

    public static void set(List<String> next) {
        List<Warp> parsed = new ArrayList<>();
        for (String raw : next) {
            Warp warp = parse(raw);
            if (warp != null) {
                parsed.add(warp);
            }
        }
        warps = List.copyOf(parsed);
    }

    public static List<Warp> details() {
        return warps;
    }

    public static List<String> get() {
        List<String> names = new ArrayList<>(warps.size());
        for (Warp warp : warps) {
            names.add(warp.name());
        }
        return names;
    }

    private static Warp parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String[] parts = raw.split("\\|", -1);
        if (parts.length < 6) {
            return new Warp(raw, "", "", 0, 0, 0);
        }
        try {
            return new Warp(
                    parts[0],
                    parts[1],
                    parts[2],
                    Double.parseDouble(parts[3]),
                    Double.parseDouble(parts[4]),
                    Double.parseDouble(parts[5]));
        } catch (NumberFormatException exception) {
            return new Warp(parts[0], parts[1], parts[2], 0, 0, 0);
        }
    }
}

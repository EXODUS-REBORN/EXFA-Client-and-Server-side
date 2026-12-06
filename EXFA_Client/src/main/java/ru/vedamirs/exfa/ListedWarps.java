package ru.vedamirs.exfa;

import java.util.List;

public final class ListedWarps {
    private static volatile List<String> names = List.of();

    private ListedWarps() {
    }

    public static void set(List<String> next) {
        names = List.copyOf(next);
    }

    public static List<String> get() {
        return names;
    }
}

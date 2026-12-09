package ru.vedamirs.exfa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ListedPlayers {
    public record Person(String name, boolean online, String server, Double x, Double y, Double z) {
        public Person(String name, boolean online) {
            this(name, online, "", null, null, null);
        }

        public Person(String name, boolean online, String server) {
            this(name, online, server, null, null, null);
        }

        public Person withPos(double x, double y, double z) {
            return new Person(name, online, server, x, y, z);
        }
    }

    private static volatile List<Person> people = List.of();
    private static volatile boolean loaded;
    private static volatile String here = "";

    private ListedPlayers() {
    }

    public static void set(List<Person> incoming) {
        if (incoming.isEmpty()) {
            loaded = true;
            return;
        }
        Map<String, Person> byName = new LinkedHashMap<>();
        for (Person person : people) {
            byName.put(key(person.name), person);
        }
        for (Person person : incoming) {
            if (person.name == null || person.name.isBlank()) {
                continue;
            }
            byName.put(key(person.name), person);
        }
        people = sort(byName);
        loaded = true;
    }

    public static void mergeOnline(List<String> onlineNames) {
        Map<String, Person> byName = new LinkedHashMap<>();
        for (Person person : people) {
            byName.put(key(person.name), person);
        }
        for (String name : onlineNames) {
            if (name == null || name.isBlank()) {
                continue;
            }
            Person previous = byName.get(key(name));
            if (previous == null || !previous.online) {
                String server = previous == null ? "" : previous.server;
                byName.put(key(name), new Person(name, true, server));
            }
        }
        people = sort(byName);
        loaded = true;
    }

    public static void applyPositions(Map<String, double[]> positions) {
        if (positions == null || positions.isEmpty()) {
            return;
        }
        Map<String, Person> byName = new LinkedHashMap<>();
        for (Person person : people) {
            double[] pos = positions.get(key(person.name));
            if (pos != null) {
                byName.put(key(person.name), person.withPos(pos[0], pos[1], pos[2]));
            } else {
                byName.put(key(person.name), person);
            }
        }
        people = sort(byName);
    }

    public static List<Person> get() {
        return people;
    }

    public static boolean loaded() {
        return loaded;
    }

    public static Boolean online(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        for (Person person : people) {
            if (person.name.equalsIgnoreCase(name)) {
                return person.online;
            }
        }
        return null;
    }

    public static void here(String name) {
        here = name == null ? "" : name;
    }

    public static String here() {
        return here;
    }

    public static List<String> servers() {
        java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>();
        if (!here.isBlank()) {
            names.add(here);
        }
        for (Person person : people) {
            if (person.server() == null || person.server().isBlank()) {
                continue;
            }
            for (String part : person.server().split(",")) {
                if (!part.isBlank()) {
                    names.add(part.trim());
                }
            }
        }
        return new ArrayList<>(names);
    }

    private static List<Person> sort(Map<String, Person> byName) {
        List<Person> next = new ArrayList<>(byName.values());
        next.sort(Comparator
                .comparing((Person person) -> !person.online)
                .thenComparing(person -> person.name.toLowerCase(Locale.ROOT)));
        return List.copyOf(next);
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}

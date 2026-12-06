package ru.vedamirs.exfa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ListedPlayers {
    public record Person(String name, boolean online) {
    }

    private static volatile List<Person> people = List.of();
    private static volatile boolean loaded;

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
                byName.put(key(name), new Person(name, true));
            }
        }
        people = sort(byName);
        loaded = true;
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

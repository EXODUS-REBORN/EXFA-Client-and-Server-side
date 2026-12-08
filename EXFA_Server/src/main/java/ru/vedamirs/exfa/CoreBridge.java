package ru.vedamirs.exfa;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class CoreBridge {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM HH:mm").withZone(ZoneId.systemDefault());

    private CoreBridge() {
    }

    public static String lookup(Player admin, String user, int seconds, int radius) {
        File database = database();
        if (database == null) {
            return "feed co\nБаза CoreProtect не найдена";
        }
        StringBuilder text = new StringBuilder("feed co\n");
        text.append("файл ").append(database.getPath()).append('\n');
        long since = System.currentTimeMillis() / 1000L - Math.max(1, seconds);
        String sql = """
                SELECT b.time, u.user, b.action, b.rolled_back, b.x, b.y, b.z
                FROM co_block b
                JOIN co_user u ON b.user = u.rowid
                WHERE lower(u.user) = lower(?) AND b.time >= ?
                ORDER BY b.time DESC
                LIMIT 40
                """;
        try (Connection connection = open(database);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user);
            statement.setLong(2, since);
            try (ResultSet rows = statement.executeQuery()) {
                int shown = 0;
                while (rows.next()) {
                    if (radius > 0 && admin.getLocation().getWorld() != null) {
                        double dx = rows.getInt("x") - admin.getLocation().getBlockX();
                        double dy = rows.getInt("y") - admin.getLocation().getBlockY();
                        double dz = rows.getInt("z") - admin.getLocation().getBlockZ();
                        if (dx * dx + dy * dy + dz * dz > (double) radius * radius) {
                            continue;
                        }
                    }
                    shown++;
                    text.append(TIME.format(Instant.ofEpochSecond(rows.getLong("time"))))
                            .append(" | ")
                            .append(rows.getString("user"))
                            .append(" | ")
                            .append(actionName(rows.getInt("action")))
                            .append(rows.getInt("rolled_back") == 1 ? " (откат)" : "")
                            .append(" | ")
                            .append(rows.getInt("x")).append(' ')
                            .append(rows.getInt("y")).append(' ')
                            .append(rows.getInt("z"))
                            .append('\n');
                }
                if (shown == 0) {
                    text.append("Записей нет");
                }
            }
        } catch (Exception exception) {
            text.append("Не прочиталось: ").append(exception.getMessage());
        }
        return text.toString();
    }

    public static String rollback(Player admin, String user, int seconds, int radius) {
        File database = database();
        String path = database == null ? "база не найдена" : database.getPath();
        String api = callApi(admin, user, seconds, radius, "performRollback");
        return "feed co\nфайл " + path + "\n" + api;
    }

    public static File database() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("CoreProtect");
        if (plugin == null) {
            return null;
        }
        File folder = plugin.getDataFolder();
        File modern = new File(folder, "database.db");
        if (modern.isFile()) {
            return modern;
        }
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".db"));
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    return file;
                }
            }
        }
        return null;
    }

    private static Connection open(File database) throws Exception {
        Class.forName("org.sqlite.JDBC");
        return DriverManager.getConnection("jdbc:sqlite:" + database.getAbsolutePath());
    }

    private static String callApi(Player admin, String user, int seconds, int radius, String methodName) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("CoreProtect");
        if (plugin == null || !plugin.isEnabled()) {
            return "CoreProtect не установлен";
        }
        try {
            Object api = plugin.getClass().getMethod("getAPI").invoke(plugin);
            var method = api.getClass().getMethod(
                    methodName,
                    int.class,
                    List.class,
                    List.class,
                    List.class,
                    List.class,
                    List.class,
                    int.class,
                    Location.class
            );
            Object raw = method.invoke(
                    api,
                    Math.max(1, seconds),
                    List.of(user),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    Math.max(0, radius),
                    admin.getLocation()
            );
            if (raw instanceof List<?> rows) {
                return rows.isEmpty() ? "Откат: записей нет" : "Откат: " + rows.size() + " записей";
            }
            return "Откат: " + raw;
        } catch (ReflectiveOperationException exception) {
            Throwable cause = exception.getCause() == null ? exception : exception.getCause();
            return "Откат не записан: " + cause.getMessage();
        }
    }

    private static String actionName(int action) {
        return switch (action) {
            case 0 -> "сломал";
            case 1 -> "поставил";
            case 2 -> "нажал";
            case 3 -> "контейнер";
            default -> "действие " + action;
        };
    }
}

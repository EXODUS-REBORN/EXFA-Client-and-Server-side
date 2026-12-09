package ru.vedamirs.exfa.map;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.vedamirs.exfa.ListedPlayers;
import ru.vedamirs.exfa.ListedWarps;

/**
 * Soft integration with Xaero Minimap / JourneyMap via reflection.
 * Without those mods this class does nothing.
 */
public final class MapBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("exfa-map");
    private static boolean xaeroTried;
    private static boolean xaeroReady;
    private static boolean journeyTried;
    private static boolean journeyReady;
    private static int revision = -1;

    private MapBridge() {
    }

    public static void invalidate() {
        revision = -1;
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        int next = ListedWarps.details().hashCode() * 31 + ListedPlayers.get().hashCode() + ListedPlayers.here().hashCode();
        if (next == revision) {
            return;
        }
        revision = next;
        syncXaero(minecraft);
        syncJourney(minecraft);
    }

    private static void syncXaero(Minecraft minecraft) {
        ensureXaero();
        if (!xaeroReady) {
            return;
        }
        try {
            Class<?> modules = Class.forName("xaero.hud.minimap.BuiltInHudModules");
            Object minimap = modules.getField("MINIMAP").get(null);
            Object session = minimap.getClass().getMethod("getCurrentSession").invoke(minimap);
            if (session == null) {
                return;
            }
            Object worldManager = session.getClass().getMethod("getWorldManager").invoke(session);
            Object world = worldManager.getClass().getMethod("getCurrentWorld").invoke(worldManager);
            if (world == null) {
                return;
            }
            Object set = world.getClass().getMethod("getWaypointSet", String.class).invoke(world, "EXFA");
            if (set == null) {
                world.getClass().getMethod("addWaypointSet", String.class).invoke(world, "EXFA");
                set = world.getClass().getMethod("getWaypointSet", String.class).invoke(world, "EXFA");
            }
            if (set == null) {
                return;
            }
            Method clear = findMethod(set.getClass(), "clear");
            if (clear != null) {
                clear.invoke(set);
            } else {
                Method list = findMethod(set.getClass(), "getWaypoints");
                if (list != null) {
                    Object waypoints = list.invoke(set);
                    if (waypoints instanceof java.util.Collection<?> collection) {
                        collection.clear();
                    }
                }
            }
            Class<?> waypointClass = Class.forName("xaero.common.minimap.waypoints.Waypoint");
            Class<?> colorClass = Class.forName("xaero.common.minimap.waypoints.WaypointColor");
            Class<?> purposeClass = Class.forName("xaero.hud.minimap.waypoint.WaypointPurpose");
            Object gray = colorClass.getMethod("fromIndex", int.class).invoke(null, 8);
            Object green = colorClass.getMethod("fromIndex", int.class).invoke(null, 2);
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object purpose = Enum.valueOf((Class) purposeClass, "NORMAL");
            Constructor<?> ctor = waypointClass.getConstructor(int.class, int.class, int.class, String.class, String.class, colorClass, purposeClass);
            Method add = set.getClass().getMethod("add", waypointClass);
            String here = ListedPlayers.here();
            String dim = minecraft.level.dimension().identifier().getPath();
            for (ListedWarps.Warp warp : ListedWarps.details()) {
                if (warp.world() != null && !warp.world().isBlank() && !sameWorld(warp.world(), dim)) {
                    continue;
                }
                boolean local = warp.local(here);
                Object color = local ? green : gray;
                String name = local ? warp.name() : warp.name() + " [" + warp.server() + "]";
                String initial = initials(name);
                Object wp = ctor.newInstance((int) Math.floor(warp.x()), (int) Math.floor(warp.y()), (int) Math.floor(warp.z()), name, initial, color, purpose);
                add.invoke(set, wp);
            }
            Object blue = colorClass.getMethod("fromIndex", int.class).invoke(null, 1);
            for (ListedPlayers.Person person : ListedPlayers.get()) {
                if (!person.online() || person.x() == null || person.y() == null || person.z() == null) {
                    continue;
                }
                String server = person.server() == null ? "" : person.server().split(",")[0].trim();
                if (!server.isBlank() && !here.isBlank() && !server.equalsIgnoreCase(here)) {
                    continue;
                }
                String label = server.isBlank() ? person.name() : person.name() + " · " + server;
                Object wp = ctor.newInstance(
                        (int) Math.floor(person.x()),
                        (int) Math.floor(person.y()),
                        (int) Math.floor(person.z()),
                        label,
                        initials(person.name()),
                        blue,
                        purpose);
                add.invoke(set, wp);
            }
            try {
                Object support = Class.forName("xaero.common.mods.SupportMods").getField("xaeroMinimap").get(null);
                support.getClass().getMethod("requestWaypointsRefresh").invoke(support);
            } catch (ReflectiveOperationException ignored) {
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            xaeroReady = false;
            LOGGER.debug("Xaero sync failed", exception);
        }
    }

    private static void syncJourney(Minecraft ignored) {
        ensureJourney();
        // JourneyMap: soft detect only; teleport goes through exfa:asktp.
    }

    private static void ensureXaero() {
        if (xaeroTried) {
            return;
        }
        xaeroTried = true;
        try {
            Class.forName("xaero.hud.minimap.BuiltInHudModules");
            Class.forName("xaero.common.minimap.waypoints.Waypoint");
            xaeroReady = true;
            LOGGER.info("EXFA: Xaero Minimap integration enabled. Set teleport command to: exfa:asktp %x% %y% %z%");
        } catch (ClassNotFoundException exception) {
            xaeroReady = false;
        }
    }

    private static void ensureJourney() {
        if (journeyTried) {
            return;
        }
        journeyTried = true;
        try {
            Class.forName("journeymap.client.JourneymapClient");
            journeyReady = true;
            LOGGER.info("EXFA: JourneyMap detected. Prefer teleport command: exfa:asktp %x% %y% %z%");
        } catch (ClassNotFoundException exception) {
            journeyReady = false;
        }
    }

    private static boolean sameWorld(String warpWorld, String dimPath) {
        String left = warpWorld.toLowerCase(Locale.ROOT);
        String right = dimPath.toLowerCase(Locale.ROOT);
        if (left.equals(right) || left.endsWith(right) || right.endsWith(left)) {
            return true;
        }
        if ((left.contains("nether") || left.contains("the_nether")) && right.contains("nether")) {
            return true;
        }
        if ((left.contains("end") || left.contains("the_end")) && right.contains("end")) {
            return true;
        }
        return (left.equals("world") || left.equals("overworld") || left.equals("minecraft:overworld"))
                && (right.equals("overworld") || right.isBlank());
    }

    private static String initials(String name) {
        String clean = name.replaceAll("[^A-Za-z0-9А-Яа-я]", "");
        if (clean.isEmpty()) {
            return "E";
        }
        return clean.substring(0, Math.min(2, clean.length())).toUpperCase(Locale.ROOT);
    }

    private static Method findMethod(Class<?> type, String name) {
        for (Method method : type.getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == 0) {
                return method;
            }
        }
        return null;
    }
}

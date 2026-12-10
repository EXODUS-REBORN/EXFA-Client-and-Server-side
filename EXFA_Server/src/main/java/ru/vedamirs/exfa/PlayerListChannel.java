package ru.vedamirs.exfa;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

public final class PlayerListChannel implements PluginMessageListener {
    public static final String CHANNEL = "exfa:players";

    private final ExfaPlugin plugin;

    public PlayerListChannel(ExfaPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, CHANNEL, this);
    }

    public void pushOnlineStaff() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (staff(player)) {
                deliver(player);
            }
        }
    }

    private void deliver(Player player) {
        if (!plugin.isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            if (!plugin.isEnabled()) {
                return;
            }
            List<NamedPlayer> people = new ArrayList<>();
            try {
                people.addAll(collectOffline());
            } catch (RuntimeException exception) {
                plugin.getLogger().warning("Offline player list was not read: " + exception.getMessage());
            }
            finishList(player, people, false);
        });
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!CHANNEL.equals(channel) || !staff(player) || !plugin.isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            if (!plugin.isEnabled()) {
                return;
            }
            List<NamedPlayer> people = new ArrayList<>();
            try {
                people.addAll(collectOffline());
            } catch (RuntimeException exception) {
                plugin.getLogger().warning("Offline player list was not read: " + exception.getMessage());
            }
            finishList(player, people, true);
        });
    }

    private void finishList(Player player, List<NamedPlayer> people, boolean withSite) {
        if (!plugin.isEnabled()) {
            return;
        }
        try {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) {
                    return;
                }
                mergeOnline(people);
                mergeRemote(people);
                List<String> warps = new ArrayList<>(plugin.warpPayload());
                warps.sort(String.CASE_INSENSITIVE_ORDER);
                try {
                    player.sendPluginMessage(plugin, CHANNEL, encode(people, warps, plugin.link().here()));
                    if (withSite) {
                        SiteChannel.send(plugin, player);
                    }
                } catch (RuntimeException exception) {
                    plugin.getLogger().warning("Player list was not sent: " + exception.getMessage());
                }
            });
        } catch (org.bukkit.plugin.IllegalPluginAccessException ignored) {
            // The plugin was turned off while the list was still being built.
        }
    }

    private static boolean staff(Player player) {
        return player.isOp()
                || player.hasPermission("exfa.help")
                || player.hasPermission("exfa.tp")
                || player.hasPermission("exfa.invsee")
                || player.hasPermission("exfa.mute")
                || player.hasPermission("exfa.warn")
                || player.hasPermission("exfa.tempban")
                || player.hasPermission("exfa.ban")
                || player.hasPermission("exfa.unban")
                || player.hasPermission("exfa.vanish")
                || player.hasPermission("exfa.warp")
                || player.hasPermission("exfa.stun");
    }

    private List<NamedPlayer> collectOffline() {
        List<NamedPlayer> people = new ArrayList<>();
        for (OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
            String name = offline.getName();
            if (name == null || name.isBlank()) {
                continue;
            }
            people.add(new NamedPlayer(name, false, plugin.link().here()));
        }
        return people;
    }

    private void mergeOnline(List<NamedPlayer> people) {
        String here = plugin.link().here();
        for (Player online : Bukkit.getOnlinePlayers()) {
            boolean known = false;
            for (NamedPlayer person : people) {
                if (person.name.equalsIgnoreCase(online.getName())) {
                    person.online = true;
                    person.server = here;
                    person.x = online.getLocation().getX();
                    person.y = online.getLocation().getY();
                    person.z = online.getLocation().getZ();
                    person.hasPos = true;
                    known = true;
                    break;
                }
            }
            if (!known) {
                NamedPlayer created = new NamedPlayer(online.getName(), true, here);
                created.x = online.getLocation().getX();
                created.y = online.getLocation().getY();
                created.z = online.getLocation().getZ();
                created.hasPos = true;
                people.add(created);
            }
        }
        people.sort(Comparator
                .comparing((NamedPlayer person) -> !person.online)
                .thenComparing(person -> person.name.toLowerCase(Locale.ROOT)));
        int bytes = 4;
        int keep = 0;
        for (NamedPlayer person : people) {
            int next = 2 + person.name.getBytes(StandardCharsets.UTF_8).length + 1;
            if (keep >= 4000 || bytes + next > 30_000) {
                break;
            }
            bytes += next;
            keep++;
        }
        if (keep < people.size()) {
            people.subList(keep, people.size()).clear();
        }
    }

    private void mergeRemote(List<NamedPlayer> people) {
        for (Link.RemotePerson remote : plugin.link().remote()) {
            NamedPlayer found = null;
            for (NamedPlayer person : people) {
                if (person.name.equalsIgnoreCase(remote.name())) {
                    found = person;
                    break;
                }
            }
            if (found == null) {
                NamedPlayer created = new NamedPlayer(remote.name(), remote.online(), remote.server());
                if (remote.hasPos()) {
                    created.hasPos = true;
                    created.x = remote.x();
                    created.y = remote.y();
                    created.z = remote.z();
                }
                people.add(created);
                continue;
            }
            boolean local = found.online && found.hasPos && found.server.equalsIgnoreCase(plugin.link().here());
            if (remote.online() && !local) {
                found.online = true;
                found.server = remote.server();
                if (remote.hasPos()) {
                    found.hasPos = true;
                    found.x = remote.x();
                    found.y = remote.y();
                    found.z = remote.z();
                }
            } else if (!remote.online() && !found.server.equalsIgnoreCase(remote.server()) && !found.server.contains(remote.server())) {
                found.server = found.server.isBlank() ? remote.server() : found.server + "," + remote.server();
            }
        }
    }

    private static byte[] encode(List<NamedPlayer> people, List<String> warps, String here) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(people.size());
            for (NamedPlayer person : people) {
                out.writeUTF(person.name);
                out.writeBoolean(person.online);
                out.writeUTF(person.server == null ? "" : person.server);
            }
            int warpBytes = 4;
            int keep = 0;
            for (String warp : warps) {
                int next = 2 + warp.getBytes(StandardCharsets.UTF_8).length;
                if (bytes.size() + warpBytes + next > 30_000) {
                    break;
                }
                warpBytes += next;
                keep++;
            }
            out.writeInt(keep);
            for (int i = 0; i < keep; i++) {
                out.writeUTF(warps.get(i));
            }
            out.writeUTF(here == null ? "" : here);
            int positions = 0;
            for (NamedPlayer person : people) {
                if (person.hasPos) {
                    positions++;
                }
            }
            out.writeInt(positions);
            for (NamedPlayer person : people) {
                if (!person.hasPos) {
                    continue;
                }
                out.writeUTF(person.name);
                out.writeDouble(person.x);
                out.writeDouble(person.y);
                out.writeDouble(person.z);
            }
            return bytes.toByteArray();
        } catch (IOException exception) {
            return new byte[] {0, 0, 0, 0};
        }
    }

    private static final class NamedPlayer {
        private final String name;
        private boolean online;
        private String server;
        private boolean hasPos;
        private double x;
        private double y;
        private double z;

        private NamedPlayer(String name, boolean online, String server) {
            this.name = name;
            this.online = online;
            this.server = server == null ? "" : server;
        }
    }
}

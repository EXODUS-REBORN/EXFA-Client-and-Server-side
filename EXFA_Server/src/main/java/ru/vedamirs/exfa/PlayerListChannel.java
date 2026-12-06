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

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!CHANNEL.equals(channel) || !staff(player)) {
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<NamedPlayer> people = new ArrayList<>();
            try {
                people.addAll(collectOffline());
            } catch (RuntimeException exception) {
                plugin.getLogger().warning("Offline player list was not read: " + exception.getMessage());
            }
            List<NamedPlayer> snapshot = people;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) {
                    return;
                }
                mergeOnline(snapshot);
                List<String> warps = new ArrayList<>(plugin.warps());
                warps.sort(String.CASE_INSENSITIVE_ORDER);
                try {
                    player.sendPluginMessage(plugin, CHANNEL, encode(snapshot, warps));
                    SiteChannel.send(plugin, player);
                } catch (RuntimeException exception) {
                    plugin.getLogger().warning("Player list was not sent: " + exception.getMessage());
                }
            });
        });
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

    private static List<NamedPlayer> collectOffline() {
        List<NamedPlayer> people = new ArrayList<>();
        for (OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
            String name = offline.getName();
            if (name == null || name.isBlank()) {
                continue;
            }
            people.add(new NamedPlayer(name, false));
        }
        return people;
    }

    private static void mergeOnline(List<NamedPlayer> people) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            boolean known = false;
            for (NamedPlayer person : people) {
                if (person.name.equalsIgnoreCase(online.getName())) {
                    person.online = true;
                    known = true;
                    break;
                }
            }
            if (!known) {
                people.add(new NamedPlayer(online.getName(), true));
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

    private static byte[] encode(List<NamedPlayer> people, List<String> warps) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(people.size());
            for (NamedPlayer person : people) {
                out.writeUTF(person.name);
                out.writeBoolean(person.online);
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
            return bytes.toByteArray();
        } catch (IOException exception) {
            return new byte[] {0, 0, 0, 0};
        }
    }

    private static final class NamedPlayer {
        private final String name;
        private boolean online;

        private NamedPlayer(String name, boolean online) {
            this.name = name;
            this.online = online;
        }
    }
}

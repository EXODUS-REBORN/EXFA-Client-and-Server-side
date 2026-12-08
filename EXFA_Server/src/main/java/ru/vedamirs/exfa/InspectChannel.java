package ru.vedamirs.exfa;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

public final class InspectChannel implements PluginMessageListener {
    public static final String CHANNEL = "exfa:inspect";

    private final ExfaPlugin plugin;

    public InspectChannel(ExfaPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, CHANNEL, this);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!CHANNEL.equals(channel) || message == null || message.length == 0) {
            return;
        }
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(message))) {
            String view = input.readUTF();
            String name = input.readUTF();
            if (!allowed(player, view)) {
                return;
            }
            String text = answer(player, view, name);
            if (text == null) {
                return;
            }
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            try (DataOutputStream output = new DataOutputStream(raw)) {
                output.writeUTF(text);
            }
            player.sendPluginMessage(plugin, CHANNEL, raw.toByteArray());
        } catch (IOException exception) {
            plugin.getLogger().warning("Inspect was not sent: " + exception.getMessage());
        }
    }

    public static void send(ExfaPlugin plugin, Player player, String text) {
        if (player == null || !player.isOnline() || text == null) {
            return;
        }
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            try (DataOutputStream output = new DataOutputStream(raw)) {
                output.writeUTF(text);
            }
            player.sendPluginMessage(plugin, CHANNEL, raw.toByteArray());
        } catch (IOException exception) {
            plugin.getLogger().warning("Inspect was not sent: " + exception.getMessage());
        }
    }

    private String answer(Player player, String view, String name) {
        if ("log".equalsIgnoreCase(view)) {
            return plugin.records().feedLog(pageOf(name));
        }
        if ("chat".equalsIgnoreCase(view)) {
            String raw = name == null ? "" : name.trim();
            int split = raw.lastIndexOf(' ');
            String who = raw;
            int page = 0;
            if (split > 0) {
                try {
                    page = Math.max(0, Integer.parseInt(raw.substring(split + 1).trim()) - 1);
                    who = raw.substring(0, split).trim();
                } catch (NumberFormatException ignored) {
                    who = raw;
                }
            }
            return plugin.records().feedChat(who, page);
        }
        if ("admin".equalsIgnoreCase(view)) {
            return plugin.records().feedAdmin(pageOf(name));
        }
        if ("warns".equalsIgnoreCase(view)) {
            return plugin.feedWarns(name);
        }
        if ("punish".equalsIgnoreCase(view)) {
            return plugin.feedPunish(name);
        }
        if ("co".equalsIgnoreCase(view) || "rollback".equalsIgnoreCase(view)) {
            String[] parts = (name == null ? "" : name.trim()).split(" ");
            if (parts.length < 1 || parts[0].isBlank()) {
                return "feed co\nУкажите игрока";
            }
            int seconds = 3600;
            int radius = 0;
            try {
                if (parts.length > 1) {
                    seconds = Integer.parseInt(parts[1]);
                }
                if (parts.length > 2) {
                    radius = Integer.parseInt(parts[2]);
                }
            } catch (NumberFormatException exception) {
                return "feed co\nСекунды и радиус должны быть числами";
            }
            return "rollback".equalsIgnoreCase(view)
                    ? CoreBridge.rollback(player, parts[0], seconds, radius)
                    : CoreBridge.lookup(player, parts[0], seconds, radius);
        }
        String mode = view == null ? "inv+inv" : view.toLowerCase(java.util.Locale.ROOT);
        String remote = "";
        int bar = mode.indexOf('|');
        if (bar > 0) {
            remote = mode.substring(0, bar);
            mode = mode.substring(bar + 1);
        }
        boolean ender = mode.startsWith("ender");
        boolean selfEnder = mode.contains("+ender");
        if (!remote.isBlank() && !remote.equalsIgnoreCase(plugin.link().here())) {
            plugin.link().describe(player, remote, name, ender, selfEnder);
            return null;
        }
        return Vitals.describe(player, name, ender, selfEnder);
    }

    private static int pageOf(String name) {
        try {
            return Math.max(0, Integer.parseInt(name == null ? "1" : name.trim()) - 1);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private static boolean allowed(Player player, String view) {
        if (player.isOp() || player.hasPermission("exfa.*")) {
            return true;
        }
        if ("log".equalsIgnoreCase(view) || "chat".equalsIgnoreCase(view)) {
            return player.hasPermission("exfa.history") || player.hasPermission("exfa.spy");
        }
        if ("admin".equalsIgnoreCase(view)) {
            return player.hasPermission("exfa.achat");
        }
        if ("co".equalsIgnoreCase(view) || "rollback".equalsIgnoreCase(view)) {
            return player.hasPermission("exfa.core");
        }
        return player.hasPermission("exfa.vital")
                || player.hasPermission("exfa.invsee")
                || player.hasPermission("exfa.endersee");
    }
}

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
        if (!CHANNEL.equals(channel) || !allowed(player) || message == null || message.length == 0) {
            return;
        }
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(message))) {
            String view = input.readUTF();
            String name = input.readUTF();
            String text = Vitals.text(name, "ender".equalsIgnoreCase(view));
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            try (DataOutputStream output = new DataOutputStream(raw)) {
                output.writeUTF(text);
            }
            player.sendPluginMessage(plugin, CHANNEL, raw.toByteArray());
        } catch (IOException exception) {
            plugin.getLogger().warning("Inspect was not sent: " + exception.getMessage());
        }
    }

    private static boolean allowed(Player player) {
        return player.isOp()
                || player.hasPermission("exfa.vital")
                || player.hasPermission("exfa.invsee")
                || player.hasPermission("exfa.endersee");
    }
}

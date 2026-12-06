package ru.vedamirs.exfa;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import org.bukkit.entity.Player;

public final class SiteChannel {
    public static final String CHANNEL = "exfa:site";

    private SiteChannel() {
    }

    public static void register(ExfaPlugin plugin) {
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
    }

    public static void send(ExfaPlugin plugin, Player player) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeUTF(plugin.siteOrigin());
            player.sendPluginMessage(plugin, CHANNEL, bytes.toByteArray());
        } catch (IOException | RuntimeException exception) {
            plugin.getLogger().warning("Site address was not sent: " + exception.getMessage());
        }
    }
}

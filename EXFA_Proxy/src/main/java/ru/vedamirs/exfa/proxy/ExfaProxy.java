package ru.vedamirs.exfa.proxy;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;

@Plugin(id = "exfa", name = "EXFA", version = "1.1.3", authors = {"LZXT_Xiao"})
public final class ExfaProxy {
    private static final MinecraftChannelIdentifier MOVE = MinecraftChannelIdentifier.create("exfa", "move");
    private static final MinecraftChannelIdentifier LINK = MinecraftChannelIdentifier.create("exfa", "link");
    private final ProxyServer proxy;
    private final Logger logger;
    private final Map<String, List<byte[]>> waiting = new ConcurrentHashMap<>();

    @Inject
    public ExfaProxy(ProxyServer proxy, Logger logger) {
        this.proxy = proxy;
        this.logger = logger;
    }

    @Subscribe
    public void onStart(ProxyInitializeEvent event) {
        proxy.getChannelRegistrar().register(MOVE);
        proxy.getChannelRegistrar().register(LINK);
        logger.info("EXFA move and link channels are ready");
    }

    @Subscribe
    public void onMessage(PluginMessageEvent event) {
        if (MOVE.equals(event.getIdentifier())) {
            move(event);
            return;
        }
        if (LINK.equals(event.getIdentifier())) {
            link(event);
        }
    }

    private void move(PluginMessageEvent event) {
        event.setResult(PluginMessageEvent.ForwardResult.handled());
        if (!(event.getSource() instanceof ServerConnection backend)) {
            return;
        }
        String text = new String(event.getData(), StandardCharsets.UTF_8).trim();
        int split = text.indexOf('\n');
        String serverName = split < 0 ? text : text.substring(0, split).trim();
        String who = split < 0 ? backend.getPlayer().getUsername() : text.substring(split + 1).trim();
        Player player = proxy.getPlayer(who).orElse(backend.getPlayer());
        proxy.getServer(serverName).ifPresentOrElse(
                server -> {
                    logger.info("EXFA moving " + player.getUsername() + " to " + serverName);
                    player.createConnectionRequest(server).fireAndForget();
                },
                () -> logger.warn("EXFA has no server named " + serverName)
        );
    }

    private void link(PluginMessageEvent event) {
        event.setResult(PluginMessageEvent.ForwardResult.handled());
        if (!(event.getSource() instanceof ServerConnection backend)) {
            return;
        }
        String text = new String(event.getData(), StandardCharsets.UTF_8);
        if (text.startsWith("LIST")) {
            backend.sendPluginMessage(LINK, ("LIST\n" + online()).getBytes(StandardCharsets.UTF_8));
            return;
        }
        if (!text.startsWith("TO ")) {
            return;
        }
        int split = text.indexOf('\n');
        if (split < 4) {
            return;
        }
        String serverName = text.substring(3, split).trim();
        byte[] payload = ("BODY\n" + text.substring(split + 1)).getBytes(StandardCharsets.UTF_8);
        String source = backend.getServerInfo().getName();
        if ("ALL".equalsIgnoreCase(serverName)) {
            for (RegisteredServer server : proxy.getAllServers()) {
                if (!server.getServerInfo().getName().equalsIgnoreCase(source)) {
                    deliver(server, payload);
                }
            }
            return;
        }
        proxy.getServer(serverName).ifPresentOrElse(
                server -> deliver(server, payload),
                () -> logger.warn("EXFA has no server named " + serverName)
        );
    }

    private void deliver(RegisteredServer server, byte[] payload) {
        Player hop = server.getPlayersConnected().stream().findAny().orElse(null);
        if (hop == null) {
            List<byte[]> queue = waiting.computeIfAbsent(server.getServerInfo().getName(), key -> new ArrayList<>());
            synchronized (queue) {
                queue.add(payload);
                while (queue.size() > 100) {
                    queue.remove(0);
                }
            }
            return;
        }
        hop.getCurrentServer().ifPresent(connection -> connection.sendPluginMessage(LINK, payload));
    }

    @Subscribe
    public void onJoin(ServerConnectedEvent event) {
        List<byte[]> queue = waiting.remove(event.getServer().getServerInfo().getName());
        if (queue == null || queue.isEmpty()) {
            return;
        }
        List<byte[]> copy;
        synchronized (queue) {
            copy = new ArrayList<>(queue);
        }
        proxy.getScheduler().buildTask(this, () -> event.getPlayer().getCurrentServer().ifPresent(connection -> {
            for (byte[] payload : copy) {
                connection.sendPluginMessage(LINK, payload);
            }
        })).delay(1, TimeUnit.SECONDS).schedule();
    }

    private String online() {
        StringBuilder lines = new StringBuilder();
        for (Player player : proxy.getAllPlayers()) {
            String where = player.getCurrentServer().map(connection -> connection.getServerInfo().getName()).orElse("");
            lines.append(player.getUsername()).append("|1|").append(where).append('\n');
        }
        return lines.toString();
    }
}

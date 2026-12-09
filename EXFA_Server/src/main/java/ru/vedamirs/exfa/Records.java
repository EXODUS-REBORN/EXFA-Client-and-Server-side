package ru.vedamirs.exfa;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;

public final class Records implements Listener {
    private static final int PAGE = 20;
    private final ExfaPlugin plugin;
    private final Map<UUID, UUID> spectate = new ConcurrentHashMap<>();
    private final Set<UUID> clients = ConcurrentHashMap.newKeySet();
    private final List<String> actions = new ArrayList<>();
    private final List<String> adminLines = new ArrayList<>();
    private final Map<String, List<String>> chats = new ConcurrentHashMap<>();

    public Records(ExfaPlugin plugin) {
        this.plugin = plugin;
        actions.addAll(plugin.stored("audit"));
        adminLines.addAll(plugin.stored("adminchat"));
        for (String key : plugin.sectionKeys("chats")) {
            chats.put(key, new ArrayList<>(plugin.stored("chats." + key)));
        }
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::follow, 1L, 1L);
    }

    public void markClient(Player player) {
        clients.add(player.getUniqueId());
    }

    public boolean client(Player player) {
        return clients.contains(player.getUniqueId())
                || player.getListeningPluginChannels().stream().anyMatch(channel -> channel.startsWith("exfa:"));
    }

    public void audit(String actor, String target, String action) {
        String line = Instant.now() + " | " + actor + " | " + target + " | " + action;
        synchronized (actions) {
            actions.add(line);
            while (actions.size() > 300) {
                actions.remove(0);
            }
            plugin.store("audit", new ArrayList<>(actions));
        }
    }

    public String feedLog(int page) {
        List<String> copy;
        synchronized (actions) {
            copy = new ArrayList<>(actions);
        }
        return pageOf("log", copy, page, true);
    }

    public void chat(String name, String text) {
        storeChat(name, text, true);
    }

    public void storeChat(String name, String text, boolean mirror) {
        String key = name.toLowerCase(Locale.ROOT);
        List<String> lines = chats.computeIfAbsent(key, ignored -> new ArrayList<>());
        synchronized (lines) {
            lines.add(Instant.now() + " | " + name + " | " + text);
            while (lines.size() > 400) {
                lines.remove(0);
            }
            plugin.store("chats." + key, new ArrayList<>(lines));
        }
        if (mirror) {
            plugin.mirror("chat", name + "\n" + text);
        }
    }

    public String feedChat(String name, int page) {
        List<String> lines = chats.getOrDefault(name.toLowerCase(Locale.ROOT), List.of());
        List<String> copy;
        synchronized (lines) {
            copy = new ArrayList<>(lines);
        }
        return pageOf("chat " + name + " " + (page + 1), copy, page, true);
    }

    public int chatPages(String name) {
        List<String> lines = chats.getOrDefault(name.toLowerCase(Locale.ROOT), List.of());
        synchronized (lines) {
            return Math.max(1, (lines.size() + PAGE - 1) / PAGE);
        }
    }

    public void watch(Player admin, Player target) {
        spectate.put(admin.getUniqueId(), target.getUniqueId());
        admin.setGameMode(GameMode.SPECTATOR);
        admin.teleport(target.getEyeLocation());
    }

    public void adminChat(Player sender, String text) {
        String line = Instant.now() + " | " + sender.getName() + " (" + role(sender) + "): " + text;
        storeAdmin(line, true);
    }

    public void storeAdmin(String line, boolean mirror) {
        synchronized (adminLines) {
            adminLines.add(line);
            while (adminLines.size() > 300) {
                adminLines.remove(0);
            }
            plugin.store("adminchat", new ArrayList<>(adminLines));
        }
        if (mirror) {
            plugin.mirror("achat", line);
        }
    }

    public String feedAdmin(int page) {
        List<String> copy;
        synchronized (adminLines) {
            copy = new ArrayList<>(adminLines);
        }
        int total = copy.size();
        int pages = Math.max(1, (total + PAGE - 1) / PAGE);
        int pageIndex = Math.max(0, page);
        int end = total - pageIndex * PAGE;
        int start = Math.max(0, end - PAGE);
        StringBuilder text = new StringBuilder("feed admin\n");
        if (end <= 0 || start >= total) {
            text.append("Страница пуста\n");
            text.append("страница ").append(pageIndex + 1).append(" / ").append(pages);
            return text.toString();
        }
        end = Math.min(end, total);
        for (int i = start; i < end; i++) {
            text.append(copy.get(i)).append('\n');
        }
        text.append("страница ").append(pageIndex + 1).append(" / ").append(pages);
        return text.toString();
    }

    private void follow() {
        spectate.entrySet().removeIf(entry -> {
            Player admin = Bukkit.getPlayer(entry.getKey());
            Player target = Bukkit.getPlayer(entry.getValue());
            if (admin == null || target == null || !admin.isOnline() || !target.isOnline()) {
                return true;
            }
            if (admin.getGameMode() != GameMode.SPECTATOR) {
                return true;
            }
            admin.teleport(target.getEyeLocation());
            return false;
        });
    }

    private static String role(Player player) {
        try {
            Object luck = Bukkit.getPluginManager().getPlugin("LuckPerms");
            if (luck != null) {
                Object api = luck.getClass().getMethod("getApi").invoke(null);
                // LuckPerms.getApi() is static on the provider, not the plugin.
            }
        } catch (ReflectiveOperationException ignored) {
            // The plugin object is not the API provider.
        }
        try {
            Class<?> provider = Class.forName("net.luckperms.api.LuckPermsProvider");
            Object api = provider.getMethod("get").invoke(null);
            Object userManager = api.getClass().getMethod("getUserManager").invoke(api);
            Object user = userManager.getClass().getMethod("getUser", UUID.class).invoke(userManager, player.getUniqueId());
            if (user != null) {
                Object group = user.getClass().getMethod("getPrimaryGroup").invoke(user);
                if (group != null) {
                    return group.toString();
                }
            }
        } catch (ReflectiveOperationException ignored) {
            // LuckPerms is optional.
        }
        return player.isOp() ? "оператор" : "админ";
    }

    private static String pageOf(String title, List<String> lines, int page, boolean newestFirst) {
        List<String> view = newestFirst ? new ArrayList<>(lines) : lines;
        if (newestFirst) {
            java.util.Collections.reverse(view);
        }
        int from = Math.max(0, page) * PAGE;
        StringBuilder text = new StringBuilder("feed ").append(title).append('\n');
        if (from >= view.size()) {
            text.append("Страница пуста");
            return text.toString();
        }
        int to = Math.min(view.size(), from + PAGE);
        for (int i = from; i < to; i++) {
            text.append(view.get(i)).append('\n');
        }
        text.append("страница ").append(page + 1).append(" / ").append(Math.max(1, (view.size() + PAGE - 1) / PAGE));
        return text.toString();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    public void onChat(AsyncChatEvent event) {
        String text;
        try {
            text = PlainTextComponentSerializer.plainText().serialize(event.message());
        } catch (RuntimeException exception) {
            text = String.valueOf(event.message());
        }
        String name = event.getPlayer().getName();
        String message = text == null ? "" : text;
        Bukkit.getScheduler().runTask(plugin, () -> chat(name, message));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (player.getListeningPluginChannels().stream().anyMatch(channel -> channel.startsWith("exfa:"))) {
            markClient(player);
        }
        plugin.link().hello(player);
        plugin.applyDeferred(player);
    }

    @EventHandler
    public void onChannel(PlayerRegisterChannelEvent event) {
        if (event.getChannel().startsWith("exfa:")) {
            markClient(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        spectate.remove(event.getPlayer().getUniqueId());
        clients.remove(event.getPlayer().getUniqueId());
        Vitals.refund(event.getPlayer());
    }

    @EventHandler
    public void onMode(PlayerGameModeChangeEvent event) {
        if (event.getNewGameMode() != GameMode.SPECTATOR) {
            spectate.remove(event.getPlayer().getUniqueId());
        }
    }
}

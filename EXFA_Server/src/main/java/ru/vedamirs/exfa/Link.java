package ru.vedamirs.exfa;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.messaging.PluginMessageListener;

public final class Link implements PluginMessageListener {
    public static final String BUNGEE = "bungeecord:main";

    public record RemotePerson(String name, boolean online, String server) {
    }

    private final ExfaPlugin plugin;
    private final Map<String, Consumer<String>> waiting = new ConcurrentHashMap<>();
    private final List<RemotePerson> remote = new ArrayList<>();
    private final Set<String> peers = ConcurrentHashMap.newKeySet();
    private volatile String detected = "";
    private boolean warnedProxy;
    private boolean openedChannel;

    public Link(ExfaPlugin plugin) {
        this.plugin = plugin;
        peers.addAll(plugin.peers());
    }

    public void register() {
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, BUNGEE);
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, BUNGEE, this);
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, "exfa:link");
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, "exfa:link", this);
        Bukkit.getScheduler().runTaskTimer(plugin, this::refresh, 40L, 100L);
    }

    public String here() {
        return detected.isBlank() ? plugin.serverName() : detected;
    }

    public List<RemotePerson> remote() {
        synchronized (remote) {
            return new ArrayList<>(remote);
        }
    }

    public void openChannel(Player player) {
        openChannel(player, BUNGEE);
    }

    public void openChannel(Player player, String channel) {
        if (player == null || channel == null || player.getListeningPluginChannels().contains(channel)) {
            return;
        }
        try {
            player.getClass().getMethod("addChannel", String.class).invoke(player, channel);
            if (!openedChannel) {
                openedChannel = true;
                plugin.getLogger().info("EXFA opened the proxy channel. The proxy had not registered it on this player.");
            }
        } catch (ReflectiveOperationException exception) {
            if (!openedChannel) {
                openedChannel = true;
                plugin.getLogger().warning("EXFA could not open the proxy channel: " + exception.getMessage());
            }
        }
    }

    public void hello(Player player) {
        raw(player, packet("GetServer"));
        raw(player, packet("GetServers"));
        ask(player);
    }

    public void mirror(String op, String rest) {
        send(null, "ALL", "mirror", op + "\n" + rest, null);
    }

    public void describe(Player admin, String server, String name, boolean ender, boolean selfEnder) {
        send(admin, server, "describe", name + "\n" + (ender ? "ender" : "inv"), reply -> {
            if (!admin.isOnline()) {
                return;
            }
            InspectChannel.send(plugin, admin, Vitals.attachSelf(admin, reply, selfEnder));
        });
    }

    public void transfer(Player admin, String server, String line) {
        String[] args = line.split(" ");
        if (args.length < 5 || !"drag".equalsIgnoreCase(args[1])) {
            exec(admin, server, line);
            return;
        }
        String mode = args[2].toLowerCase(Locale.ROOT);
        String target = args[3];
        String container = args[4].toLowerCase(Locale.ROOT);
        int slot = args.length > 5 ? parse(args[5], 0) : 0;
        boolean localContainer = container.equals("self") || container.equals("selfender") || container.equals("edit");
        if (localContainer || server.equalsIgnoreCase(here())) {
            admin.performCommand("exfa:" + line);
            return;
        }
        if (mode.equals("pick")) {
            send(admin, server, "lift", target + "\n" + container + "\n" + slot, reply -> {
                ItemStack stack = Vitals.unpack(reply.trim());
                if (stack == null) {
                    admin.sendMessage("На " + server + " слот пуст.");
                } else {
                    Vitals.hold(admin, target, container, slot, stack);
                    admin.sendMessage("Предмет взят с " + server + ".");
                }
                InspectChannel.send(plugin, admin, Vitals.describe(admin, target, "ender".equals(container), false));
            });
            return;
        }
        if (mode.equals("place")) {
            ItemStack stack = Vitals.takeHold(admin);
            if (stack == null) {
                admin.sendMessage("Нечего класть.");
                return;
            }
            boolean one = args.length > 6 && args[6].equalsIgnoreCase("one");
            ItemStack moving = stack.clone();
            if (one && moving.getAmount() > 1) {
                ItemStack left = moving.clone();
                moving.setAmount(1);
                left.setAmount(left.getAmount() - 1);
                Vitals.hold(admin, target, container, slot, left);
            }
            send(admin, server, "drop", target + "\n" + container + "\n" + slot + "\n" + Vitals.pack(moving), reply -> {
                ItemStack swapped = Vitals.unpack(reply.trim());
                if (swapped != null) {
                    Vitals.hold(admin, target, container, slot, swapped);
                }
                admin.sendMessage("Предмет положен на " + server + ".");
                InspectChannel.send(plugin, admin, Vitals.describe(admin, target, "ender".equals(container), false));
            });
            return;
        }
        exec(admin, server, line);
    }

    public void exec(Player admin, String server, String line) {
        if (server.equalsIgnoreCase(here())) {
            admin.performCommand("exfa:" + line);
            return;
        }
        send(admin, server, "exec", line, reply -> {
            if (!reply.isBlank()) {
                for (String row : reply.split("\n")) {
                    admin.sendMessage(row);
                }
            }
            String name = playerOf(line);
            if (!name.isBlank()) {
                boolean ender = line.contains(" ender ");
                InspectChannel.send(plugin, admin, Vitals.describe(admin, name, ender, false));
            }
        });
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if ("exfa:link".equals(channel)) {
            takeLink(player, message);
            return;
        }
        if (!BUNGEE.equals(channel) || message == null || message.length == 0) {
            return;
        }
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(message))) {
            String sub = input.readUTF();
            if ("GetServer".equals(sub)) {
                detected = input.readUTF();
                plugin.getLogger().info("EXFA this server is " + detected);
                return;
            }
            if ("GetServers".equals(sub)) {
                java.util.Set<String> found = new java.util.HashSet<>();
                for (String name : input.readUTF().split(",\\s*")) {
                    if (!name.isBlank() && !name.equalsIgnoreCase(here())) {
                        found.add(name.trim());
                    }
                }
                if (!found.isEmpty()) {
                    peers.clear();
                    peers.addAll(found);
                }
                plugin.getLogger().info("EXFA proxy servers: " + here() + " peers " + peers);
                return;
            }
            if (!"exfa:link".equals(sub)) {
                return;
            }
            int length = input.readShort() & 0xFFFF;
            byte[] data = new byte[length];
            input.readFully(data);
            String body = new String(data, StandardCharsets.UTF_8);
            Bukkit.getScheduler().runTask(plugin, () -> accept(player, body));
        } catch (IOException exception) {
            plugin.getLogger().warning("EXFA link was not read: " + exception.getMessage());
        }
    }

    private void refresh() {
        Player carrier = Bukkit.getOnlinePlayers().stream().findFirst().orElse(null);
        if (carrier == null) {
            return;
        }
        if (detected.isBlank()) {
            raw(carrier, packet("GetServer"));
            raw(carrier, packet("GetServers"));
            if (!warnedProxy) {
                warnedProxy = true;
                plugin.getLogger().warning("EXFA proxy has not answered yet. In velocity.toml set bungee-plugin-message-channel = true, then restart the proxy.");
            }
        }
        askProxy(carrier);
    }

    public void requestList(Player player) {
        askProxy(player);
    }

    private void askProxy(Player carrier) {
        if (carrier == null || !carrier.isOnline()) {
            return;
        }
        openChannel(carrier, "exfa:link");
        carrier.sendPluginMessage(plugin, "exfa:link", "LIST".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private void takeLink(Player player, byte[] message) {
        if (message == null || message.length == 0) {
            return;
        }
        String text = new String(message, java.nio.charset.StandardCharsets.UTF_8);
        if (text.startsWith("LIST")) {
            rememberProxy(text.startsWith("LIST\n") ? text.substring(5) : "");
            return;
        }
        if (text.startsWith("BODY\n")) {
            accept(player, text.substring(5));
        }
    }

    private void rememberProxy(String reply) {
        String here = here();
        java.util.List<RemotePerson> next = new java.util.ArrayList<>();
        for (String line : reply.split("\n")) {
            String[] parts = line.split("\\|");
            if (parts.length < 3 || parts[0].isBlank() || parts[2].equalsIgnoreCase(here)) {
                continue;
            }
            next.add(new RemotePerson(parts[0], true, parts[2]));
        }
        synchronized (remote) {
            remote.clear();
            remote.addAll(next);
        }
        plugin.pushPlayers();
    }

    public void deliver(String body) {
        accept(null, body);
    }

    private void ask(Player carrier) {
        for (String peer : peers) {
            send(carrier, peer, "players", "", reply -> remember(peer, reply), true);
        }
    }

    private void remember(String server, String reply) {
        List<RemotePerson> next = new ArrayList<>();
        synchronized (remote) {
            remote.removeIf(person -> person.server().equalsIgnoreCase(server));
            for (String line : reply.split("\n")) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split("\\|");
                if (parts.length < 2 || parts[0].isBlank()) {
                    continue;
                }
                remote.add(new RemotePerson(parts[0], "1".equals(parts[1]), server));
            }
            next.addAll(remote);
        }
        plugin.pushPlayers();
    }

    private void accept(Player carrier, String body) {
        String[] header = splitHeader(body);
        if (header == null || !plugin.linkSecret().equals(header[0]) || plugin.linkSecret().isBlank()) {
            return;
        }
        String id = header[1];
        String kind = header[2];
        String op = header[3];
        String origin = header[4];
        String rest = header[5];
        if ("reply".equals(kind)) {
            Consumer<String> consumer = waiting.remove(id);
            if (consumer != null) {
                consumer.accept(rest);
            }
            return;
        }
        String result = switch (op) {
            case "players" -> localPlayers();
            case "describe" -> describeOf(rest);
            case "lift" -> liftOf(carrier, rest);
            case "drop" -> dropOf(carrier, rest);
            case "exec" -> execOf(rest);
            case "mirror" -> mirrorOf(rest);
            default -> "";
        };
        if (!origin.isBlank() && !"mirror".equals(op)) {
            send(carrier, origin, "reply", id, result, null);
        }
    }

    private String localPlayers() {
        StringBuilder text = new StringBuilder();
        for (Player player : Bukkit.getOnlinePlayers()) {
            text.append(player.getName()).append("|1\n");
        }
        for (org.bukkit.OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
            String name = offline.getName();
            if (name == null || name.isBlank() || Bukkit.getPlayerExact(name) != null) {
                continue;
            }
            text.append(name).append("|0\n");
        }
        return text.toString();
    }

    private String describeOf(String rest) {
        String[] lines = rest.split("\n", 2);
        String name = lines.length > 0 ? lines[0].trim() : "";
        boolean ender = lines.length > 1 && lines[1].startsWith("ender");
        return Vitals.text(name, ender);
    }

    private String liftOf(Player carrier, String rest) {
        String[] lines = rest.split("\n");
        if (lines.length < 3) {
            return "";
        }
        ItemStack stack = Vitals.lift(carrier, lines[0], lines[1], parse(lines[2], 0));
        return Vitals.pack(stack);
    }

    private String dropOf(Player carrier, String rest) {
        String[] lines = rest.split("\n", 4);
        if (lines.length < 4) {
            return "";
        }
        ItemStack incoming = Vitals.unpack(lines[3]);
        if (incoming == null) {
            return "";
        }
        ItemStack previous = Vitals.swapIn(carrier, lines[0], lines[1], parse(lines[2], 0), incoming);
        return Vitals.pack(previous);
    }

    private String execOf(String line) {
        String[] args = line.trim().split(" ");
        if (args.length == 0 || args[0].isBlank()) {
            return "";
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "heal" -> each(args, 1, this::healName);
            case "feed" -> each(args, 1, this::feedName);
            case "god" -> each(args, 1, this::godName);
            case "fly" -> each(args, 1, this::flyName);
            case "vanish" -> each(args, 1, name -> plugin.toggleVanish(must(name)) ? name + " скрыт." : name + " снова виден.");
            case "stun" -> each(args, 1, name -> plugin.toggleStun(must(name)) ? name + " заморожен." : name + " разморожен.");
            case "kick" -> each(args, 1, name -> kick(name, join(args, 2)));
            case "server" -> {
                String who = args.length > 1 ? args[1] : "";
                String dest = args.length > 2 ? args[2] : "";
                plugin.connect(Bukkit.getOnlinePlayers().stream().findFirst().orElse(null), who, dest);
                yield who + " отправлен на " + dest;
            }
            case "mute" -> each(args, 1, name -> mute(name, join(args, 2)));
            case "warn" -> each(args, 1, name -> warn(name, join(args, 2)));
            case "ban" -> each(args, 1, name -> {
                plugin.ban(name, "EXFA", join(args, 2).isBlank() ? "блокировка" : join(args, 2));
                return name + " заблокирован.";
            });
            case "vital" -> vital(args);
            default -> "Команда не пересылается: " + args[0];
        };
    }

    private String mirrorOf(String rest) {
        int split = rest.indexOf('\n');
        String op = split < 0 ? rest : rest.substring(0, split);
        String body = split < 0 ? "" : rest.substring(split + 1);
        if ("chat".equals(op)) {
            int nameSplit = body.indexOf('\n');
            if (nameSplit > 0) {
                plugin.records().storeChat(body.substring(0, nameSplit), body.substring(nameSplit + 1), false);
            }
        } else if ("achat".equals(op)) {
            plugin.records().storeAdmin(body, false);
        } else if ("punish".equals(op)) {
            execOf(body);
        }
        return "";
    }

    private String vital(String[] args) {
        if (args.length < 3) {
            return "Не хватает аргументов.";
        }
        return switch (args[1].toLowerCase(Locale.ROOT)) {
            case "health" -> args.length < 5 ? "Нужны числа." : each(args, 2, name -> Vitals.health(name, Double.parseDouble(args[3]), Double.parseDouble(args[4])));
            case "food" -> args.length < 4 ? "Нужно число." : each(args, 2, name -> Vitals.food(name, Integer.parseInt(args[3])));
            case "armor" -> args.length < 4 ? "Нужно число." : each(args, 2, name -> Vitals.armor(name, Integer.parseInt(args[3])));
            case "meta" -> meta(args);
            default -> "Действие не пересылается.";
        };
    }

    private String meta(String[] args) {
        if (args.length < 6) {
            return "Не хватает аргументов.";
        }
        Player carrier = Bukkit.getOnlinePlayers().stream().findFirst().orElse(null);
        if (carrier == null) {
            return "На сервере нет игрока, чтобы применить мету.";
        }
        String value = join(args, 6);
        return Vitals.meta(carrier, args[2], args[3], Integer.parseInt(args[4]), args[5], value);
    }

    private String each(String[] args, int index, java.util.function.Function<String, String> action) {
        if (args.length <= index) {
            return "Укажите ник.";
        }
        StringBuilder text = new StringBuilder();
        for (String name : args[index].split(",")) {
            if (name.isBlank()) {
                continue;
            }
            if (!text.isEmpty()) {
                text.append('\n');
            }
            try {
                text.append(action.apply(name.trim()));
            } catch (RuntimeException exception) {
                text.append(name.trim()).append(": ").append(exception.getMessage());
            }
        }
        return text.toString();
    }

    private static Player must(String name) {
        Player player = Bukkit.getPlayerExact(name);
        if (player == null) {
            throw new IllegalStateException("не в сети");
        }
        return player;
    }

    private String healName(String name) {
        Player player = Bukkit.getPlayerExact(name);
        if (player == null) {
            plugin.defer(name, "heal");
            return name + " не в сети. Применится при входе.";
        }
        return heal(name);
    }

    private String feedName(String name) {
        Player player = Bukkit.getPlayerExact(name);
        if (player == null) {
            plugin.defer(name, "feed");
            return name + " не в сети. Применится при входе.";
        }
        return feed(name);
    }

    private String godName(String name) {
        Player player = Bukkit.getPlayerExact(name);
        if (player == null) {
            plugin.defer(name, "god");
            return name + " не в сети. Применится при входе.";
        }
        return god(name);
    }

    private String flyName(String name) {
        Player player = Bukkit.getPlayerExact(name);
        if (player == null) {
            plugin.defer(name, "fly");
            return name + " не в сети. Применится при входе.";
        }
        return fly(name);
    }

    private static String heal(String name) {
        Player player = must(name);
        player.setHealth(player.getMaxHealth());
        player.setFireTicks(0);
        player.setFoodLevel(20);
        return player.getName() + " вылечен.";
    }

    private static String feed(String name) {
        Player player = must(name);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        return player.getName() + " накормлен.";
    }

    private static String god(String name) {
        Player player = must(name);
        player.setInvulnerable(!player.isInvulnerable());
        return player.getName() + (player.isInvulnerable() ? " бессмертен." : " снова смертен.");
    }

    private static String fly(String name) {
        Player player = must(name);
        boolean allow = !player.getAllowFlight();
        player.setAllowFlight(allow);
        player.setFlying(allow);
        return player.getName() + (allow ? " может летать." : " больше не летает.");
    }

    private static String kick(String name, String reason) {
        Player player = must(name);
        player.kickPlayer(reason.isBlank() ? "кик" : reason);
        return player.getName() + " кикнут.";
    }

    private String mute(String name, String rest) {
        java.util.UUID id = identity(name);
        if (id == null) {
            return name + " не найден.";
        }
        plugin.setMute(id, System.currentTimeMillis() + 365L * 86_400_000L);
        return name + " заглушен.";
    }

    private String warn(String name, String reason) {
        java.util.UUID id = identity(name);
        if (id == null) {
            return name + " не найден.";
        }
        plugin.addWarn(id, "EXFA", reason.isBlank() ? "без причины" : reason);
        return "Предупреждение выдано " + name;
    }

    private static java.util.UUID identity(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        return OfflineItems.findId(name);
    }

    private void send(Player admin, String server, String op, String rest, Consumer<String> callback) {
        send(admin, server, "ask", null, op, rest, callback, false);
    }

    private void send(Player admin, String server, String op, String rest, Consumer<String> callback, boolean quiet) {
        send(admin, server, "ask", null, op, rest, callback, quiet);
    }

    private void send(Player admin, String server, String kind, String id, String result, Consumer<String> callback) {
        send(admin, server, kind, id, kind.equals("reply") ? "" : result, result, callback);
    }

    private void send(Player carrier, String server, String kind, String id, String op, String rest, Consumer<String> callback) {
        send(carrier, server, kind, id, op, rest, callback, false);
    }

    private void send(Player carrier, String server, String kind, String id, String op, String rest, Consumer<String> callback, boolean quiet) {
        if (plugin.linkSecret().isBlank()) {
            if (callback != null && carrier != null) {
                carrier.sendMessage("В config.yml EXFA не задан link-secret.");
            }
            return;
        }
        String request = id == null ? UUID.randomUUID().toString().substring(0, 8) : id;
        if (callback != null) {
            waiting.put(request, callback);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Consumer<String> pending = waiting.remove(request);
                if (!quiet && pending != null && carrier != null && carrier.isOnline()) {
                    carrier.sendMessage(server + " не ответил.");
                }
            }, 100L);
        }
        String body = plugin.linkSecret() + "\n" + request + "\n" + kind + "\n" + op + "\n" + here() + "\n" + (rest == null ? "" : rest);
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        if (payload.length > 24000) {
            if (carrier != null) {
                carrier.sendMessage("Пакет для " + server + " слишком большой.");
            }
            return;
        }
        Player via = carrier != null && carrier.isOnline() ? carrier : Bukkit.getOnlinePlayers().stream().findFirst().orElse(null);
        if (proxySend(server, body, via)) {
            return;
        }
        if (plugin.directLink() != null && plugin.directLink().send(body)) {
            return;
        }
        if (via == null) {
            return;
        }
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(raw);
            output.writeUTF("Forward");
            output.writeUTF(server);
            output.writeUTF("exfa:link");
            output.writeShort(payload.length);
            output.write(payload);
            openChannel(via);
            via.sendPluginMessage(plugin, BUNGEE, raw.toByteArray());
        } catch (IOException exception) {
            plugin.getLogger().warning("EXFA link was not sent: " + exception.getMessage());
        }
    }

    private boolean proxySend(String server, String body, Player via) {
        if (via == null || !via.isOnline() || server == null || server.isBlank()) {
            return false;
        }
        byte[] data = ("TO " + server + "\n" + body).getBytes(StandardCharsets.UTF_8);
        if (data.length > 30000) {
            return false;
        }
        openChannel(via, "exfa:link");
        via.sendPluginMessage(plugin, "exfa:link", data);
        return true;
    }

    private static String[] splitHeader(String body) {
        String[] header = new String[6];
        int pos = 0;
        for (int i = 0; i < 5; i++) {
            int next = body.indexOf('\n', pos);
            if (next < 0) {
                return null;
            }
            header[i] = body.substring(pos, next);
            pos = next + 1;
        }
        header[5] = body.substring(pos);
        return header;
    }

    private static byte[] packet(String text) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(raw);
            output.writeUTF(text);
            return raw.toByteArray();
        } catch (IOException exception) {
            return new byte[0];
        }
    }

    private void raw(Player player, byte[] data) {
        if (player != null && data.length > 0) {
            openChannel(player);
            player.sendPluginMessage(plugin, BUNGEE, data);
        }
    }

    private static int parse(String raw, int fallback) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static String join(String[] args, int from) {
        if (from >= args.length) {
            return "";
        }
        return String.join(" ", java.util.Arrays.copyOfRange(args, from, args.length));
    }

    private static String playerOf(String line) {
        String[] args = line.trim().split(" ");
        if (args.length < 2) {
            return "";
        }
        if ("vital".equalsIgnoreCase(args[0]) && args.length > 2) {
            return args[2].split(",")[0];
        }
        return args[1].split(",")[0];
    }
}

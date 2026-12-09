package ru.vedamirs.exfa;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.SimpleCommandMap;
import java.util.concurrent.ConcurrentHashMap;
import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.ban.BanListType;
import net.kyori.adventure.text.Component;
import org.bukkit.BanEntry;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.ban.ProfileBanList;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class ExfaPlugin extends JavaPlugin {
    public static final String VERSION = "1.1.20";
    private final Map<UUID, Location> backs = new ConcurrentHashMap<>();
    private final Map<UUID, Long> mutes = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> vanished = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> spies = new ConcurrentHashMap<>();
    private final java.util.Set<UUID> stunned = ConcurrentHashMap.newKeySet();
    private final java.util.Set<UUID> noclip = ConcurrentHashMap.newKeySet();
    private Records records;
    private ExfaCommands commands;
    private Link link;
    private DirectLink direct;
    private PlayerListChannel players;
    private File dataFile;
    private YamlConfiguration data;

    @Override
    public void onEnable() {
        dataFile = new File(getDataFolder(), "data.yml");
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().warning("Could not create the data folder");
        }
        data = YamlConfiguration.loadConfiguration(dataFile);
        saveDefaultConfig();
        loadMutes();
        records = new Records(this);
        ExfaCommands commands = new ExfaCommands(this);
        this.commands = commands;
        link = new Link(this);
        link.register();
        direct = new DirectLink(this, link);
        direct.start();
        InvseeListener inventory = new InvseeListener(this);
        ProtectionListener protection = new ProtectionListener(this);
        for (String name : List.of(
                "exfa", "tp", "tphere", "back", "invsee", "endersee", "heal", "feed", "god", "fly", "noclip",
                "speed", "give", "kick", "spectate", "mute", "unmute", "spy", "warn", "warns", "unwarn", "tempban", "ban", "unban", "vanish", "stun", "warp", "vital", "effect", "attribute", "tppos", "asktp", "historychat", "achat", "core", "server", "at")) {
            if (getCommand(name) == null) {
                continue;
            }
            getCommand(name).setExecutor(commands);
            getCommand(name).setTabCompleter(commands);
        }
        getServer().getPluginManager().registerEvents(inventory, this);
        getServer().getPluginManager().registerEvents(protection, this);
        getServer().getPluginManager().registerEvents(records, this);
        records.start();
        players = new PlayerListChannel(this);
        players.register();
        new InspectChannel(this).register();
        SiteChannel.register(this);
        getServer().getMessenger().registerOutgoingPluginChannel(this, "bungeecord:main");
        getServer().getMessenger().registerOutgoingPluginChannel(this, "exfa:move");
        getServer().getMessenger().registerOutgoingPluginChannel(this, "exfa:link");
        getServer().getMessenger().registerOutgoingPluginChannel(this, "exfa:noclip");
        getServer().getMessenger().registerOutgoingPluginChannel(this, "exfa:asktp");
        getServer().getScheduler().runTaskTimer(this, this::tickNoclip, 1L, 1L);
        hideShortCommands();
        getServer().getOnlinePlayers().forEach(this::hideVanishedFrom);
    }

    @Override
    public void onDisable() {
        if (direct != null) {
            direct.close();
        }
    }

    public DirectLink directLink() {
        return direct;
    }

    public int directPort() {
        int configured = getConfig().getInt("direct-port", 0);
        if (configured > 0) {
            return configured;
        }
        if ("build".equalsIgnoreCase(serverName())) {
            return 25780;
        }
        if ("dev".equalsIgnoreCase(serverName())) {
            return 25935;
        }
        return 0;
    }

    public String directPeer() {
        String configured = getConfig().getString("direct-peer", "");
        if (configured != null && !configured.isBlank()) {
            return configured;
        }
        if ("build".equalsIgnoreCase(serverName())) {
            return "95.216.92.72:25935";
        }
        if ("dev".equalsIgnoreCase(serverName())) {
            return "95.217.53.188:25780";
        }
        return "";
    }

    public void remember(Player player) {
        backs.put(player.getUniqueId(), player.getLocation().clone());
    }

    public boolean goBack(Player player) {
        Location location = backs.remove(player.getUniqueId());
        if (location == null || location.getWorld() == null) {
            return false;
        }
        player.teleport(location);
        return true;
    }

    public String siteOrigin() {
        String raw = getConfig().getString("site", "https://vedamirs-support.ru");
        if (raw == null || raw.isBlank()) {
            raw = "https://vedamirs-support.ru";
        }
        String value = raw.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            value = "https://" + value;
        }
        try {
            java.net.URI uri = java.net.URI.create(value);
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                return "https://vedamirs-support.ru";
            }
            String host = uri.getHost().toLowerCase(java.util.Locale.ROOT);
            if (host.endsWith(".")) {
                host = host.substring(0, host.length() - 1);
            }
            int port = uri.getPort();
            return uri.getScheme() + "://" + host + (port > 0 ? ":" + port : "");
        } catch (IllegalArgumentException exception) {
            return "https://vedamirs-support.ru";
        }
    }

    public void setMute(UUID id, long untilMillis) {
        if (untilMillis <= 0L) {
            mutes.remove(id);
            data.set("mutes." + id, null);
        } else {
            mutes.put(id, untilMillis);
            data.set("mutes." + id, untilMillis);
        }
        save();
    }

    public boolean muted(Player player) {
        Long until = mutes.get(player.getUniqueId());
        if (until == null) {
            return false;
        }
        if (until < System.currentTimeMillis()) {
            setMute(player.getUniqueId(), 0L);
            return false;
        }
        return true;
    }

    public boolean toggleSpy(Player player) {
        boolean enabled = !spies.getOrDefault(player.getUniqueId(), false);
        spies.put(player.getUniqueId(), enabled);
        return enabled;
    }

    public boolean spy(Player player) {
        return spies.getOrDefault(player.getUniqueId(), false);
    }

    public boolean toggleVanish(Player player) {
        boolean enabled = !vanished.getOrDefault(player.getUniqueId(), false);
        vanished.put(player.getUniqueId(), enabled);
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(player)) {
                continue;
            }
            if (enabled && !other.hasPermission("exfa.vanish.see")) {
                other.hidePlayer(this, player);
            } else {
                other.showPlayer(this, player);
            }
        }
        return enabled;
    }

    public boolean vanished(Player player) {
        return vanished.getOrDefault(player.getUniqueId(), false);
    }

    public boolean noclip(Player player) {
        return noclip.contains(player.getUniqueId());
    }

    public boolean toggleNoclip(Player player) {
        boolean enabled = !noclip(player);
        setNoclip(player, enabled);
        return enabled;
    }

    public void setNoclip(Player player, boolean enabled) {
        if (enabled) {
            if (!player.getAllowFlight()) {
                player.setAllowFlight(true);
            }
            player.setFlying(true);
            noclip.add(player.getUniqueId());
        } else {
            noclip.remove(player.getUniqueId());
        }
        applyNoPhysics(player, enabled);
        sendNoclip(player, enabled);
    }

    public void clearNoclip(Player player) {
        if (!noclip(player)) {
            return;
        }
        setNoclip(player, false);
    }

    private void tickNoclip() {
        for (UUID id : java.util.Set.copyOf(noclip)) {
            Player player = Bukkit.getPlayer(id);
            if (player == null || !player.isOnline()) {
                noclip.remove(id);
                continue;
            }
            if (!player.getAllowFlight()) {
                clearNoclip(player);
                continue;
            }
            if (!player.isFlying()) {
                player.setFlying(true);
            }
            applyNoPhysics(player, true);
        }
    }

    private static void applyNoPhysics(Player player, boolean enabled) {
        player.setNoPhysics(enabled);
        player.setCollidable(!enabled);
        player.setFlyingFallDamage(enabled
                ? net.kyori.adventure.util.TriState.FALSE
                : net.kyori.adventure.util.TriState.NOT_SET);
    }

    private void sendNoclip(Player player, boolean enabled) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(raw)) {
                out.writeBoolean(enabled);
            }
            player.sendPluginMessage(this, "exfa:noclip", raw.toByteArray());
        } catch (IOException ignored) {
        }
    }

    public void askTp(Player admin, double x, double y, double z, String world) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(raw)) {
                out.writeDouble(x);
                out.writeDouble(y);
                out.writeDouble(z);
                out.writeUTF(world == null ? "" : world);
            }
            admin.sendPluginMessage(this, "exfa:asktp", raw.toByteArray());
        } catch (IOException ignored) {
        }
    }

    public void hideVanishedFrom(Player joiner) {
        if (joiner.hasPermission("exfa.vanish.see")) {
            return;
        }
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (vanished(online)) {
                joiner.hidePlayer(this, online);
            }
        }
    }

    public boolean toggleStun(Player player) {
        UUID id = player.getUniqueId();
        if (!stunned.add(id)) {
            stunned.remove(id);
            return false;
        }
        if (player.isInsideVehicle()) {
            player.leaveVehicle();
        }
        return true;
    }

    public boolean stunned(Player player) {
        return stunned.contains(player.getUniqueId());
    }

    public void clearStun(Player player) {
        stunned.remove(player.getUniqueId());
    }

    public void saveWarp(String name, Location location) {
        if (location.getWorld() == null) {
            return;
        }
        writeWarp(warpKey(name), link == null ? serverName() : link.here(), location.getWorld().getName(), location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
        mirrorWarp(warpKey(name));
        if (players != null) {
            players.pushOnlineStaff();
        }
    }

    public void writeWarp(String name, String server, String world, double x, double y, double z, float yaw, float pitch) {
        String path = "warps." + name;
        data.set(path + ".server", server);
        data.set(path + ".world", world);
        data.set(path + ".x", x);
        data.set(path + ".y", y);
        data.set(path + ".z", z);
        data.set(path + ".yaw", yaw);
        data.set(path + ".pitch", pitch);
        save();
    }

    public void mirrorWarp(String name) {
        if (link == null) {
            return;
        }
        String path = "warps." + name;
        if (!data.contains(path + ".world")) {
            return;
        }
        link.mirror("warp", "set\n" + name + "\n" + data.getString(path + ".server", serverName()) + "\n"
                + data.getString(path + ".world", "world") + "\n"
                + data.getDouble(path + ".x") + "\n" + data.getDouble(path + ".y") + "\n" + data.getDouble(path + ".z") + "\n"
                + data.getDouble(path + ".yaw") + "\n" + data.getDouble(path + ".pitch"));
    }

    public void importWarp(String body) {
        if (body.startsWith("del\n")) {
            deleteWarp(warpKey(body.substring(4).trim()), false);
            return;
        }
        if (!body.startsWith("set\n")) {
            return;
        }
        String[] lines = body.substring(4).split("\n");
        if (lines.length < 8) {
            return;
        }
        try {
            writeWarp(lines[0], lines[1], lines[2], Double.parseDouble(lines[3]), Double.parseDouble(lines[4]), Double.parseDouble(lines[5]), Float.parseFloat(lines[6]), Float.parseFloat(lines[7]));
        } catch (NumberFormatException exception) {
            return;
        }
        if (players != null) {
            players.pushOnlineStaff();
        }
    }

    public void shareLocalWarps() {
        if (data.getConfigurationSection("warps") == null) {
            return;
        }
        String here = link == null ? serverName() : link.here();
        for (String name : data.getConfigurationSection("warps").getKeys(false)) {
            String home = data.getString("warps." + name + ".server", "");
            if (home.isBlank()) {
                data.set("warps." + name + ".server", here);
                save();
                home = here;
            }
            if (home.equalsIgnoreCase(here)) {
                mirrorWarp(name);
            }
        }
    }

    public boolean deleteWarp(String name) {
        return deleteWarp(name, true);
    }

    public boolean deleteWarp(String name, boolean mirror) {
        String key = warpKey(name);
        if (!data.isConfigurationSection("warps." + key) && !data.contains("warps." + key)) {
            return false;
        }
        data.set("warps." + key, null);
        save();
        if (mirror && link != null) {
            link.mirror("warp", "del\n" + key);
        }
        if (players != null) {
            players.pushOnlineStaff();
        }
        return true;
    }

    public String warpKey(String raw) {
        String name = raw == null ? "" : raw.trim();
        int at = name.lastIndexOf('@');
        return at > 0 ? name.substring(0, at) : name;
    }

    public String warpHome(String raw) {
        String key = warpKey(raw);
        String home = data.getString("warps." + key + ".server", "");
        if (!home.isBlank()) {
            return home;
        }
        return data.contains("warps." + key + ".world") ? (link == null ? serverName() : link.here()) : "";
    }

    public Location warp(String name) {
        String path = "warps." + warpKey(name);
        if (!data.contains(path + ".world")) {
            return null;
        }
        var world = Bukkit.getWorld(data.getString(path + ".world", ""));
        if (world == null) {
            return null;
        }
        return new Location(
                world,
                data.getDouble(path + ".x"),
                data.getDouble(path + ".y"),
                data.getDouble(path + ".z"),
                (float) data.getDouble(path + ".yaw"),
                (float) data.getDouble(path + ".pitch"));
    }

    public List<String> warps() {
        if (data.getConfigurationSection("warps") == null) {
            return List.of();
        }
        String here = link == null ? serverName() : link.here();
        List<String> names = new ArrayList<>();
        for (String name : data.getConfigurationSection("warps").getKeys(false)) {
            String home = data.getString("warps." + name + ".server", here);
            names.add(home.equalsIgnoreCase(here) ? name : name + "@" + home);
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public List<String> warpPayload() {
        if (data.getConfigurationSection("warps") == null) {
            return List.of();
        }
        String here = link == null ? serverName() : link.here();
        List<String> rows = new ArrayList<>();
        for (String name : data.getConfigurationSection("warps").getKeys(false)) {
            String path = "warps." + name;
            String home = data.getString(path + ".server", here);
            String label = home.equalsIgnoreCase(here) ? name : name + "@" + home;
            rows.add(label + "|" + home + "|" + data.getString(path + ".world", "")
                    + "|" + data.getDouble(path + ".x")
                    + "|" + data.getDouble(path + ".y")
                    + "|" + data.getDouble(path + ".z"));
        }
        rows.sort(String.CASE_INSENSITIVE_ORDER);
        return rows;
    }

    public org.bukkit.configuration.file.YamlConfiguration storedData() {
        return data;
    }

    public void addWarn(UUID id, String by, String reason) {
        String warnId = Long.toString(System.currentTimeMillis(), 36);
        List<String> lines = data.getStringList("warns." + id);
        lines.add(warnId + "|" + Instant.now() + "|" + by + "|" + reason);
        data.set("warns." + id, lines);
        save();
    }

    public boolean editWarn(UUID id, String warnId, String reason) {
        List<String> lines = new ArrayList<>(data.getStringList("warns." + id));
        boolean changed = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.equals(warnId) || line.startsWith(warnId + "|")) {
                String[] parts = line.split("\\|", 4);
                if (parts.length >= 4) {
                    lines.set(i, parts[0] + "|" + parts[1] + "|" + parts[2] + "|" + reason);
                } else {
                    lines.set(i, warnId + "|" + Instant.now() + "|EXFA|" + reason);
                }
                changed = true;
            }
        }
        if (!changed) {
            return false;
        }
        data.set("warns." + id, lines);
        save();
        return true;
    }

    public String feedWarns(String name) {
        UUID id = identityOf(name);
        StringBuilder text = new StringBuilder("list warns\n");
        if (id == null) {
            return text.toString();
        }
        for (String line : warns(id)) {
            String[] parts = line.split("\\|", 4);
            if (parts.length >= 4) {
                text.append(parts[0]).append('|').append(parts[3].replace('\n', ' ')).append('\n');
            } else if (!line.isBlank()) {
                text.append(Integer.toHexString(line.hashCode())).append('|').append(line.replace('\n', ' ')).append('\n');
            }
        }
        return text.toString();
    }

    public String feedPunish(String name) {
        StringBuilder text = new StringBuilder("list punish\n");
        ProfileBanList bans = Bukkit.getBanList(BanListType.PROFILE);
        PlayerProfile profile = profileOf(name);
        if (bans.isBanned(profile)) {
            BanEntry<PlayerProfile> entry = bans.getBanEntry(profile);
            String reason = entry == null || entry.getReason() == null ? "" : entry.getReason();
            text.append("ban|").append(reason.replace('\n', ' ')).append('\n');
        }
        UUID id = identityOf(name);
        Long until = id == null ? null : mutes.get(id);
        if (until != null && until > System.currentTimeMillis()) {
            long minutes = Math.max(1L, (until - System.currentTimeMillis()) / 60000L);
            text.append("mute|").append(minutes).append('\n');
        }
        return text.toString();
    }

    private static UUID identityOf(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        return OfflineItems.findId(name);
    }

    public boolean removeWarn(UUID id, String warnId) {
        List<String> lines = new ArrayList<>(data.getStringList("warns." + id));
        boolean removed = lines.removeIf(line -> line.equals(warnId) || line.startsWith(warnId + "|"));
        if (!removed) {
            return false;
        }
        data.set("warns." + id, lines);
        save();
        return true;
    }

    public Records records() {
        return records;
    }

    public Link link() {
        return link;
    }

    public String serverName() {
        String name = getConfig().getString("server-name", "local");
        return name == null || name.isBlank() ? "local" : name.trim();
    }

    public String linkSecret() {
        String secret = getConfig().getString("link-secret", "");
        return secret == null ? "" : secret.trim();
    }

    public List<String> peers() {
        List<String> names = getConfig().getStringList("peers");
        return names == null ? List.of() : names;
    }

    public void pushPlayers() {
        if (players != null) {
            players.pushOnlineStaff();
        }
    }

    public void mirror(String op, String rest) {
        if (link != null) {
            link.mirror(op, rest);
        }
    }

    public void defer(String name, String action) {
        String key = "later." + name.toLowerCase(java.util.Locale.ROOT);
        List<String> lines = stored(key);
        lines.add(action);
        store(key, lines);
    }

    public List<String> takeDeferred(String name) {
        String key = "later." + name.toLowerCase(java.util.Locale.ROOT);
        List<String> lines = stored(key);
        if (!lines.isEmpty()) {
            data.set(key, null);
            save();
        }
        return lines;
    }

    public void applyDeferred(Player player) {
        if (commands != null) {
            commands.applyLater(player);
        }
    }

    public void connect(Player carrier, String who, String server) {
        Player target = Bukkit.getPlayerExact(who);
        Player via = target != null ? target : carrier;
        if (via == null || server == null || server.isBlank()) {
            return;
        }
        byte[] move = (server + "\n" + who).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (link != null) {
            link.openChannel(via, "exfa:move");
        }
        via.sendPluginMessage(this, "exfa:move", move);
        if (carrier != null && carrier.isOnline()) {
            carrier.sendMessage("Перенос " + who + " на " + server + ".");
        }
    }

    public List<String> stored(String path) {
        return new ArrayList<>(data.getStringList(path));
    }

    public void store(String path, List<String> lines) {
        data.set(path, lines);
        save();
    }

    public Set<String> sectionKeys(String path) {
        if (data.getConfigurationSection(path) == null) {
            return java.util.Set.of();
        }
        return data.getConfigurationSection(path).getKeys(false);
    }

    public List<String> warns(UUID id) {
        return data.getStringList("warns." + id);
    }

    public void tempBan(String name, String source, String reason, Date expires) {
        ProfileBanList bans = Bukkit.getBanList(BanListType.PROFILE);
        bans.addBan(profileOf(name), reason, expires, source);
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            online.kick(Component.text(reason));
        }
    }

    public void ban(String name, String source, String reason) {
        ProfileBanList bans = Bukkit.getBanList(BanListType.PROFILE);
        bans.addBan(profileOf(name), reason, (Date) null, source);
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            online.kick(Component.text(reason));
        }
    }

    public boolean unban(String name) {
        ProfileBanList bans = Bukkit.getBanList(BanListType.PROFILE);
        PlayerProfile profile = profileOf(name);
        if (!bans.isBanned(profile)) {
            return false;
        }
        bans.pardon(profile);
        return true;
    }

    private static PlayerProfile profileOf(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getPlayerProfile();
        }
        UUID id = OfflineItems.findId(name);
        if (id != null) {
            return Bukkit.createProfile(id, name);
        }
        return Bukkit.createProfile(name);
    }

    private void loadMutes() {
        if (data.getConfigurationSection("mutes") == null) {
            return;
        }
        for (String key : data.getConfigurationSection("mutes").getKeys(false)) {
            mutes.put(UUID.fromString(key), data.getLong("mutes." + key));
        }
    }

    private void save() {
        try {
            data.save(dataFile);
        } catch (IOException exception) {
            getLogger().warning("Could not save EXFA data: " + exception.getMessage());
        }
    }

    private void hideShortCommands() {
        if (!(getServer().getCommandMap() instanceof SimpleCommandMap commands)) {
            return;
        }
        Map<String, Command> known = commands.getKnownCommands();
        for (String name : List.of(
                "tp", "tphere", "back", "heal", "feed", "god", "fly", "noclip", "speed", "vanish", "server", "at",
                "invsee", "endersee", "mute", "unmute", "spy", "warn", "warns", "tempban",
                "warp", "stun", "ban", "unban", "give", "kick", "spectate", "vital", "effect", "attribute", "tppos", "asktp", "historychat", "achat", "core", "unwarn")) {
            Command namespaced = known.get("exfa:" + name);
            if (namespaced != null && namespaced == known.get(name)) {
                known.remove(name);
            }
        }
    }
}

package ru.vedamirs.exfa;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.SimpleCommandMap;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class ExfaPlugin extends JavaPlugin {
    public static final String VERSION = "1.1.2";
    private final Map<UUID, Location> backs = new ConcurrentHashMap<>();
    private final Map<UUID, Long> mutes = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> vanished = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> spies = new ConcurrentHashMap<>();
    private final java.util.Set<UUID> stunned = ConcurrentHashMap.newKeySet();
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
        ExfaCommands commands = new ExfaCommands(this);
        InvseeListener inventory = new InvseeListener(this);
        ProtectionListener protection = new ProtectionListener(this);
        for (String name : List.of(
                "exfa", "tp", "tphere", "back", "invsee", "endersee", "heal", "feed", "god", "fly",
                "speed", "give", "kick", "spectate", "mute", "unmute", "spy", "warn", "warns", "tempban", "ban", "unban", "vanish", "stun", "warp", "vital")) {
            if (getCommand(name) == null) {
                continue;
            }
            getCommand(name).setExecutor(commands);
            getCommand(name).setTabCompleter(commands);
        }
        getServer().getPluginManager().registerEvents(inventory, this);
        getServer().getPluginManager().registerEvents(protection, this);
        new PlayerListChannel(this).register();
        new InspectChannel(this).register();
        SiteChannel.register(this);
        hideShortCommands();
        getServer().getOnlinePlayers().forEach(this::hideVanishedFrom);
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
        String path = "warps." + name;
        data.set(path + ".world", location.getWorld().getName());
        data.set(path + ".x", location.getX());
        data.set(path + ".y", location.getY());
        data.set(path + ".z", location.getZ());
        data.set(path + ".yaw", location.getYaw());
        data.set(path + ".pitch", location.getPitch());
        save();
    }

    public boolean deleteWarp(String name) {
        if (!data.isConfigurationSection("warps." + name) && !data.contains("warps." + name)) {
            return false;
        }
        data.set("warps." + name, null);
        save();
        return true;
    }

    public Location warp(String name) {
        String path = "warps." + name;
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
        return new ArrayList<>(data.getConfigurationSection("warps").getKeys(false));
    }

    public void addWarn(UUID id, String by, String reason) {
        List<String> lines = data.getStringList("warns." + id);
        lines.add(Instant.now() + " | " + by + " | " + reason);
        data.set("warns." + id, lines);
        save();
    }

    public List<String> warns(UUID id) {
        return data.getStringList("warns." + id);
    }

    public void tempBan(String name, String source, String reason, Date expires) {
        Bukkit.getBanList(BanList.Type.NAME).addBan(name, reason, expires, source);
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            online.kickPlayer(reason);
        }
    }

    public void ban(String name, String source, String reason) {
        Bukkit.getBanList(BanList.Type.NAME).addBan(name, reason, null, source);
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            online.kickPlayer(reason);
        }
    }

    public boolean unban(String name) {
        BanList bans = Bukkit.getBanList(BanList.Type.NAME);
        if (!bans.isBanned(name)) {
            return false;
        }
        bans.pardon(name);
        return true;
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
                "invsee", "endersee", "mute", "unmute", "spy", "warn", "warns", "tempban",
                "warp", "stun", "ban", "unban", "give", "kick", "spectate", "vital")) {
            Command namespaced = known.get("exfa:" + name);
            if (namespaced != null && namespaced == known.get(name)) {
                known.remove(name);
            }
        }
    }
}

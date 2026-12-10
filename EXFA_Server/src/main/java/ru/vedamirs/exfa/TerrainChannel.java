package ru.vedamirs.exfa;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

public final class TerrainChannel implements PluginMessageListener {
    public static final String CHANNEL = "exfa:terrain";
    private static final int MAX = 96;

    private final ExfaPlugin plugin;

    public TerrainChannel(ExfaPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, CHANNEL, this);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!CHANNEL.equals(channel) || !plugin.isEnabled() || !staff(player)) {
            return;
        }
        int centerX;
        int centerZ;
        int zoom;
        int size;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(message))) {
            if (!in.readBoolean()) {
                return;
            }
            centerX = in.readInt();
            centerZ = in.readInt();
            zoom = Math.max(1, Math.min(64, in.readUnsignedByte()));
            size = Math.max(16, Math.min(MAX, in.readUnsignedByte()));
        } catch (IOException exception) {
            return;
        }
        int sample = size;
        int step = zoom;
        World world = player.getWorld();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || !plugin.isEnabled()) {
                return;
            }
            send(player, world, centerX, centerZ, step, sample);
        });
    }

    private void send(Player player, World world, int centerX, int centerZ, int zoom, int size) {
        int originX = centerX - size * zoom / 2;
        int originZ = centerZ - size * zoom / 2;
        Map<Long, ChunkSnapshot> shots = new HashMap<>();
        byte[] cells = new byte[size * size];
        byte[] heights = new byte[size * size];
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                int blockX = originX + col * zoom;
                int blockZ = originZ + row * zoom;
                int chunkX = blockX >> 4;
                int chunkZ = blockZ >> 4;
                if (!world.isChunkLoaded(chunkX, chunkZ)) {
                    continue;
                }
                long key = (((long) chunkX) << 32) ^ (chunkZ & 0xFFFFFFFFL);
                ChunkSnapshot shot = shots.get(key);
                if (shot == null) {
                    shot = world.getChunkAt(chunkX, chunkZ).getChunkSnapshot(false, false, false);
                    shots.put(key, shot);
                }
                int localX = blockX & 15;
                int localZ = blockZ & 15;
                int y = shot.getHighestBlockYAt(localX, localZ);
                Material type = y <= world.getMinHeight() ? Material.AIR : shot.getBlockType(localX, y, localZ);
                int index = row * size + col;
                cells[index] = color(type);
                heights[index] = (byte) Math.max(0, Math.min(255, y));
            }
        }
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            out.writeBoolean(false);
            out.writeByte(size);
            out.write(cells);
            out.write(heights);
            player.sendPluginMessage(plugin, CHANNEL, raw.toByteArray());
        } catch (IOException ignored) {
        }
    }

    private static byte color(Material type) {
        if (type == null || type.isAir()) {
            return 13;
        }
        String name = type.name();
        if (name.contains("WATER") || name.contains("KELP") || name.contains("SEAGRASS")) {
            return 5;
        }
        if (name.contains("LAVA")) {
            return 11;
        }
        if (name.contains("SNOW") || name.contains("ICE") || name.contains("POWDER")) {
            return 8;
        }
        if (name.contains("SAND") || name.contains("GRAVEL")) {
            return 4;
        }
        if (name.contains("LEAVES") || name.contains("AZALEA") || name.contains("MOSS")) {
            return 6;
        }
        if (name.contains("GRASS") || name.contains("FERN") || name.equals("DIRT_PATH")) {
            return (byte) (name.equals("DIRT_PATH") ? 12 : 1);
        }
        if (name.contains("LOG") || name.contains("WOOD") || name.contains("STEM") || name.contains("PLANKS")) {
            return 7;
        }
        if (name.contains("DEEPSLATE") || name.contains("BLACKSTONE") || name.contains("BASALT")) {
            return 10;
        }
        if (name.contains("NETHERRACK") || name.contains("CRIMSON") || name.contains("WARPED") || name.contains("SOUL")) {
            return 9;
        }
        if (name.contains("DIRT") || name.contains("MUD") || name.contains("ROOTED") || name.contains("PODZOL") || name.contains("MYCELIUM")) {
            return 2;
        }
        if (name.contains("STONE") || name.contains("ORE") || name.contains("ANDESITE") || name.contains("DIORITE") || name.contains("GRANITE") || name.contains("TUFF") || name.contains("TERRACOTTA")) {
            return 3;
        }
        return 13;
    }

    private static boolean staff(Player player) {
        return player.isOp()
                || player.hasPermission("exfa.help")
                || player.hasPermission("exfa.tp");
    }
}

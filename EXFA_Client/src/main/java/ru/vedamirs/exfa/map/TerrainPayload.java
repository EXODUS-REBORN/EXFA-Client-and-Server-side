package ru.vedamirs.exfa.map;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class TerrainPayload implements CustomPacketPayload {
    public static final int SIZE = 80;
    public static final CustomPacketPayload.Type<TerrainPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("exfa", "terrain"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TerrainPayload> CODEC =
            StreamCodec.of(TerrainPayload::encode, TerrainPayload::decode);

    private static byte[] cells = new byte[0];
    private static byte[] heights = new byte[0];
    private static int shown = SIZE;

    private final boolean request;
    private final int centerX;
    private final int centerZ;
    private final int zoom;
    private final int grid;
    private final byte[] gridCells;
    private final byte[] gridHeights;

    private TerrainPayload(boolean request, int centerX, int centerZ, int zoom, int grid, byte[] cells, byte[] heights) {
        this.request = request;
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.zoom = zoom;
        this.grid = grid;
        this.gridCells = cells == null ? new byte[0] : cells;
        this.gridHeights = heights == null ? new byte[0] : heights;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
        PayloadTypeRegistry.playC2S().register(TYPE, CODEC);
        ClientPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> {
            if (payload.request) {
                return;
            }
            context.client().execute(() -> {
                cells = payload.gridCells;
                heights = payload.gridHeights;
                shown = Math.max(1, payload.grid);
            });
        });
    }

    public static void request(double x, double z, int zoom) {
        if (Minecraft.getInstance().getConnection() == null) {
            return;
        }
        ClientPlayNetworking.send(new TerrainPayload(true, (int) Math.floor(x), (int) Math.floor(z), zoom, 0, new byte[0], new byte[0]));
    }

    public static byte[] cells() {
        return cells;
    }

    public static byte[] heights() {
        return heights.length == 0 ? null : heights;
    }

    public static int size() {
        return Math.max(1, shown);
    }

    private static void encode(RegistryFriendlyByteBuf buf, TerrainPayload payload) {
        buf.writeBoolean(payload.request);
        if (payload.request) {
            buf.writeInt(payload.centerX);
            buf.writeInt(payload.centerZ);
            buf.writeByte(payload.zoom);
            buf.writeByte(SIZE);
            return;
        }
        buf.writeByte(payload.grid);
        buf.writeBytes(payload.gridCells);
        buf.writeBytes(payload.gridHeights);
    }

    private static TerrainPayload decode(RegistryFriendlyByteBuf buf) {
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            boolean request = in.readBoolean();
            if (request) {
                return new TerrainPayload(true, in.readInt(), in.readInt(), in.readUnsignedByte(), 0, new byte[0], new byte[0]);
            }
            int grid = in.readUnsignedByte();
            int count = grid * grid;
            return new TerrainPayload(false, 0, 0, 0, grid, in.readNBytes(count), in.readNBytes(count));
        } catch (IOException exception) {
            return new TerrainPayload(false, 0, 0, 0, 0, new byte[0], new byte[0]);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

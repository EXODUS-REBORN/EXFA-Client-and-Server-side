package ru.vedamirs.exfa;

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

public final class AskTpPayload implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AskTpPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("exfa", "asktp"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AskTpPayload> CODEC =
            StreamCodec.of(AskTpPayload::encode, AskTpPayload::decode);

    private final double x;
    private final double y;
    private final double z;
    private final String world;

    public AskTpPayload(double x, double y, double z, String world) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.world = world == null ? "" : world;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
        ClientPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) ->
                context.client().execute(() ->
                        Minecraft.getInstance().setScreen(new MapTpScreen(payload.x, payload.y, payload.z, payload.world))));
    }

    private static void encode(RegistryFriendlyByteBuf buf, AskTpPayload payload) {
        buf.writeDouble(payload.x);
        buf.writeDouble(payload.y);
        buf.writeDouble(payload.z);
        buf.writeUtf(payload.world);
    }

    private static AskTpPayload decode(RegistryFriendlyByteBuf buf) {
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            return new AskTpPayload(in.readDouble(), in.readDouble(), in.readDouble(), in.readUTF());
        } catch (IOException exception) {
            return new AskTpPayload(0, 0, 0, "");
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

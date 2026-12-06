package ru.vedamirs.exfa;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class SitePayload implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SitePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("exfa", "site"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SitePayload> CODEC =
            StreamCodec.of((buf, payload) -> buf.writeUtf(payload.origin), SitePayload::decode);

    private final String origin;

    private SitePayload(String origin) {
        this.origin = origin;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
        ClientPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) ->
                context.client().execute(() -> ru.vedamirs.exfa.browser.ClientSettings.acceptSite(payload.origin)));
    }

    private static SitePayload decode(RegistryFriendlyByteBuf buf) {
        if (buf.readableBytes() < 2) {
            return new SitePayload("");
        }
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(data))) {
            return new SitePayload(input.readUTF());
        } catch (IOException exception) {
            return new SitePayload("");
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

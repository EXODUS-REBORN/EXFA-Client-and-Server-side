package ru.vedamirs.exfa;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class InspectPayload implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<InspectPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("exfa", "inspect"));
    public static final StreamCodec<RegistryFriendlyByteBuf, InspectPayload> CODEC =
            StreamCodec.of(InspectPayload::encode, InspectPayload::decode);

    private final String view;
    private final String name;
    private final String body;

    private InspectPayload(String view, String name, String body) {
        this.view = view;
        this.name = name;
        this.body = body;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
        PayloadTypeRegistry.playC2S().register(TYPE, CODEC);
        ClientPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (payload.body != null && payload.body.startsWith("list ")) {
                        ListFeed.accept(payload.body);
                    } else if (payload.body != null && payload.body.startsWith("feed ")) {
                        StaffFeed.accept(payload.body);
                    } else {
                        Inspection.accept(payload.body);
                    }
                }));
    }

    public static void send(String view, String name) {
        if (Minecraft.getInstance().getConnection() == null) {
            return;
        }
        ClientPlayNetworking.send(new InspectPayload(view, name, ""));
    }

    private static void encode(RegistryFriendlyByteBuf buf, InspectPayload payload) {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(raw)) {
            output.writeUTF(payload.view == null ? "inv" : payload.view);
            output.writeUTF(payload.name == null ? "" : payload.name);
        } catch (IOException exception) {
            return;
        }
        buf.writeBytes(raw.toByteArray());
    }

    private static InspectPayload decode(RegistryFriendlyByteBuf buf) {
        if (buf.readableBytes() < 2) {
            return new InspectPayload("", "", "");
        }
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(data))) {
            return new InspectPayload("", "", input.readUTF());
        } catch (IOException exception) {
            return new InspectPayload("", "", "");
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

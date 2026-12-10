package ru.vedamirs.exfa;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class NoclipState {
    public static final CustomPacketPayload.Type<Payload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("exfa", "noclip"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC =
            StreamCodec.of(Payload::encode, Payload::decode);

    private static volatile boolean enabled;
    private static boolean applied;

    private NoclipState() {
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
        ClientPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) ->
                context.client().execute(() -> apply(payload.enabled)));
        ClientTickEvents.START_CLIENT_TICK.register(NoclipState::tick);
    }

    public static boolean enabled() {
        return enabled;
    }

    public static boolean shouldPass(LocalPlayer player) {
        return enabled && player != null && player.getAbilities().flying;
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        boolean pass = enabled && player.getAbilities().flying;
        if (pass) {
            player.noPhysics = true;
            applied = true;
        } else if (applied) {
            player.noPhysics = false;
            applied = false;
        }
    }

    private static void apply(boolean next) {
        enabled = next;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        boolean pass = next && player.getAbilities().flying;
        player.noPhysics = pass;
        applied = pass;
    }

    public record Payload(boolean enabled) implements CustomPacketPayload {
        private static void encode(RegistryFriendlyByteBuf buf, Payload payload) {
            buf.writeBoolean(payload.enabled);
        }

        private static Payload decode(RegistryFriendlyByteBuf buf) {
            if (buf.readableBytes() < 1) {
                return new Payload(false);
            }
            byte[] data = new byte[buf.readableBytes()];
            buf.readBytes(data);
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
                return new Payload(in.readBoolean());
            } catch (IOException exception) {
                return new Payload(false);
            }
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}

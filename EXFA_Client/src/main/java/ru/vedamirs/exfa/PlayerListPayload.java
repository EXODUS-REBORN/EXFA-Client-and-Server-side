package ru.vedamirs.exfa;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class PlayerListPayload implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PlayerListPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("exfa", "players"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerListPayload> CODEC =
            StreamCodec.of(PlayerListPayload::encode, PlayerListPayload::decode);

    private final List<ListedPlayers.Person> people;
    private final List<String> warps;
    private final boolean includesWarps;
    private final Map<String, double[]> positions;

    public PlayerListPayload(List<ListedPlayers.Person> people, List<String> warps, boolean includesWarps) {
        this(people, warps, includesWarps, Map.of());
    }

    public PlayerListPayload(List<ListedPlayers.Person> people, List<String> warps, boolean includesWarps, Map<String, double[]> positions) {
        this.people = people;
        this.warps = warps;
        this.includesWarps = includesWarps;
        this.positions = positions == null ? Map.of() : Map.copyOf(positions);
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
        PayloadTypeRegistry.playC2S().register(TYPE, CODEC);
        ClientPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) ->
                context.client().execute(() -> {
                    ListedPlayers.set(payload.people);
                    if (payload.includesWarps) {
                        ListedWarps.set(payload.warps);
                    }
                    if (!payload.positions.isEmpty()) {
                        ListedPlayers.applyPositions(payload.positions);
                    }
                    ru.vedamirs.exfa.map.MapBridge.invalidate();
                }));
    }

    public static void request() {
        if (Minecraft.getInstance().getConnection() == null) {
            return;
        }
        ClientPlayNetworking.send(new PlayerListPayload(List.of(), List.of(), false));
    }

    private static void encode(RegistryFriendlyByteBuf buf, PlayerListPayload payload) {
        buf.writeInt(payload.people.size());
        for (ListedPlayers.Person person : payload.people) {
            buf.writeUtf(person.name());
            buf.writeBoolean(person.online());
            buf.writeUtf(person.server() == null ? "" : person.server());
        }
        if (payload.includesWarps) {
            buf.writeInt(payload.warps.size());
            for (String warp : payload.warps) {
                buf.writeUtf(warp);
            }
        }
    }

    private static PlayerListPayload decode(RegistryFriendlyByteBuf buf) {
        if (buf.readableBytes() < 4) {
            return new PlayerListPayload(List.of(), List.of(), false);
        }
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int count = in.readInt();
            if (count < 0 || count > 4000) {
                return new PlayerListPayload(List.of(), List.of(), false);
            }
            List<ListedPlayers.Person> people = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                String name = in.readUTF();
                boolean online = in.readBoolean();
                String server = in.readUTF();
                people.add(new ListedPlayers.Person(name, online, server));
            }
            if (in.available() < 4) {
                return new PlayerListPayload(people, List.of(), false);
            }
            int warpCount = in.readInt();
            if (warpCount < 0 || warpCount > 1000) {
                return new PlayerListPayload(people, List.of(), false);
            }
            List<String> warps = new ArrayList<>(warpCount);
            for (int i = 0; i < warpCount; i++) {
                warps.add(in.readUTF());
            }
            if (in.available() > 0) {
                ListedPlayers.here(in.readUTF());
            }
            Map<String, double[]> positions = new HashMap<>();
            if (in.available() >= 4) {
                int posCount = in.readInt();
                if (posCount >= 0 && posCount <= 4000) {
                    for (int i = 0; i < posCount; i++) {
                        String name = in.readUTF();
                        positions.put(name.toLowerCase(Locale.ROOT), new double[] {in.readDouble(), in.readDouble(), in.readDouble()});
                    }
                }
            }
            return new PlayerListPayload(people, warps, true, positions);
        } catch (IOException exception) {
            return new PlayerListPayload(List.of(), List.of(), false);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package ru.vedamirs.exfa;

import io.github.trethore.graphene.api.Graphene;
import io.github.trethore.graphene.api.GrapheneContext;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import ru.vedamirs.exfa.browser.KeybindManager;
import ru.vedamirs.exfa.browser.LoginNoticeHud;
import ru.vedamirs.exfa.render.ExfaPipelines;
import ru.vedamirs.exfa.render.ExfaText;

public final class ExfaClient implements ClientModInitializer {
    public static final String VERSION = "1.2.20";
    private static GrapheneContext graphene;
    private static KeybindManager keys;

    @Override
    public void onInitializeClient() {
        PlayerListPayload.register();
        InspectPayload.register();
        SitePayload.register();
        NoclipState.register();
        AskTpPayload.register();
        ExfaPipelines.register();
        ExfaText.start();
        graphene = Graphene.register(ExfaClient.class);
        keys = new KeybindManager();
        LoginNoticeHud.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            keys.onClientTick(client);
            LoginNoticeHud.tick(client);
            ru.vedamirs.exfa.map.MapBridge.tick(client);
        });
    }

    public static GrapheneContext graphene() {
        if (graphene == null) {
            throw new IllegalStateException("Graphene has not initialized yet");
        }
        return graphene;
    }

    public static KeybindManager keys() {
        if (keys == null) {
            throw new IllegalStateException("Key bindings have not initialized yet");
        }
        return keys;
    }

    public static void command(Minecraft minecraft, String command) {
        if (minecraft.getConnection() == null) {
            return;
        }
        minecraft.getConnection().sendCommand(ExfaNames.line(command));
    }
}

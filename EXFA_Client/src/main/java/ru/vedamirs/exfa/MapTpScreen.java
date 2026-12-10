package ru.vedamirs.exfa;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import ru.vedamirs.exfa.render.ExfaText;
import ru.vedamirs.exfa.ui.Paint;

public final class MapTpScreen extends Screen {
    private final double x;
    private final double y;
    private final double z;
    private final String world;
    private EditBox nicks;
    private String value = "";
    private String note = "";

    public MapTpScreen(double x, double y, double z, String world) {
        super(Component.literal("Телепорт"));
        this.x = x;
        this.y = y;
        this.z = z;
        this.world = world == null ? "" : world;
    }

    @Override
    protected void init() {
        int boxW = 280;
        int boxX = (this.width - boxW) / 2;
        int boxY = this.height / 2 - 10;
        nicks = new EditBox(this.font, boxX, boxY, boxW, 20, Component.literal("ники"));
        nicks.setMaxLength(256);
        nicks.setHint(Component.literal("ник1, ник2 (пусто = вы)"));
        nicks.setValue(value);
        nicks.setResponder(text -> value = text);
        addRenderableWidget(nicks);
        setFocused(nicks);
        nicks.setFocused(true);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int cardW = 320;
        int cardH = 140;
        int cardX = (this.width - cardW) / 2;
        int cardY = this.height / 2 - 60;
        Paint.surface(graphics, cardX, cardY, cardW, cardH, 12, false, 1.0F);
        ExfaText.draw(graphics, "Кого телепортировать?", cardX + 16, cardY + 14, 0xFFF4F7FB);
        ExfaText.draw(graphics, String.format(Locale.ROOT, "%.1f %.1f %.1f", x, y, z), cardX + 16, cardY + 32, 0xFFB7C0CE);
        super.render(graphics, mouseX, mouseY, partialTick);
        int hintY = this.height / 2 + 18;
        for (String tip : suggestions()) {
            ExfaText.draw(graphics, tip, cardX + 16, hintY, 0xFF8E98A8);
            hintY += ExfaText.lineHeight() + 2;
            if (hintY > cardY + cardH - 12) {
                break;
            }
        }
        Paint.surface(graphics, cardX + cardW - 100, cardY + cardH - 34, 84, 22, 8, false, 1.0F);
        ExfaText.draw(graphics, "Телепорт", cardX + cardW - 88, cardY + cardH - 28, 0xFFF4F7FB);
        if (!note.isBlank()) {
            ExfaText.draw(graphics, note, cardX + 16, cardY + cardH - 28, 0xFFFF8A8A);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean handled) {
        int cardW = 320;
        int cardH = 140;
        int cardX = (this.width - cardW) / 2;
        int cardY = this.height / 2 - 60;
        if (event.button() == 0
                && event.x() >= cardX + cardW - 100 && event.x() <= cardX + cardW - 16
                && event.y() >= cardY + cardH - 34 && event.y() <= cardY + cardH - 12) {
            confirm();
            return true;
        }
        return super.mouseClicked(event, handled);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) {
            confirm();
            return true;
        }
        return super.keyPressed(event);
    }

    private void confirm() {
        if (remoteWarp()) {
            note = "Чужой варп";
            return;
        }
        String nicks = value == null ? "" : value.trim();
        if (nicks.isBlank() && minecraft != null && minecraft.player != null) {
            nicks = minecraft.player.getGameProfile().name();
        }
        if (nicks.isBlank()) {
            onClose();
            return;
        }
        String worldArg = world.isBlank() ? "" : " " + world;
        String cleaned = nicks.replace(", ", ",").replace(" ,", ",");
        ExfaClient.command(minecraft, "tppos " + cleaned + " " + x + " " + y + " " + z + worldArg);
        onClose();
    }

    private boolean remoteWarp() {
        String here = ListedPlayers.here();
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        int iz = (int) Math.floor(z);
        for (ListedWarps.Warp warp : ListedWarps.details()) {
            if (warp.local(here)) {
                continue;
            }
            if ((int) Math.floor(warp.x()) == ix && (int) Math.floor(warp.y()) == iy && (int) Math.floor(warp.z()) == iz) {
                return true;
            }
        }
        return false;
    }

    private List<String> suggestions() {
        String typed = value == null ? "" : value;
        int comma = typed.lastIndexOf(',');
        String prefix = (comma >= 0 ? typed.substring(comma + 1) : typed).trim().toLowerCase(Locale.ROOT);
        List<String> tips = new ArrayList<>();
        for (ListedPlayers.Person person : ListedPlayers.get()) {
            if (!person.online()) {
                continue;
            }
            if (!prefix.isEmpty() && !person.name().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                continue;
            }
            String server = person.server() == null || person.server().isBlank() ? ListedPlayers.here() : person.server().split(",")[0];
            tips.add(person.name() + (server.isBlank() ? "" : " · " + server));
            if (tips.size() >= 5) {
                break;
            }
        }
        return tips;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

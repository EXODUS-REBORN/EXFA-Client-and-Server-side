package ru.vedamirs.exfa.browser;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerSkin;
import org.lwjgl.glfw.GLFW;
import ru.vedamirs.exfa.ExfaScreen;
import ru.vedamirs.exfa.render.ExfaText;
import ru.vedamirs.exfa.render.VectorGraphics;
import ru.vedamirs.exfa.ui.Paint;

public final class ContextMenuScreen extends Screen {
    private static final int DEAD_ZONE = 64;

    private final Screen parent;
    private final PlayerTarget target;
    private final List<Entry> entries = new ArrayList<>();
    private double pointerX;
    private double pointerY;
    private boolean committed;
    private int cardWidth = 120;
    private int cardHeight = 30;
    private int menuRadius = 150;

    private ContextMenuScreen(Minecraft minecraft, Screen parent) {
        super(Component.translatable("menu.vedamirs_browser.title"));
        this.parent = parent;
        this.target = PlayerTargetManager.resolve(minecraft);
        if (target != null) {
            Component profile = Component.translatable(target.self()
                    ? "menu.vedamirs_browser.profile.self"
                    : "menu.vedamirs_browser.profile");
            Component nick = Component.literal(target.name());
            entries.add(new Entry(profile, nick, PlayerPageResolver.profile(target.uuid()), true, null, false));
            entries.add(new Entry(
                    Component.translatable(target.self()
                            ? "menu.vedamirs_browser.inventory.game.self"
                            : "menu.vedamirs_browser.inventory.game"),
                    Component.translatable("menu.vedamirs_browser.inventory.game.hint"),
                    null,
                    true,
                    "invsee " + target.name(),
                    false
            ));
            entries.add(new Entry(
                    Component.translatable(target.self()
                            ? "menu.vedamirs_browser.inventory.site.self"
                            : "menu.vedamirs_browser.inventory.site"),
                    nick,
                    PlayerPageResolver.inventory(target.uuid()),
                    true,
                    null,
                    false
            ));
            Component subject = target.self()
                    ? Component.translatable("menu.vedamirs_browser.gamemode.self")
                    : Component.literal(target.name());
            String modeTarget = target.self() ? "" : " " + target.name();
            entries.add(new Entry(
                    Component.translatable("menu.vedamirs_browser.gamemode.survival"),
                    subject,
                    null,
                    false,
                    "gamemode survival" + modeTarget,
                    false
            ));
            entries.add(new Entry(
                    Component.translatable("menu.vedamirs_browser.gamemode.creative"),
                    subject,
                    null,
                    false,
                    "gamemode creative" + modeTarget,
                    false
            ));
            entries.add(new Entry(
                    Component.translatable("menu.vedamirs_browser.gamemode.spectator"),
                    subject,
                    null,
                    false,
                    "gamemode spectator" + modeTarget,
                    false
            ));
        }
        entries.add(new Entry(
                Component.literal(ClientSettings.autoApprove() ? "Авто-вход: вкл" : "Авто-вход: выкл"),
                Component.literal("Только свой ник"),
                null,
                false,
                "approve",
                false
        ));
        entries.add(new Entry(
                Component.translatable("menu.vedamirs_browser.panel"),
                Component.translatable("menu.vedamirs_browser.panel.hint"),
                null,
                false,
                null,
                true
        ));
        entries.add(new Entry(
                Component.translatable("menu.vedamirs_browser.home"),
                Component.translatable("menu.vedamirs_browser.home.subtitle"),
                PlayerPageResolver.home(),
                false,
                null,
                false
        ));
    }

    public static ContextMenuScreen create(Minecraft minecraft, Screen parent) {
        return new ContextMenuScreen(minecraft, parent);
    }

    @Override
    protected void init() {
        pointerX = this.width / 2.0;
        pointerY = this.height / 2.0;
    }

    @Override
    public void tick() {
        if (minecraft != null && !ru.vedamirs.exfa.ExfaClient.keys().held(minecraft)) {
            choose();
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        VectorGraphics.drawBlur(graphics);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        pointerX = mouseX;
        pointerY = mouseY;
        int wheelAlpha = (ClientSettings.wheelColor() >>> 24) & 0xFF;
        int veil = (Math.round(0x4C * wheelAlpha / 255.0F) << 24) | 0x080B12;
        VectorGraphics.drawRoundedRect(graphics, 0.0F, 0.0F, this.width, this.height, 0.0F, Paint.tone(veil));
        layoutCards();

        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int hovered = hoveredIndex();
        for (int i = 0; i < entries.size(); i++) {
            double angle = RadialSelection.itemAngle(i, entries.size());
            int cardX = centerX + (int) Math.round(Math.cos(angle) * menuRadius) - cardWidth / 2;
            int cardY = centerY + (int) Math.round(Math.sin(angle) * menuRadius) - cardHeight / 2;
            drawCard(graphics, entries.get(i), cardX, cardY, i == hovered);
        }

        drawHub(graphics, centerX, centerY, target != null && target.self() && hovered < 0);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            cancel();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        pointerX = mouseX;
        pointerY = mouseY;
        super.mouseMoved(mouseX, mouseY);
    }

    private void choose() {
        if (committed || minecraft == null) {
            return;
        }
        committed = true;
        int index = hoveredIndex();
        if (index < 0) {
            if (target != null && target.self()) {
                BrowserSessionManager.open(minecraft, PlayerPageResolver.skin(), parent);
                return;
            }
            minecraft.setScreen(parent);
            return;
        }
        entries.get(index).open(minecraft, parent, target == null ? null : target.name());
    }

    private void cancel() {
        if (committed || minecraft == null) {
            return;
        }
        committed = true;
        minecraft.setScreen(parent);
    }

    private int hoveredIndex() {
        int zone = DEAD_ZONE;
        return RadialSelection.index(pointerX, pointerY, this.width / 2.0, this.height / 2.0, entries.size(), zone);
    }

    private void layoutCards() {
        int pad = 8;
        int line = Math.max(1, ExfaText.lineHeight());
        int widest = 48;
        for (Entry entry : entries) {
            widest = Math.max(widest, ExfaText.width(entry.title().getString()));
            widest = Math.max(widest, ExfaText.width(entry.subtitle().getString()));
        }
        cardWidth = widest + pad * 2 + ru.vedamirs.exfa.ui.ButtonIcons.pad(entries.get(0).title().getString());
        cardHeight = line * 2 + pad * 2;
        int count = Math.max(entries.size(), 2);
        int hubClear = 78 + Math.max(cardWidth, cardHeight) / 2 + 18;
        int edge = screenEdge(cardWidth, cardHeight, count);
        int limit = Math.max(80, edge);
        int start = Math.min(hubClear, limit);
        int radius = limit;
        for (int candidate = start; candidate <= limit; candidate += 4) {
            if (!cardsOverlap(candidate, count, cardWidth, cardHeight, 14)) {
                radius = candidate;
                break;
            }
        }
        menuRadius = radius;
    }

    private int screenEdge(int cardWidth, int cardHeight, int count) {
        int limit = Math.max(80, Math.min(this.width, this.height));
        for (int i = 0; i < count; i++) {
            double angle = RadialSelection.itemAngle(i, count);
            double cos = Math.abs(Math.cos(angle));
            double sin = Math.abs(Math.sin(angle));
            if (cos > 0.05) {
                limit = Math.min(limit, (int) ((this.width / 2.0 - cardWidth / 2.0 - 6) / cos));
            }
            if (sin > 0.05) {
                limit = Math.min(limit, (int) ((this.height / 2.0 - cardHeight / 2.0 - 6) / sin));
            }
        }
        return Math.max(80, limit);
    }

    private boolean cardsOverlap(int radius, int count, int cardWidth, int cardHeight, int gap) {
        for (int i = 0; i < count; i++) {
            double a = RadialSelection.itemAngle(i, count);
            double b = RadialSelection.itemAngle((i + 1) % count, count);
            int dx = (int) Math.round(Math.cos(a) * radius - Math.cos(b) * radius);
            int dy = (int) Math.round(Math.sin(a) * radius - Math.sin(b) * radius);
            if (Math.abs(dx) < cardWidth + gap && Math.abs(dy) < cardHeight + gap) {
                return true;
            }
        }
        return false;
    }

    private void drawHub(GuiGraphics graphics, int centerX, int centerY, boolean chosen) {
        PlayerSkin skin = target == null ? null : target.skin();
        Component label = hubLabel();
        String text = label.getString();
        int faceSize = skin == null ? 0 : 26;
        int hubWidth = Math.max(faceSize + 20, ExfaText.width(text) + 20);
        int hubHeight = faceSize == 0 ? Math.max(ExfaText.lineHeight() + 10, 28) : faceSize + ExfaText.lineHeight() + 10;
        int x = centerX - hubWidth / 2;
        int y = centerY - hubHeight / 2;
        if (!ru.vedamirs.exfa.render.GradientFill.plate(graphics, x, y, hubWidth, hubHeight, 14, ru.vedamirs.exfa.ui.GradientStyle.Target.WHEEL)) {
            Paint.surface(graphics, x, y, hubWidth, hubHeight, 14, chosen, 1.0F, ClientSettings.wheelColor());
        }
        if (skin != null) {
            drawFace(graphics, skin, centerX - faceSize / 2, y + 5, faceSize);
        }
        int textY = skin == null ? centerY - ExfaText.lineHeight() / 2 : y + faceSize + 4;
        ExfaText.draw(graphics, text, centerX - ExfaText.width(text) / 2.0F, textY, wheelInk(0xFFF4F7FB));
    }

    private Component hubLabel() {
        if (target == null) {
            return Component.translatable("menu.vedamirs_browser.no_player");
        }
        if (target.self()) {
            return Component.translatable("menu.vedamirs_browser.you", target.name());
        }
        return Component.translatable("menu.vedamirs_browser.target", target.name());
    }

    private int wheelInk(int color) {
        int cover = (ClientSettings.wheelColor() >>> 24) & 0xFF;
        int alpha = ((color >>> 24) & 0xFF) * cover / 255;
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private void drawCard(GuiGraphics graphics, Entry entry, int x, int y, boolean hovered) {
        if (!ru.vedamirs.exfa.render.GradientFill.plate(graphics, x, y, cardWidth, cardHeight, 10, ru.vedamirs.exfa.ui.GradientStyle.Target.WHEEL)) {
            Paint.surface(graphics, x, y, cardWidth, cardHeight, 10, hovered, 1.0F, ClientSettings.wheelColor());
        }
        int pad = 8;
        String title = entry.title().getString();
        String subtitle = entry.subtitle().getString();
        String svg = ru.vedamirs.exfa.ui.ButtonIcons.of(title);
        int icon = svg == null ? 0 : Math.min(16, Math.max(10, cardHeight - 10));
        if (icon > 0) {
            VectorGraphics.drawSVG(graphics, svg, x + 6, y + (cardHeight - icon) / 2.0F, icon, icon, wheelInk(0xFFF4F7FB));
        }
        int textX = x + pad + (icon > 0 ? icon + 4 : 0);
        ExfaText.draw(graphics, title, textX, y + pad, wheelInk(0xFFF4F7FB));
        ExfaText.draw(graphics, subtitle, textX, y + pad + ExfaText.lineHeight(), wheelInk(0xFFB7C0CE));
    }

    private void drawFace(GuiGraphics graphics, PlayerSkin skin, int x, int y, int size) {
        PlayerFaceRenderer.draw(graphics, skin, x, y, size);
    }

    private record Entry(Component title, Component subtitle, String url, boolean face, String command, boolean panel) {
        private void open(Minecraft minecraft, Screen returnTo, String suggested) {
            if (panel) {
                minecraft.setScreen(new ExfaScreen(suggested));
                return;
            }
            if ("approve".equals(command)) {
                ClientSettings.toggle();
                minecraft.setScreen(null);
                return;
            }
            if (command != null) {
                minecraft.setScreen(null);
                if (minecraft.getConnection() != null) {
                    minecraft.getConnection().sendCommand(ru.vedamirs.exfa.ExfaNames.line(command));
                }
                return;
            }
            BrowserSessionManager.open(minecraft, url, returnTo);
        }
    }
}

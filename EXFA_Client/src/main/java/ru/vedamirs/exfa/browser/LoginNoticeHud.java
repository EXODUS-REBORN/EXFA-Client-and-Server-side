package ru.vedamirs.exfa.browser;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class LoginNoticeHud {
    public static final int CARD_WIDTH = 236;
    public static final int CARD_HEIGHT = 96;

    private static KeyMapping allowKey;
    private static KeyMapping punishKey;
    private static KeyMapping rejectKey;
    private static KeyMapping focusKey;

    private LoginNoticeHud() {
    }

    public static void register() {
        allowKey = bind(LoginAction.ALLOW);
        punishKey = bind(LoginAction.PUNISH);
        rejectKey = bind(LoginAction.REJECT);
        focusKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.vedamirs_browser.notice",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_CONTROL,
                KeybindManager.CATEGORY
        ));
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("exfa", "login_notices"),
                (graphics, tickCounter) -> {
                    Minecraft minecraft = Minecraft.getInstance();
                    if (minecraft.screen != null || minecraft.player == null) {
                        return;
                    }
                    render(graphics, minecraft.font, LoginNoticeMonitor.notices(), -1, -1);
                }
        );
    }

    public static void tick(Minecraft minecraft) {
        LoginNoticeMonitor.tick(minecraft);
        boolean allow = allowKey.consumeClick();
        boolean punish = punishKey.consumeClick();
        boolean reject = rejectKey.consumeClick();
        boolean focus = focusKey.consumeClick();
        List<LoginNotice> notices = LoginNoticeMonitor.notices();
        if (minecraft.screen instanceof LoginNoticeScreen) {
            if (notices.isEmpty()) {
                minecraft.setScreen(null);
            }
            return;
        }
        if (notices.isEmpty() || minecraft.screen != null) {
            return;
        }
        if (focus) {
            minecraft.setScreen(new LoginNoticeScreen());
            return;
        }
        LoginNotice primary = notices.get(0);
        if (allow) {
            LoginNoticeMonitor.activate(primary, LoginAction.ALLOW);
        } else if (punish) {
            LoginNoticeMonitor.activate(primary, LoginAction.PUNISH);
        } else if (reject) {
            LoginNoticeMonitor.activate(primary, LoginAction.REJECT);
        }
    }

    public static List<ClickTarget> layout(int guiWidth, int guiHeight, List<LoginNotice> notices) {
        List<ClickTarget> targets = new ArrayList<>();
        int shown = Math.min(3, notices.size());
        int bottom = guiHeight - 6;
        int x = Math.max(4, guiWidth - CARD_WIDTH - 6);
        for (int index = 0; index < shown; index++) {
            int y = bottom - CARD_HEIGHT - index * (CARD_HEIGHT + 6);
            int buttonY = y + CARD_HEIGHT - 24;
            int buttonX = x + 8;
            int gap = 4;
            int buttonWidth = (CARD_WIDTH - 16 - gap * 2) / 3;
            LoginNotice notice = notices.get(index);
            targets.add(new ClickTarget(notice, LoginAction.ALLOW, buttonX, buttonY, buttonWidth, 16));
            buttonX += buttonWidth + gap;
            targets.add(new ClickTarget(notice, LoginAction.PUNISH, buttonX, buttonY, buttonWidth, 16));
            buttonX += buttonWidth + gap;
            targets.add(new ClickTarget(notice, LoginAction.REJECT, buttonX, buttonY, x + CARD_WIDTH - 8 - buttonX, 16));
        }
        return targets;
    }

    public static void render(GuiGraphics graphics, Font font, List<LoginNotice> notices, int mouseX, int mouseY) {
        if (notices.isEmpty()) {
            return;
        }
        List<ClickTarget> targets = layout(graphics.guiWidth(), graphics.guiHeight(), notices);
        int shown = Math.min(3, notices.size());
        for (int index = 0; index < shown; index++) {
            LoginNotice notice = notices.get(index);
            ClickTarget allow = targets.get(index * 3);
            int x = allow.x() - 8;
            int y = allow.y() - (CARD_HEIGHT - 24);
            graphics.fill(x, y, x + CARD_WIDTH, y + CARD_HEIGHT, 0xF0141822);
            graphics.fill(x, y, x + CARD_WIDTH, y + 1, 0xFF2C3548);
            graphics.fill(x, y, x + 2, y + CARD_HEIGHT, 0xFFD7DEEA);
            graphics.drawString(font, "MINECRAFT", x + 10, y + 6, 0xFF8E98A8, false);
            graphics.drawString(font, Component.translatable("notice.vedamirs_browser.title"), x + 10, y + 17, 0xFFF4F7FB, false);
            String body = fit(font, Component.translatable("notice.vedamirs_browser.body", notice.playerLabel()).getString(), CARD_WIDTH - 20);
            graphics.drawString(font, body, x + 10, y + 31, 0xFFD5DBE6, false);
            graphics.drawString(font, fit(font, notice.ipLabel(), CARD_WIDTH - 20), x + 10, y + 43, 0xFF9AA6B8, false);
            if (index == 0 && !LoginNoticeMonitor.problem().isBlank()) {
                graphics.drawString(font, fit(font, LoginNoticeMonitor.problem(), CARD_WIDTH - 20), x + 10, y + 55, 0xFFFFB4B4, false);
            } else if (index == 0) {
                String hint = fit(font, Component.translatable("notice.vedamirs_browser.click", focusKey.getTranslatedKeyMessage()).getString(), CARD_WIDTH - 20);
                graphics.drawString(font, hint, x + 10, y + 55, 0xFF6E7888, false);
            }
            drawButton(graphics, font, allow, mouseX, mouseY);
            drawButton(graphics, font, targets.get(index * 3 + 1), mouseX, mouseY);
            drawButton(graphics, font, targets.get(index * 3 + 2), mouseX, mouseY);
        }
    }

    public static ClickTarget hit(int guiWidth, int guiHeight, List<LoginNotice> notices, double mouseX, double mouseY) {
        for (ClickTarget target : layout(guiWidth, guiHeight, notices)) {
            if (target.contains(mouseX, mouseY)) {
                return target;
            }
        }
        return null;
    }

    public static boolean matches(LoginAction action, net.minecraft.client.input.KeyEvent event) {
        KeyMapping mapping = switch (action) {
            case ALLOW -> allowKey;
            case PUNISH -> punishKey;
            case REJECT -> rejectKey;
        };
        return mapping != null && mapping.matches(event);
    }

    public static boolean matchesFocus(net.minecraft.client.input.KeyEvent event) {
        return focusKey != null && focusKey.matches(event);
    }

    private static void drawButton(GuiGraphics graphics, Font font, ClickTarget target, int mouseX, int mouseY) {
        boolean hover = target.contains(mouseX, mouseY);
        int fill = switch (target.action()) {
            case ALLOW -> hover ? 0xFFFFFFFF : 0xFFF3F5F8;
            case PUNISH -> hover ? 0xFFA34848 : 0xFF8C3A3A;
            case REJECT -> hover ? 0xFF2A3344 : 0xFF1C2330;
        };
        int text = target.action() == LoginAction.ALLOW ? 0xFF1A1E27 : 0xFFF7F8FB;
        graphics.fill(target.x(), target.y(), target.x() + target.width(), target.y() + target.height(), fill);
        if (target.action() == LoginAction.REJECT) {
            graphics.fill(target.x(), target.y(), target.x() + target.width(), target.y() + 1, 0xFF3A4458);
        }
        String label = Component.translatable(target.action().buttonKey()).getString();
        KeyMapping mapping = switch (target.action()) {
            case ALLOW -> allowKey;
            case PUNISH -> punishKey;
            case REJECT -> rejectKey;
        };
        String key = mapping.getTranslatedKeyMessage().getString();
        String shown = fit(font, label + " " + key, target.width() - 8);
        graphics.drawString(font, shown, target.x() + (target.width() - font.width(shown)) / 2, target.y() + 4, text, false);
    }

    private static KeyMapping bind(LoginAction action) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                action.translationKey(),
                InputConstants.Type.KEYSYM,
                action.defaultKey(),
                KeybindManager.CATEGORY
        ));
    }

    private static String fit(Font font, String text, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int end = text.length();
        while (end > 0 && font.width(text.substring(0, end) + ellipsis) > maxWidth) {
            end--;
        }
        return text.substring(0, Math.max(0, end)) + ellipsis;
    }

    public record ClickTarget(LoginNotice notice, LoginAction action, int x, int y, int width, int height) {
        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }
}

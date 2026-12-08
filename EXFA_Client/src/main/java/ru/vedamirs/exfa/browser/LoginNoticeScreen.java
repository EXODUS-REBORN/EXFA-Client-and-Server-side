package ru.vedamirs.exfa.browser;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class LoginNoticeScreen extends Screen {
    public LoginNoticeScreen() {
        super(Component.translatable("notice.vedamirs_browser.title"));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ru.vedamirs.exfa.render.VectorGraphics.drawBlur(graphics);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        LoginNoticeHud.render(graphics, this.font, LoginNoticeMonitor.notices(), mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return true;
        }
        LoginNoticeHud.ClickTarget target = LoginNoticeHud.hit(
                this.width,
                this.height,
                LoginNoticeMonitor.notices(),
                event.x(),
                event.y()
        );
        if (target != null) {
            LoginNoticeMonitor.activate(target.notice(), target.action());
            onClose();
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE || LoginNoticeHud.matchesFocus(event)) {
            onClose();
            return true;
        }
        for (LoginAction action : LoginAction.values()) {
            if (LoginNoticeHud.matches(action, event)) {
                var notices = LoginNoticeMonitor.notices();
                if (!notices.isEmpty()) {
                    LoginNoticeMonitor.activate(notices.get(0), action);
                }
                onClose();
                return true;
            }
        }
        return true;
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(null);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

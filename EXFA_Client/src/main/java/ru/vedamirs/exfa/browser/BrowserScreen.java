package ru.vedamirs.exfa.browser;

import io.github.trethore.graphene.fabric.api.screen.GrapheneScreens;
import io.github.trethore.graphene.fabric.api.widget.GrapheneWebViewWidget;
import java.net.URI;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

public final class BrowserScreen extends Screen {
    private static final int HEADER_HEIGHT = 36;

    private final BrowserManager browser;
    private Screen returnTo;
    private String initialUrl;
    private String errorText;
    private String pendingExternal;
    private Button backButton;
    private Button forwardButton;
    private Button reloadButton;
    private int webX;
    private int webY;
    private int webWidth;
    private int webHeight;
    private int openX;
    private int openY;
    private int openWidth;
    private int openHeight;
    private int cancelX;
    private int cancelY;
    private int cancelWidth;
    private int cancelHeight;

    public BrowserScreen(String url, Screen returnTo) {
        super(Component.translatable("browser.vedamirs_browser.title"));
        this.initialUrl = url;
        this.returnTo = returnTo;
        this.browser = new BrowserManager(this::offerExternal, this::showError, this::clearError);
        GrapheneScreens.setWebViewAutoCloseEnabled(this, false);
    }

    public void show(String url, Screen returnTo) {
        this.returnTo = returnTo;
        this.initialUrl = url;
        this.pendingExternal = null;
        this.errorText = null;
        browser.navigate(url);
    }

    private void offerExternal(String url) {
        if (url == null || url.isBlank() || url.equals(pendingExternal)) {
            return;
        }
        pendingExternal = url;
    }

    private void showError(String message) {
        if (message == null || message.isBlank()) {
            errorText = Component.translatable("browser.vedamirs_browser.error").getString();
            return;
        }
        errorText = message;
    }

    private void clearError() {
        errorText = null;
    }

    @Override
    protected void init() {
        int margin = 8;
        int buttonY = 8;
        int buttonHeight = 20;
        int x = margin;
        backButton = addRenderableWidget(Button.builder(Component.translatable("browser.vedamirs_browser.back"), button -> {
            browser.back();
            focusPage();
        }).bounds(x, buttonY, 58, buttonHeight).build());
        x += 62;
        forwardButton = addRenderableWidget(Button.builder(Component.translatable("browser.vedamirs_browser.forward"), button -> {
            browser.forward();
            focusPage();
        }).bounds(x, buttonY, 66, buttonHeight).build());
        x += 70;
        reloadButton = addRenderableWidget(Button.builder(Component.translatable("browser.vedamirs_browser.reload"), button -> {
            errorText = null;
            browser.reload();
            focusPage();
        }).bounds(x, buttonY, 78, buttonHeight).build());

        int closeWidth = 72;
        addRenderableWidget(Button.builder(Component.translatable("browser.vedamirs_browser.close"), button -> onClose())
                .bounds(this.width - margin - closeWidth, buttonY, closeWidth, buttonHeight)
                .build());

        webX = margin;
        webY = HEADER_HEIGHT;
        webWidth = Math.max(1, this.width - margin * 2);
        webHeight = Math.max(1, this.height - webY - margin - 18);
        GrapheneWebViewWidget page = browser.ensure(this, webX, webY, webWidth, webHeight, initialUrl);
        if (page != null) {
            addRenderableWidget(page);
            setInitialFocus(page);
        }
        updateButtons();
    }

    @Override
    public void tick() {
        if (browser.widget() == null && webWidth > 0 && webHeight > 0) {
            GrapheneWebViewWidget page = browser.ensure(this, webX, webY, webWidth, webHeight, initialUrl);
            if (page != null) {
                addRenderableWidget(page);
                setFocused(page);
            }
        }
        updateButtons();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xFF10141C);
        graphics.fill(0, 0, this.width, HEADER_HEIGHT, 0xFF171C24);
        graphics.fill(0, HEADER_HEIGHT - 1, this.width, HEADER_HEIGHT, 0xFF4A9EFF);
        super.render(graphics, mouseX, mouseY, partialTick);
        drawAddress(graphics);
        drawStatus(graphics);
        if (pendingExternal != null) {
            drawExternalDialog(graphics);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (pendingExternal != null) {
            if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                return true;
            }
            double mouseX = event.x();
            double mouseY = event.y();
            if (contains(mouseX, mouseY, openX, openY, openWidth, openHeight)) {
                openExternal();
            } else if (contains(mouseX, mouseY, cancelX, cancelY, cancelWidth, cancelHeight)) {
                pendingExternal = null;
            }
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (pendingExternal != null) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                pendingExternal = null;
            } else if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
                openExternal();
            }
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (pendingExternal != null) {
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(returnTo);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void updateButtons() {
        if (backButton != null) {
            backButton.active = browser.canGoBack();
        }
        if (forwardButton != null) {
            forwardButton.active = browser.canGoForward();
        }
        if (reloadButton != null) {
            reloadButton.active = browser.widget() != null;
        }
    }

    private void focusPage() {
        GrapheneWebViewWidget page = browser.widget();
        if (page != null) {
            setFocused(page);
        }
    }

    private void drawAddress(GuiGraphics graphics) {
        int addressX = 8 + 62 + 70 + 78 + 8;
        int addressRight = this.width - 8 - 72 - 8;
        int addressWidth = Math.max(0, addressRight - addressX);
        if (addressWidth < 24) {
            return;
        }
        graphics.fill(addressX, 8, addressRight, 28, 0xFF10141C);
        String url = fit(browser.currentUrl(initialUrl), addressWidth - 12);
        int color = browser.loading() ? 0xFFB7C0CE : 0xFFF4F7FB;
        graphics.drawString(this.font, url, addressX + 6, 14, color, false);
    }

    private void drawStatus(GuiGraphics graphics) {
        String status = statusText();
        if (status == null) {
            return;
        }
        graphics.fill(0, this.height - 18, this.width, this.height, 0xF01A1212);
        graphics.drawString(this.font, fit(status, this.width - 16), 8, this.height - 13, 0xFFFFB4B4, false);
    }

    private String statusText() {
        if (browser.widget() == null) {
            if (browser.startupError() != null && !browser.startupError().isBlank()) {
                return browser.startupError();
            }
            return Component.translatable("browser.vedamirs_browser.starting").getString();
        }
        if (errorText != null) {
            return errorText;
        }
        if (browser.loading()) {
            return Component.translatable("browser.vedamirs_browser.loading").getString();
        }
        return null;
    }

    private void drawExternalDialog(GuiGraphics graphics) {
        graphics.fill(0, 0, this.width, this.height, 0xC0080B10);
        int panelWidth = Math.min(420, this.width - 40);
        int panelHeight = 118;
        int panelX = (this.width - panelWidth) / 2;
        int panelY = (this.height - panelHeight) / 2;
        graphics.fill(panelX - 1, panelY - 1, panelX + panelWidth + 1, panelY + panelHeight + 1, 0xFF4A9EFF);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xF0161C27);

        Component title = Component.translatable("browser.vedamirs_browser.external");
        graphics.drawString(this.font, title, panelX + 14, panelY + 12, 0xFFF4F7FB, false);
        graphics.drawString(this.font, fit(pendingExternal, panelWidth - 28), panelX + 14, panelY + 30, 0xFFB7C0CE, false);

        openWidth = 96;
        openHeight = 20;
        cancelWidth = 96;
        cancelHeight = 20;
        cancelX = panelX + panelWidth - 14 - cancelWidth;
        cancelY = panelY + panelHeight - 32;
        openX = cancelX - 8 - openWidth;
        openY = cancelY;
        drawDialogButton(graphics, openX, openY, openWidth, openHeight, Component.translatable("browser.vedamirs_browser.external.open"), true);
        drawDialogButton(graphics, cancelX, cancelY, cancelWidth, cancelHeight, Component.translatable("browser.vedamirs_browser.external.cancel"), false);
    }

    private void drawDialogButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean primary) {
        graphics.fill(x, y, x + width, y + height, primary ? 0xFF1A4A86 : 0xFF102033);
        String text = label.getString();
        graphics.drawString(this.font, text, x + (width - this.font.width(text)) / 2, y + 6, 0xFFF4F7FB, false);
    }

    private void openExternal() {
        String url = pendingExternal;
        pendingExternal = null;
        if (url == null) {
            return;
        }
        try {
            Util.getPlatform().openUri(URI.create(url));
        } catch (RuntimeException exception) {
            errorText = exception.getMessage();
        }
    }

    private String fit(String text, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int end = text.length();
        while (end > 0 && this.font.width(text.substring(0, end) + ellipsis) > maxWidth) {
            end--;
        }
        return text.substring(0, Math.max(0, end)) + ellipsis;
    }

    private static boolean contains(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}

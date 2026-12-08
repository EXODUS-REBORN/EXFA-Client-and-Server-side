package ru.vedamirs.exfa.ui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import ru.vedamirs.exfa.browser.ClientSettings;
import ru.vedamirs.exfa.render.ExfaText;
import ru.vedamirs.exfa.render.GradientFill;
import ru.vedamirs.exfa.render.GradientTextures;
import ru.vedamirs.exfa.render.VectorGraphics;

public final class ColorPalette {
    private static final int WIDTH = 470;
    private static final int HEIGHT = 318;
    private static final int WHEEL = 168;
    private static final int[] SWATCHES = {
            0x000000, 0xFFFFFF, 0x808080, 0xC0C0C0, 0x800000, 0xFF0000, 0xFF8000, 0xFFFF00,
            0x008000, 0x00FF00, 0x008080, 0x00FFFF, 0x000080, 0x0000FF, 0x800080, 0xFF00FF,
            0x161820, 0x2A2D3A, 0x4A3048, 0xFF8AD4
    };

    private enum Drag {
        NONE, WHEEL, RED, GREEN, BLUE, HUE, SAT, VALUE, ALPHA, ANGLE
    }

    public enum Target {
        PANEL, WHEEL, TEXT
    }

    private boolean open;
    private Target target = Target.PANEL;
    private float hue;
    private float saturation = 1.0F;
    private float value = 1.0F;
    private int alpha = 255;
    private Drag drag = Drag.NONE;
    private EditBox hex;
    private boolean ignoreHex;
    private boolean closing;
    private int originX;
    private int originY;
    private int selectedBand;
    private DynamicTexture wheelTexture;
    private Identifier wheelId;

    public boolean isOpen() {
        return open;
    }

    public void open(Target next, Font font) {
        target = next;
        selectedBand = 0;
        read(shownColor());
        if (hex == null) {
            hex = new EditBox(font, 0, 0, 78, 16, Component.literal("hex"));
            hex.setMaxLength(6);
            hex.setFilter(text -> text != null && text.matches("[0-9a-fA-F]*"));
            hex.setResponder(this::onHex);
        }
        ignoreHex = true;
        hex.setValue(hexText());
        ignoreHex = false;
        open = true;
        drag = Drag.NONE;
        closing = false;
    }

    public EditBox hexBox() {
        return hex;
    }

    public boolean overHex(double mouseX, double mouseY) {
        if (!open) {
            return false;
        }
        int[] box = hexBounds();
        return hit(mouseX, mouseY, box[0], box[1], box[2], 16);
    }

    public boolean isClosing() {
        return closing;
    }

    public void dismiss(boolean persist) {
        if (!open) {
            return;
        }
        apply(persist);
        open = false;
        drag = Drag.NONE;
        closing = false;
    }

    public void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        if (!open) {
            return;
        }
        int height = dialogHeight();
        originX = Math.max(8, (screenWidth - WIDTH) / 2);
        originY = Math.max(8, (screenHeight - height) / 2);
        if (!GradientFill.plate(graphics, originX, originY, WIDTH, height, 12, GradientStyle.Target.PANEL)) {
            Paint.surface(graphics, originX, originY, WIDTH, height, 12, false, 0.98F, 0xFF1A1C24);
        }
        ExfaText.draw(graphics, switch (target) {
            case PANEL -> "Цвет меню";
            case WHEEL -> "Цвет колеса";
            case TEXT -> "Цвет текста";
        }, originX + 16, originY + 10, 0xFFF4F7FB);
        if (target != Target.TEXT) {
            boolean gradient = style().enabled;
            chip(graphics, originX + 250, originY + 8, 72, "Моно", !gradient);
            chip(graphics, originX + 328, originY + 8, 96, "Градиент", gradient);
        }
        ExfaText.draw(graphics, "x", originX + WIDTH - 18, originY + 8, 0xFFF4F7FB);
        ensureWheel();
        int wheelX = originX + 16;
        int wheelY = originY + 36;
        graphics.blit(RenderPipelines.GUI_TEXTURED, wheelId, wheelX, wheelY, 0.0F, 0.0F, WHEEL, WHEEL, WHEEL, WHEEL);
        drawMarker(graphics, wheelX, wheelY);
        drawPreview(graphics);
        drawChannels(graphics);
        drawSwatches(graphics);
        if (hex != null) {
            int[] box = hexBounds();
            hex.setX(box[0]);
            hex.setY(box[1]);
            hex.setWidth(box[2]);
            if (!hex.isFocused()) {
                ignoreHex = true;
                hex.setValue(hexText());
                ignoreHex = false;
            }
        }
        if (gradientOn()) {
            drawLayers(graphics);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY) {
        if (!open) {
            return false;
        }
        if (!inside(mouseX, mouseY)) {
            closing = true;
            return true;
        }
        if (hit(mouseX, mouseY, originX + WIDTH - 24, originY + 4, 20, 18)) {
            closing = true;
            return true;
        }
        if (target != Target.TEXT && hit(mouseX, mouseY, originX + 250, originY + 8, 72, 20)) {
            setGradient(false);
            return true;
        }
        if (target != Target.TEXT && hit(mouseX, mouseY, originX + 328, originY + 8, 96, 20)) {
            setGradient(true);
            return true;
        }
        if (gradientOn() && pickLayers(mouseX, mouseY)) {
            apply(true);
            return true;
        }
        int[] box = hexBounds();
        if (hit(mouseX, mouseY, box[0], box[1], box[2], 16)) {
            return false;
        }
        if (pickWheel(mouseX, mouseY)) {
            drag = Drag.WHEEL;
        } else if (pickChannel(mouseX, mouseY)) {
            // drag was set by the channel under the cursor
        } else if (pickSwatch(mouseX, mouseY)) {
            drag = Drag.NONE;
        }
        apply(false);
        return true;
    }

    public boolean mouseDragged(double mouseX, double mouseY) {
        if (!open || drag == Drag.NONE) {
            return false;
        }
        switch (drag) {
            case WHEEL -> pickWheel(mouseX, mouseY);
            case RED -> setChannel(0, amount(mouseX));
            case GREEN -> setChannel(1, amount(mouseX));
            case BLUE -> setChannel(2, amount(mouseX));
            case HUE -> hue = amount(mouseX) * 360.0F;
            case SAT -> saturation = amount(mouseX);
            case VALUE -> value = amount(mouseX);
            case ALPHA -> alpha = Math.round(amount(mouseX) * 255.0F);
            case ANGLE -> style().angle = angleAmount(mouseX) * 360.0F;
            case NONE -> {
            }
        }
        apply(false);
        return true;
    }

    public boolean mouseReleased() {
        if (!open || drag == Drag.NONE) {
            return false;
        }
        drag = Drag.NONE;
        apply(true);
        return true;
    }

    private void apply(boolean persist) {
        if (gradientOn()) {
            GradientStyle.Band band = selected();
            if (band != null) {
                band.color = argb();
            }
            GradientTextures.mark(styleTarget());
            if (persist) {
                ClientSettings.store();
            }
            return;
        }
        int color = argb();
        switch (target) {
            case PANEL -> ClientSettings.panelColor(color, persist);
            case WHEEL -> ClientSettings.wheelColor(color, persist);
            case TEXT -> ClientSettings.textColor(color, persist);
        }
    }

    private int argb() {
        int rgb = hsvToRgb(hue, saturation, value) & 0x00FFFFFF;
        return (alpha << 24) | rgb;
    }

    private void read(int color) {
        alpha = (color >>> 24) & 0xFF;
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        float[] hsv = rgbToHsv(red, green, blue);
        hue = hsv[0];
        saturation = hsv[1];
        value = hsv[2];
    }

    private void onHex(String text) {
        if (ignoreHex || text == null) {
            return;
        }
        String cleaned = text.trim();
        if (cleaned.length() != 6) {
            return;
        }
        try {
            int rgb = Integer.parseInt(cleaned, 16);
            float[] hsv = rgbToHsv((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
            hue = hsv[0];
            saturation = hsv[1];
            value = hsv[2];
            apply(false);
        } catch (NumberFormatException exception) {
            // Wait until the field is a full hex color.
        }
    }

    private void ensureWheel() {
        if (wheelTexture != null) {
            return;
        }
        NativeImage image = new NativeImage(WHEEL, WHEEL, true);
        float center = (WHEEL - 1) / 2.0F;
        float radius = center - 1.0F;
        for (int y = 0; y < WHEEL; y++) {
            for (int x = 0; x < WHEEL; x++) {
                float dx = x - center;
                float dy = y - center;
                float dist = (float) Math.hypot(dx, dy);
                if (dist > radius) {
                    image.setPixelABGR(x, y, 0);
                    continue;
                }
                float angle = (float) Math.toDegrees(Math.atan2(dy, dx));
                if (angle < 0.0F) {
                    angle += 360.0F;
                }
                int rgb = hsvToRgb(angle, dist / radius, 1.0F);
                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;
                image.setPixelABGR(x, y, (0xFF << 24) | (blue << 16) | (green << 8) | red);
            }
        }
        wheelId = Identifier.fromNamespaceAndPath("exfa", "color_wheel");
        wheelTexture = new DynamicTexture(() -> "exfa-color-wheel", image);
        Minecraft.getInstance().getTextureManager().register(wheelId, wheelTexture);
        wheelTexture.upload();
    }

    private void drawMarker(GuiGraphics graphics, int wheelX, int wheelY) {
        float center = WHEEL / 2.0F;
        float radius = (WHEEL / 2.0F - 2.0F) * saturation;
        double angle = Math.toRadians(hue);
        float x = wheelX + center + (float) Math.cos(angle) * radius;
        float y = wheelY + center + (float) Math.sin(angle) * radius;
        VectorGraphics.drawCircle(graphics, x, y, 6.0F, 0xFFFFFFFF);
        VectorGraphics.drawCircle(graphics, x, y, 4.0F, argb() | 0xFF000000);
    }

    private void drawPreview(GuiGraphics graphics) {
        int x = originX + 200;
        int y = originY + 36;
        Paint.rounded(graphics, x, y, 36, 36, 6, argb(), argb());
        ExfaText.draw(graphics, switch (target) {
            case PANEL -> "Панель";
            case WHEEL -> "Колесо";
            case TEXT -> "Текст";
        }, x + 44, y + 12, 0xFFD5DBE6);
    }

    private void drawChannels(GuiGraphics graphics) {
        int x = originX + 200;
        int y = originY + 80;
        int red = (argb() >> 16) & 0xFF;
        int green = (argb() >> 8) & 0xFF;
        int blue = argb() & 0xFF;
        y = channel(graphics, x, y, "R", red / 255.0F, rgb(0, green, blue), rgb(255, green, blue), red);
        y = channel(graphics, x, y, "G", green / 255.0F, rgb(red, 0, blue), rgb(red, 255, blue), green);
        y = channel(graphics, x, y, "B", blue / 255.0F, rgb(red, green, 0), rgb(red, green, 255), blue);
        ExfaText.draw(graphics, "Hex", x, y + 2, 0xFFD5DBE6);
        y += 22;
        y = hueChannel(graphics, x, y);
        y = channel(graphics, x, y, "S", saturation, hsvToRgb(hue, 0.0F, value) | 0xFF000000, hsvToRgb(hue, 1.0F, value) | 0xFF000000, Math.round(saturation * 100.0F));
        y = channel(graphics, x, y, "V", value, 0xFF000000, hsvToRgb(hue, saturation, 1.0F) | 0xFF000000, Math.round(value * 100.0F));
        int rgb = argb() | 0xFF000000;
        channel(graphics, x, y, "A", alpha / 255.0F, rgb & 0x00FFFFFF, rgb, alpha);
    }

    private int channel(GuiGraphics graphics, int x, int y, String name, float amount, int left, int right, int number) {
        ExfaText.draw(graphics, name, x, y + 1, 0xFFD5DBE6);
        VectorGraphics.drawHGradient(graphics, x + 18, y, 170, 12, left, right);
        VectorGraphics.drawCircle(graphics, x + 18 + 170 * amount, y + 6, 5.0F, 0xFFFFFFFF);
        ExfaText.draw(graphics, Integer.toString(number), x + 196, y + 1, 0xFFF4F7FB);
        return y + 22;
    }

    private int hueChannel(GuiGraphics graphics, int x, int y) {
        ExfaText.draw(graphics, "H", x, y + 1, 0xFFD5DBE6);
        int step = 170 / 6;
        for (int index = 0; index < 6; index++) {
            int from = hsvToRgb(index * 60.0F, 1.0F, 1.0F) | 0xFF000000;
            int to = hsvToRgb((index + 1) * 60.0F, 1.0F, 1.0F) | 0xFF000000;
            VectorGraphics.drawHGradient(graphics, x + 18 + index * step, y, step, 12, from, to);
        }
        VectorGraphics.drawCircle(graphics, x + 18 + 170 * (hue / 360.0F), y + 6, 5.0F, 0xFFFFFFFF);
        ExfaText.draw(graphics, Integer.toString(Math.round(hue)), x + 196, y + 1, 0xFFF4F7FB);
        return y + 22;
    }

    private void drawSwatches(GuiGraphics graphics) {
        int x = originX + 16;
        int y = originY + HEIGHT - 38;
        for (int index = 0; index < SWATCHES.length; index++) {
            int color = 0xFF000000 | SWATCHES[index];
            int column = index % 10;
            int row = index / 10;
            Paint.rounded(graphics, x + column * 18, y + row * 16, 16, 14, 3, color, color);
        }
    }

    private boolean pickWheel(double mouseX, double mouseY) {
        float centerX = originX + 16 + WHEEL / 2.0F;
        float centerY = originY + 36 + WHEEL / 2.0F;
        float dx = (float) mouseX - centerX;
        float dy = (float) mouseY - centerY;
        float radius = WHEEL / 2.0F - 2.0F;
        float dist = (float) Math.hypot(dx, dy);
        if (dist > radius + 4.0F) {
            return false;
        }
        saturation = Math.max(0.0F, Math.min(1.0F, dist / radius));
        hue = (float) Math.toDegrees(Math.atan2(dy, dx));
        if (hue < 0.0F) {
            hue += 360.0F;
        }
        return true;
    }

    private boolean pickChannel(double mouseX, double mouseY) {
        int x = originX + 218;
        int y = originY + 80;
        Drag[] order = {Drag.RED, Drag.GREEN, Drag.BLUE, Drag.NONE, Drag.HUE, Drag.SAT, Drag.VALUE, Drag.ALPHA};
        for (int index = 0; index < order.length; index++) {
            if (order[index] == Drag.NONE) {
                continue;
            }
            int row = y + index * 22;
            if (hit(mouseX, mouseY, x, row, 170, 14)) {
                drag = order[index];
                float amount = amount(mouseX);
                switch (drag) {
                    case RED -> setChannel(0, amount);
                    case GREEN -> setChannel(1, amount);
                    case BLUE -> setChannel(2, amount);
                    case HUE -> hue = amount * 360.0F;
                    case SAT -> saturation = amount;
                    case VALUE -> value = amount;
                    case ALPHA -> alpha = Math.round(amount * 255.0F);
                    default -> {
                    }
                }
                return true;
            }
        }
        return false;
    }

    private boolean pickSwatch(double mouseX, double mouseY) {
        int x = originX + 16;
        int y = originY + HEIGHT - 38;
        for (int index = 0; index < SWATCHES.length; index++) {
            int column = index % 10;
            int row = index / 10;
            if (hit(mouseX, mouseY, x + column * 18, y + row * 16, 16, 14)) {
                int red = (SWATCHES[index] >> 16) & 0xFF;
                int green = (SWATCHES[index] >> 8) & 0xFF;
                int blue = SWATCHES[index] & 0xFF;
                float[] hsv = rgbToHsv(red, green, blue);
                hue = hsv[0];
                saturation = hsv[1];
                value = hsv[2];
                return true;
            }
        }
        return false;
    }

    private void setChannel(int channel, float amount) {
        int red = (argb() >> 16) & 0xFF;
        int green = (argb() >> 8) & 0xFF;
        int blue = argb() & 0xFF;
        int value = Math.round(amount * 255.0F);
        if (channel == 0) {
            red = value;
        } else if (channel == 1) {
            green = value;
        } else {
            blue = value;
        }
        float[] hsv = rgbToHsv(red, green, blue);
        hue = hsv[0];
        saturation = hsv[1];
        this.value = hsv[2];
    }

    private float amount(double mouseX) {
        return Math.max(0.0F, Math.min(1.0F, (float) ((mouseX - (originX + 218)) / 170.0)));
    }

    private int[] hexBounds() {
        return new int[] {originX + 236, originY + 146, 78};
    }

    private String hexText() {
        return String.format("%06X", argb() & 0x00FFFFFF);
    }

    private boolean inside(double mouseX, double mouseY) {
        return hit(mouseX, mouseY, originX, originY, WIDTH, dialogHeight());
    }

    private int dialogHeight() {
        return gradientOn() ? HEIGHT + 78 : HEIGHT;
    }

    private boolean gradientOn() {
        return target != Target.TEXT && style().enabled;
    }

    private GradientStyle style() {
        return ClientSettings.gradient(styleTarget());
    }

    private GradientStyle.Target styleTarget() {
        return target == Target.WHEEL ? GradientStyle.Target.WHEEL : GradientStyle.Target.PANEL;
    }

    private int shownColor() {
        if (gradientOn()) {
            GradientStyle.Band band = selected();
            if (band != null) {
                return band.color;
            }
        }
        return switch (target) {
            case PANEL -> ClientSettings.panelColor();
            case WHEEL -> ClientSettings.wheelColor();
            case TEXT -> ClientSettings.textColor();
        };
    }

    private GradientStyle.Band selected() {
        GradientStyle style = style();
        if (style.bands.isEmpty()) {
            return null;
        }
        selectedBand = Math.max(0, Math.min(selectedBand, style.bands.size() - 1));
        return style.bands.get(selectedBand);
    }

    private void setGradient(boolean enabled) {
        GradientStyle style = style();
        style.enabled = enabled;
        if (enabled && style.bands.size() < 2) {
            style.bands.clear();
            style.bands.addAll(GradientStyle.create().bands);
        }
        selectedBand = 0;
        read(shownColor());
        ignoreHex = true;
        if (hex != null) {
            hex.setValue(hexText());
        }
        ignoreHex = false;
        GradientTextures.mark(styleTarget());
        ClientSettings.store();
    }

    private void drawLayers(GuiGraphics graphics) {
        int top = originY + HEIGHT + 6;
        GradientFill.preview(graphics, originX + 16, top, WIDTH - 32, 18, 6, styleTarget());
        GradientStyle style = style();
        int y = top + 26;
        int x = originX + 16;
        for (int index = 0; index < style.bands.size(); index++) {
            int color = style.bands.get(index).color;
            if (index == selectedBand) {
                Paint.rounded(graphics, x - 2, y - 2, 22, 22, 5, 0xFFF4F7FB, 0xFFF4F7FB);
            }
            Paint.rounded(graphics, x, y, 18, 18, 4, color, color);
            x += 24;
        }
        chip(graphics, x, y - 1, 24, "+", style.bands.size() < GradientStyle.MAX);
        if (style.bands.size() > 2) {
            chip(graphics, x + 30, y - 1, 24, "-", true);
        }
        int angleY = y + 28;
        ExfaText.draw(graphics, "Градус", originX + 16, angleY + 1, 0xFFD5DBE6);
        float amount = ((style.angle % 360.0F) + 360.0F) % 360.0F / 360.0F;
        VectorGraphics.drawHGradient(graphics, originX + 88, angleY, 250, 12, 0xFF1A1C24, 0xFF1AA8A0);
        VectorGraphics.drawCircle(graphics, originX + 88 + 250 * amount, angleY + 6, 5.0F, 0xFFFFFFFF);
        ExfaText.draw(graphics, Integer.toString(Math.round(amount * 360.0F)), originX + 346, angleY + 1, 0xFFF4F7FB);
    }

    private boolean pickLayers(double mouseX, double mouseY) {
        int top = originY + HEIGHT + 6;
        int y = top + 26;
        int x = originX + 16;
        GradientStyle style = style();
        for (int index = 0; index < style.bands.size(); index++) {
            if (hit(mouseX, mouseY, x, y, 18, 18)) {
                selectedBand = index;
                read(style.bands.get(index).color);
                ignoreHex = true;
                if (hex != null) {
                    hex.setValue(hexText());
                }
                ignoreHex = false;
                drag = Drag.NONE;
                return true;
            }
            x += 24;
        }
        if (style.bands.size() < GradientStyle.MAX && hit(mouseX, mouseY, x, y - 1, 24, 20)) {
            GradientStyle.Band band = new GradientStyle.Band();
            band.color = argb();
            style.bands.add(band);
            selectedBand = style.bands.size() - 1;
            drag = Drag.NONE;
            return true;
        }
        if (style.bands.size() > 2 && hit(mouseX, mouseY, x + 30, y - 1, 24, 20)) {
            style.bands.remove(selectedBand);
            selectedBand = Math.max(0, Math.min(selectedBand, style.bands.size() - 1));
            read(style.bands.get(selectedBand).color);
            drag = Drag.NONE;
            return true;
        }
        if (hit(mouseX, mouseY, originX + 88, y + 28, 250, 14)) {
            drag = Drag.ANGLE;
            style.angle = angleAmount(mouseX) * 360.0F;
            return true;
        }
        return false;
    }

    private float angleAmount(double mouseX) {
        return Math.max(0.0F, Math.min(1.0F, (float) ((mouseX - (originX + 88)) / 250.0)));
    }

    private void chip(GuiGraphics graphics, int x, int y, int width, String label, boolean on) {
        Paint.rounded(graphics, x, y, width, 20, 8, on ? 0xFF243044 : 0xFF161820, on ? 0xFF243044 : 0xFF161820);
        ExfaText.draw(graphics, label, x + 8, y + 4, 0xFFF4F7FB);
    }

    private boolean hit(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    private static int rgb(int red, int green, int blue) {
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static int hsvToRgb(float hue, float saturation, float value) {
        float h = ((hue % 360.0F) + 360.0F) % 360.0F;
        float c = value * saturation;
        float x = c * (1.0F - Math.abs((h / 60.0F) % 2.0F - 1.0F));
        float m = value - c;
        float red;
        float green;
        float blue;
        if (h < 60.0F) {
            red = c;
            green = x;
            blue = 0.0F;
        } else if (h < 120.0F) {
            red = x;
            green = c;
            blue = 0.0F;
        } else if (h < 180.0F) {
            red = 0.0F;
            green = c;
            blue = x;
        } else if (h < 240.0F) {
            red = 0.0F;
            green = x;
            blue = c;
        } else if (h < 300.0F) {
            red = x;
            green = 0.0F;
            blue = c;
        } else {
            red = c;
            green = 0.0F;
            blue = x;
        }
        int r = Math.round((red + m) * 255.0F);
        int g = Math.round((green + m) * 255.0F);
        int b = Math.round((blue + m) * 255.0F);
        return (r << 16) | (g << 8) | b;
    }

    private static float[] rgbToHsv(int red, int green, int blue) {
        float r = red / 255.0F;
        float g = green / 255.0F;
        float b = blue / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float hue = 0.0F;
        if (delta > 0.0F) {
            if (max == r) {
                hue = 60.0F * (((g - b) / delta) % 6.0F);
            } else if (max == g) {
                hue = 60.0F * (((b - r) / delta) + 2.0F);
            } else {
                hue = 60.0F * (((r - g) / delta) + 4.0F);
            }
        }
        if (hue < 0.0F) {
            hue += 360.0F;
        }
        float saturation = max == 0.0F ? 0.0F : delta / max;
        return new float[] {hue, saturation, max};
    }
}

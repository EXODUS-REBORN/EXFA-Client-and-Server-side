package ru.vedamirs.exfa.ui;

import net.minecraft.client.gui.GuiGraphics;
import ru.vedamirs.exfa.render.GradientFill;
import ru.vedamirs.exfa.render.VectorGraphics;

public final class Paint {
    private Paint() {
    }

    public static void rounded(GuiGraphics graphics, int x, int y, int width, int height, int radius, int top, int bottom) {
        VectorGraphics.drawGradient(graphics, x, y, width, height, radius, top, bottom);
    }

    public static void bordered(
            GuiGraphics graphics,
            int x,
            int y,
            int width,
            int height,
            int radius,
            int border,
            int top,
            int bottom
    ) {
        VectorGraphics.drawRoundedRect(graphics, x - 1.0F, y - 1.0F, width + 2.0F, height + 2.0F, radius + 1.0F, border);
        VectorGraphics.drawGradient(graphics, x, y, width, height, radius, top, bottom);
    }

    public static int alpha(int color, float opacity) {
        int scaled = Math.max(0, Math.min(255, Math.round(((color >>> 24) & 0xFF) * opacity)));
        return (scaled << 24) | (color & 0x00FFFFFF);
    }

    public static int tone(int color) {
        float factor = ru.vedamirs.exfa.browser.ClientSettings.brightness() / 50.0F;
        int alpha = (color >>> 24) & 0xFF;
        int red = scale((color >> 16) & 0xFF, factor);
        int green = scale((color >> 8) & 0xFF, factor);
        int blue = scale(color & 0xFF, factor);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    public static int shade(int color, float opacity) {
        return alpha(tone(color), opacity);
    }

    private static int scale(int channel, float factor) {
        return Math.max(0, Math.min(255, Math.round(channel * factor)));
    }

    public static void surface(GuiGraphics graphics, int x, int y, int width, int height, int radius, boolean hot, float ignored) {
        if (GradientFill.plate(graphics, x, y, width, height, radius, GradientStyle.Target.PANEL)) {
            if (hot) {
                int base = ru.vedamirs.exfa.browser.ClientSettings.panelColor();
                VectorGraphics.drawGlow(graphics, x, y, width, height, radius, shade(lighten(base, 36), 1.0F));
            }
            return;
        }
        surface(graphics, x, y, width, height, radius, hot, ignored, ru.vedamirs.exfa.browser.ClientSettings.panelColor());
    }

    public static void surface(
            GuiGraphics graphics,
            int x,
            int y,
            int width,
            int height,
            int radius,
            boolean hot,
            float ignored,
            int base
    ) {
        int fill = hot ? lighten(base, 28) : base;
        float cover = ((base >>> 24) & 0xFF) / 255.0F;
        VectorGraphics.drawShadow(graphics, x, y, width, height, radius, cover);
        if (hot) {
            VectorGraphics.drawGlow(graphics, x, y, width, height, radius, shade(lighten(fill, 36), 1.0F));
        }
        int top = shade(fill, 1.0F);
        int bottom = shade(darken(fill, 12), 1.0F);
        VectorGraphics.drawPlate(graphics, x, y, width, height, radius, top, bottom);
    }

    public static int lighten(int color, int amount) {
        return shift(color, amount);
    }

    public static int darken(int color, int amount) {
        return shift(color, -amount);
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private static int shift(int color, int amount) {
        int alpha = (color >>> 24) & 0xFF;
        int red = Math.max(0, Math.min(255, ((color >> 16) & 0xFF) + amount));
        int green = Math.max(0, Math.min(255, ((color >> 8) & 0xFF) + amount));
        int blue = Math.max(0, Math.min(255, (color & 0xFF) + amount));
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    public static void slider(GuiGraphics graphics, int x, int y, int width, float amount, float opacity) {
        int track = shade(0xFF071018, Math.max(0.55F, opacity));
        rounded(graphics, x, y, width, 6, 3, track, track);
        int fillWidth = Math.max(6, Math.round(width * Math.max(0.0F, Math.min(1.0F, amount))));
        int fill = shade(0xFFFF8AD4, Math.max(0.7F, opacity));
        rounded(graphics, x, y, fillWidth, 6, 3, fill, shade(0xFF8A3A6A, Math.max(0.7F, opacity)));
    }
}

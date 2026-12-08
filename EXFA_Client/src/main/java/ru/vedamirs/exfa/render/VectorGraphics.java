package ru.vedamirs.exfa.render;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class VectorGraphics {
    private static final Pattern NUMBER = Pattern.compile("[-+]?(?:\\d*\\.\\d+|\\d+)(?:[eE][-+]?\\d+)?");
    private static final Pattern VIEW_BOX = Pattern.compile("viewbox\\s*=\\s*['\\\"]([^'\\\"]+)['\\\"]");
    private static boolean blurred;

    private VectorGraphics() {
    }

    public static void drawBlur(GuiGraphics graphics) {
        if (blurred) {
            return;
        }
        graphics.blurBeforeThisStratum();
        blurred = true;
    }

    public static void resetBlur() {
        blurred = false;
    }

    public static void drawRoundedRect(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
        drawGradient(graphics, x, y, width, height, radius, color, color);
    }

    public static void drawGradient(
            GuiGraphics graphics,
            float x,
            float y,
            float width,
            float height,
            float radius,
            int top,
            int bottom
    ) {
        submit(graphics, x, y, width, height, Math.abs(radius), top, bottom, 0.0F);
    }

    public static void drawPlate(
            GuiGraphics graphics,
            float x,
            float y,
            float width,
            float height,
            float radius,
            int top,
            int bottom
    ) {
        submit(graphics, x, y, width, height, -Math.abs(radius) - 0.001F, top, bottom, 0.0F);
    }

    public static void drawHGradient(GuiGraphics graphics, float x, float y, float width, float height, int left, int right) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y + height);
        graphics.pose().rotate((float) (-Math.PI / 2.0));
        drawGradient(graphics, 0.0F, 0.0F, height, width, 0.0F, left, right);
        graphics.pose().popMatrix();
    }

    public static void drawShadow(GuiGraphics graphics, float x, float y, float width, float height, float radius, float opacity) {
        int alpha = Math.max(0, Math.min(255, Math.round(78.0F * opacity)));
        int color = alpha << 24;
        submit(graphics, x, y + 5.0F, width, height, radius, color, color, 16.0F);
    }

    public static void drawGlow(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
        int glow = (Math.min(255, ((color >>> 24) & 0xFF) / 2) << 24) | (color & 0x00FFFFFF);
        submit(graphics, x, y, width, height, radius, glow, glow, 8.0F);
    }

    public static void drawCircle(GuiGraphics graphics, float centerX, float centerY, float radius, int color) {
        float size = radius * 2.0F;
        drawRoundedRect(graphics, centerX - radius, centerY - radius, size, size, radius, color);
    }

    public static void drawLine(GuiGraphics graphics, float x0, float y0, float x1, float y1, float thickness, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.001F || thickness <= 0.0F) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(x0, y0);
        graphics.pose().rotate((float) Math.atan2(dy, dx));
        drawRoundedRect(graphics, 0.0F, -thickness * 0.5F, length, thickness, 0.2F, color);
        graphics.pose().popMatrix();
    }

    public static void drawText(GuiGraphics graphics, Font font, String text, float x, float y, int color) {
        graphics.drawString(font, text, (int) x, (int) y, color, false);
    }

    public static void drawText(GuiGraphics graphics, Font font, Component text, float x, float y, int color) {
        graphics.drawString(font, text, (int) x, (int) y, color, false);
    }

    public static void drawSVG(GuiGraphics graphics, String svg, float x, float y, float width, float height, int color) {
        if (svg == null || svg.isBlank() || width <= 0.0F || height <= 0.0F) {
            return;
        }
        String source = svg.toLowerCase(Locale.ROOT);
        float[] box = viewBox(source);
        float scaleX = width / box[2];
        float scaleY = height / box[3];
        drawShapes(graphics, source, x, y, scaleX, scaleY, box[0], box[1], color);
    }

    private static void submit(
            GuiGraphics graphics,
            float x,
            float y,
            float width,
            float height,
            float radius,
            int top,
            int bottom,
            float feather
    ) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }
        float pad = Math.max(1.0F, feather);
        graphics.guiRenderState.submitGuiElement(new RoundedRectState(
                ExfaPipelines.ROUNDED,
                graphics.pose(),
                x - pad,
                y - pad,
                x + width + pad,
                y + height + pad,
                top,
                bottom,
                radius,
                feather,
                graphics.scissorStack.peek()
        ));
    }

    private static float[] viewBox(String source) {
        Matcher matcher = VIEW_BOX.matcher(source);
        if (!matcher.find()) {
            return new float[] {0.0F, 0.0F, 1.0F, 1.0F};
        }
        float[] numbers = numbers(matcher.group(1), 4);
        if (numbers.length < 4 || numbers[2] == 0.0F || numbers[3] == 0.0F) {
            return new float[] {0.0F, 0.0F, 1.0F, 1.0F};
        }
        return numbers;
    }

    private static void strokeCircle(GuiGraphics graphics, float cx, float cy, float radius, int color) {
        if (radius <= 0.4F) {
            return;
        }
        int steps = 12;
        float previousX = cx + radius;
        float previousY = cy;
        for (int step = 1; step <= steps; step++) {
            double angle = Math.PI * 2.0D * step / steps;
            float nextX = cx + (float) Math.cos(angle) * radius;
            float nextY = cy + (float) Math.sin(angle) * radius;
            drawLine(graphics, previousX, previousY, nextX, nextY, 0.85F, color);
            previousX = nextX;
            previousY = nextY;
        }
    }

    private static void strokeRect(GuiGraphics graphics, float x, float y, float width, float height, int color) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }
        drawLine(graphics, x, y, x + width, y, 0.85F, color);
        drawLine(graphics, x + width, y, x + width, y + height, 0.85F, color);
        drawLine(graphics, x + width, y + height, x, y + height, 0.85F, color);
        drawLine(graphics, x, y + height, x, y, 0.85F, color);
    }

    private static void drawShapes(
            GuiGraphics graphics,
            String source,
            float originX,
            float originY,
            float scaleX,
            float scaleY,
            float boxX,
            float boxY,
            int color
    ) {
        Matcher circles = Pattern.compile("<circle\\b([^>]*)/?>").matcher(source);
        while (circles.find()) {
            String tag = circles.group(1);
            float cx = attr(tag, "cx");
            float cy = attr(tag, "cy");
            float radius = attr(tag, "r");
            strokeCircle(graphics, mapX(cx, originX, scaleX, boxX), mapY(cy, originY, scaleY, boxY), radius * Math.min(scaleX, scaleY), color);
        }
        Matcher rects = Pattern.compile("<rect\\b([^>]*)/?>").matcher(source);
        while (rects.find()) {
            String tag = rects.group(1);
            float rx = attr(tag, "rx");
            strokeRect(
                    graphics,
                    mapX(attr(tag, "x"), originX, scaleX, boxX),
                    mapY(attr(tag, "y"), originY, scaleY, boxY),
                    attr(tag, "width") * scaleX,
                    attr(tag, "height") * scaleY,
                    color
            );
        }
        Matcher paths = Pattern.compile("<path\\b[^>]*\\bd\\s*=\\s*['\\\"]([^'\\\"]+)['\\\"]").matcher(source);
        while (paths.find()) {
            drawPath(graphics, paths.group(1), originX, originY, scaleX, scaleY, boxX, boxY, color);
        }
    }

    private static void drawPath(
            GuiGraphics graphics,
            String data,
            float originX,
            float originY,
            float scaleX,
            float scaleY,
            float boxX,
            float boxY,
            int color
    ) {
        float[] values = numbers(data, 64);
        int cursor = 0;
        float startX = 0.0F;
        float startY = 0.0F;
        float penX = 0.0F;
        float penY = 0.0F;
        for (int i = 0; i < data.length(); i++) {
            char command = data.charAt(i);
            if (command != 'm' && command != 'l' && command != 'q' && command != 'c' && command != 'z') {
                continue;
            }
            if (command == 'z') {
                drawLine(graphics, mapX(penX, originX, scaleX, boxX), mapY(penY, originY, scaleY, boxY), mapX(startX, originX, scaleX, boxX), mapY(startY, originY, scaleY, boxY), 0.85F, color);
                penX = startX;
                penY = startY;
                continue;
            }
            int needed = command == 'm' || command == 'l' ? 2 : command == 'q' ? 4 : 6;
            if (cursor + needed > values.length) {
                break;
            }
            if (command == 'm' || command == 'l') {
                float nextX = values[cursor++];
                float nextY = values[cursor++];
                if (command == 'l') {
                    drawLine(graphics, mapX(penX, originX, scaleX, boxX), mapY(penY, originY, scaleY, boxY), mapX(nextX, originX, scaleX, boxX), mapY(nextY, originY, scaleY, boxY), 0.85F, color);
                }
                penX = nextX;
                penY = nextY;
                if (command == 'm') {
                    startX = penX;
                    startY = penY;
                }
            } else if (command == 'q') {
                float controlX = values[cursor++];
                float controlY = values[cursor++];
                float nextX = values[cursor++];
                float nextY = values[cursor++];
                strokeQuadratic(graphics, penX, penY, controlX, controlY, nextX, nextY, originX, originY, scaleX, scaleY, boxX, boxY, color);
                penX = nextX;
                penY = nextY;
            } else {
                float controlOneX = values[cursor++];
                float controlOneY = values[cursor++];
                float controlTwoX = values[cursor++];
                float controlTwoY = values[cursor++];
                float nextX = values[cursor++];
                float nextY = values[cursor++];
                strokeCubic(graphics, penX, penY, controlOneX, controlOneY, controlTwoX, controlTwoY, nextX, nextY, originX, originY, scaleX, scaleY, boxX, boxY, color);
                penX = nextX;
                penY = nextY;
            }
        }
    }

    private static void strokeQuadratic(
            GuiGraphics graphics,
            float x0,
            float y0,
            float cx,
            float cy,
            float x1,
            float y1,
            float originX,
            float originY,
            float scaleX,
            float scaleY,
            float boxX,
            float boxY,
            int color
    ) {
        float previousX = x0;
        float previousY = y0;
        for (int step = 1; step <= 8; step++) {
            float t = step / 8.0F;
            float stay = 1.0F - t;
            float nextX = stay * stay * x0 + 2.0F * stay * t * cx + t * t * x1;
            float nextY = stay * stay * y0 + 2.0F * stay * t * cy + t * t * y1;
            drawLine(graphics, mapX(previousX, originX, scaleX, boxX), mapY(previousY, originY, scaleY, boxY), mapX(nextX, originX, scaleX, boxX), mapY(nextY, originY, scaleY, boxY), 0.85F, color);
            previousX = nextX;
            previousY = nextY;
        }
    }

    private static void strokeCubic(
            GuiGraphics graphics,
            float x0,
            float y0,
            float c0x,
            float c0y,
            float c1x,
            float c1y,
            float x1,
            float y1,
            float originX,
            float originY,
            float scaleX,
            float scaleY,
            float boxX,
            float boxY,
            int color
    ) {
        float previousX = x0;
        float previousY = y0;
        for (int step = 1; step <= 12; step++) {
            float t = step / 12.0F;
            float stay = 1.0F - t;
            float nextX = stay * stay * stay * x0 + 3.0F * stay * stay * t * c0x + 3.0F * stay * t * t * c1x + t * t * t * x1;
            float nextY = stay * stay * stay * y0 + 3.0F * stay * stay * t * c0y + 3.0F * stay * t * t * c1y + t * t * t * y1;
            drawLine(graphics, mapX(previousX, originX, scaleX, boxX), mapY(previousY, originY, scaleY, boxY), mapX(nextX, originX, scaleX, boxX), mapY(nextY, originY, scaleY, boxY), 0.85F, color);
            previousX = nextX;
            previousY = nextY;
        }
    }

    private static float mapX(float value, float origin, float scale, float box) {
        return origin + (value - box) * scale;
    }

    private static float mapY(float value, float origin, float scale, float box) {
        return origin + (value - box) * scale;
    }

    private static float attr(String tag, String name) {
        Matcher matcher = Pattern.compile("\\b" + name + "\\s*=\\s*['\\\"]?([-+0-9.eE]+)").matcher(tag);
        if (!matcher.find()) {
            return 0.0F;
        }
        return Float.parseFloat(matcher.group(1));
    }

    private static float[] numbers(String text, int limit) {
        Matcher matcher = NUMBER.matcher(text);
        float[] values = new float[limit];
        int count = 0;
        while (matcher.find() && count < limit) {
            values[count++] = Float.parseFloat(matcher.group());
        }
        float[] trimmed = new float[count];
        System.arraycopy(values, 0, trimmed, 0, count);
        return trimmed;
    }
}

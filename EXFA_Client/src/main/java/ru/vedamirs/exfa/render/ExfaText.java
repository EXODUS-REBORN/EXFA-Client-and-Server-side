package ru.vedamirs.exfa.render;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.freetype.FreeType;
import ru.vedamirs.exfa.browser.ClientSettings;
import ru.vedamirs.exfa.ui.Paint;

public final class ExfaText {
    private static final int PREVIEW_LIMIT = 10;

    private static long library;
    private static GlyphPage active;
    private static String activeKey = "";
    private static String pendingPreview;
    private static final Map<String, GlyphPage> previews = new LinkedHashMap<>();

    private ExfaText() {
    }

    public static void start() {
        FontCatalog.start();
    }

    public static List<String> choices() {
        return FontCatalog.choices().stream().map(FontCatalog.Choice::name).toList();
    }

    public static String selectedName() {
        String name = ClientSettings.font();
        return name == null || name.isBlank() ? FontCatalog.STANDARD : name;
    }

    public static int pixelSize() {
        return Math.max(5, ClientSettings.fontSize());
    }

    public static int lineHeight() {
        ensureActive();
        if (active != null) {
            return active.lineHeight();
        }
        return pixelSize();
    }

    public static int width(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        ensureActive();
        if (active != null) {
            return active.width(text);
        }
        return Math.round(minecraft().width(text) * minecraftScale());
    }

    private static int tintUi(int color) {
        int rgb = color & 0xFFFFFF;
        int amount = switch (rgb) {
            case 0xF4F7FB -> 0;
            case 0xD5DBE6 -> 18;
            case 0xB7C0CE -> 36;
            case 0x8E98A8 -> 64;
            default -> -1;
        };
        if (amount < 0) {
            return color;
        }
        int mixed = Paint.darken(ClientSettings.textColor(), amount);
        int alpha = (color >>> 24) & 0xFF;
        if (alpha == 0) {
            alpha = (ClientSettings.textColor() >>> 24) & 0xFF;
        }
        return (alpha << 24) | (mixed & 0x00FFFFFF);
    }

    public static void draw(GuiGraphics graphics, String text, float x, float y, int color) {
        if (text == null || text.isEmpty()) {
            return;
        }
        ensureActive();
        int tint = Paint.tone(tintUi(color));
        if (active != null) {
            active.draw(graphics, text, x, y, tint);
            return;
        }
        drawMinecraft(graphics, text, x, y, tint, pixelSize());
    }

    public static void drawPreview(GuiGraphics graphics, String name, float x, float y, int color) {
        int size = previewSize();
        int tint = Paint.tone(color);
        if (FontCatalog.STANDARD.equals(name)) {
            drawMinecraft(graphics, name, x, y, tint, size);
            return;
        }
        int raster = Math.max(1, Math.round(size * guiScale()));
        GlyphPage page = previews.get(name);
        if (page == null || page.pixelSize() != raster) {
            if (pendingPreview == null) {
                pendingPreview = name;
            }
            drawMinecraft(graphics, name, x, y, tint, size);
            return;
        }
        page.draw(graphics, name, x, y, tint);
    }

    public static void pumpPreview() {
        if (pendingPreview == null) {
            return;
        }
        String name = pendingPreview;
        pendingPreview = null;
        Path path = FontCatalog.path(name);
        if (path == null) {
            return;
        }
        int size = previewSize();
        GlyphPage page = GlyphPage.open(library(), path, size, guiScale());
        if (page == null) {
            return;
        }
        GlyphPage previous = previews.remove(name);
        if (previous != null) {
            previous.close();
        }
        previews.put(name, page);
        while (previews.size() > PREVIEW_LIMIT) {
            var eldest = previews.entrySet().iterator().next();
            eldest.getValue().close();
            previews.remove(eldest.getKey());
        }
    }

    private static void ensureActive() {
        String name = ClientSettings.font();
        if (name == null) {
            name = "";
        }
        int size = pixelSize();
        float scale = guiScale();
        String key = name + "@" + size + "@" + scale;
        if (key.equals(activeKey)) {
            return;
        }
        if (!name.isBlank() && FontCatalog.path(name) == null && !FontCatalog.ready()) {
            return;
        }
        if (active != null) {
            active.close();
            active = null;
        }
        activeKey = key;
        Path path = FontCatalog.path(name);
        if (path == null) {
            return;
        }
        active = GlyphPage.open(library(), path, size, scale);
        if (active == null) {
            activeKey = "";
        }
    }

    private static void drawMinecraft(GuiGraphics graphics, String text, float x, float y, int color, int size) {
        float scale = Math.max(0.05F, size / 9.0F);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        graphics.drawString(minecraft(), text, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    private static float minecraftScale() {
        return Math.max(0.05F, pixelSize() / 9.0F);
    }

    private static int previewSize() {
        return 13;
    }

    private static float guiScale() {
        return Math.max(1.0F, (float) Minecraft.getInstance().getWindow().getGuiScale());
    }

    private static Font minecraft() {
        return Minecraft.getInstance().font;
    }

    private static long library() {
        if (library != 0L) {
            return library;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer created = stack.mallocPointer(1);
            if (FreeType.FT_Init_FreeType(created) != 0) {
                return 0L;
            }
            library = created.get(0);
            return library;
        }
    }
}

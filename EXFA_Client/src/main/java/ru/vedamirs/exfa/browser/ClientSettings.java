package ru.vedamirs.exfa.browser;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import ru.vedamirs.exfa.render.GradientTextures;
import ru.vedamirs.exfa.ui.GradientStyle;

public final class ClientSettings {
    private static final Gson GSON = new Gson();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("exfa.json");
    private static boolean autoApprove;
    private static String site = "";
    private static int panelX = -1;
    private static int panelY = -1;
    private static int panelWidth = 760;
    private static int panelHeight = 480;
    private static int brightness = 50;
    private static int fontSize = 11;
    private static int panelColor = 0xFF161820;
    private static int wheelColor = 0xFF161820;
    private static int textColor = 0xFFF4F7FB;
    private static String font = "";
    private static final GradientStyle PANEL_GRADIENT = GradientStyle.create();
    private static final GradientStyle WHEEL_GRADIENT = GradientStyle.create();
    private static final GradientStyle WINDOW_GRADIENT = GradientStyle.create();

    static {
        load();
    }

    private ClientSettings() {
    }

    public static boolean autoApprove() {
        return autoApprove;
    }

    public static void toggle() {
        autoApprove = !autoApprove;
        save();
    }

    public static void acceptSite(String raw) {
        SiteAddress.apply(raw);
        String next = SiteAddress.origin();
        if (next.equals(site)) {
            return;
        }
        site = next;
        save();
    }

    public static int panelX() {
        return panelX;
    }

    public static int panelY() {
        return panelY;
    }

    public static void placePanel(int x, int y, int width, int height) {
        int nextWidth = Math.max(180, Math.min(4096, width));
        int nextHeight = Math.max(140, Math.min(4096, height));
        if (x == panelX && y == panelY && nextWidth == panelWidth && nextHeight == panelHeight) {
            return;
        }
        panelX = x;
        panelY = y;
        panelWidth = nextWidth;
        panelHeight = nextHeight;
        save();
    }

    public static int panelWidth() {
        return panelWidth;
    }

    public static int panelHeight() {
        return panelHeight;
    }

    public static int brightness() {
        return brightness;
    }

    public static void brightness(int value, boolean persist) {
        int next = Math.max(0, Math.min(100, value));
        if (next == brightness) {
            return;
        }
        brightness = next;
        if (persist) {
            save();
        }
    }

    public static int fontSize() {
        return fontSize;
    }

    public static void fontSize(int value, boolean persist) {
        int next = Math.max(5, Math.min(20, value));
        if (next == fontSize) {
            return;
        }
        fontSize = next;
        if (persist) {
            save();
        }
    }

    public static void resetAppearance() {
        brightness = 50;
        fontSize = 11;
        font = "";
        panelColor = 0xFF161820;
        wheelColor = 0xFF161820;
        textColor = 0xFFF4F7FB;
        PANEL_GRADIENT.reset();
        WHEEL_GRADIENT.reset();
        WINDOW_GRADIENT.reset();
        GradientTextures.markAll();
        save();
    }

    public static GradientStyle gradient(GradientStyle.Target target) {
        return switch (target) {
            case PANEL -> PANEL_GRADIENT;
            case WHEEL -> WHEEL_GRADIENT;
            case WINDOW -> WINDOW_GRADIENT;
        };
    }

    public static void store() {
        GradientTextures.markAll();
        save();
    }

    public static int panelColor() {
        return panelColor;
    }

    public static int wheelColor() {
        return wheelColor;
    }

    public static int textColor() {
        return textColor;
    }

    public static void panelColor(int color, boolean persist) {
        panelColor = color;
        if (persist) {
            save();
        }
    }

    public static void wheelColor(int color, boolean persist) {
        wheelColor = color;
        if (persist) {
            save();
        }
    }

    public static void textColor(int color, boolean persist) {
        textColor = color;
        if (persist) {
            save();
        }
    }

    public static String font() {
        return font;
    }

    public static void font(String name, boolean persist) {
        String next = name == null ? "" : name;
        if (next.equals(font)) {
            return;
        }
        font = next;
        if (persist) {
            save();
        }
    }

    private static void load() {
        if (!Files.isRegularFile(FILE)) {
            return;
        }
        try {
            Stored stored = GSON.fromJson(Files.readString(FILE), Stored.class);
            autoApprove = stored != null && stored.autoApprove;
            if (stored != null && stored.site != null && !stored.site.isBlank()) {
                site = stored.site;
                SiteAddress.apply(site);
            }
            if (stored != null && stored.panelColor != null) {
                panelColor = opaqueIfNeeded(stored.panelColor);
            }
            if (stored != null && stored.wheelColor != null) {
                wheelColor = opaqueIfNeeded(stored.wheelColor);
            }
            if (stored != null) {
                PANEL_GRADIENT.apply(stored.panelGradient);
                WHEEL_GRADIENT.apply(stored.wheelGradient);
                WINDOW_GRADIENT.apply(stored.windowGradient);
                GradientTextures.markAll();
            }
            if (stored != null && stored.textColor != null) {
                textColor = opaqueIfNeeded(stored.textColor);
            }
            if (stored != null && stored.opacity != null) {
                float factor = Math.max(0.0F, Math.min(1.0F, stored.opacity));
                panelColor = scaleAlpha(panelColor, factor);
                wheelColor = scaleAlpha(wheelColor, factor);
            }
            if (stored != null && stored.brightness != null) {
                brightness = Math.max(0, Math.min(100, stored.brightness));
            }
            if (stored != null && stored.fontSize != null) {
                fontSize = Math.max(5, Math.min(20, stored.fontSize));
            }
            if (stored != null && stored.font != null) {
                font = stored.font;
            }
            if (stored != null && stored.panelX != null && stored.panelY != null) {
                panelX = stored.panelX;
                panelY = stored.panelY;
            }
            if (stored != null && stored.panelWidth != null && stored.panelHeight != null) {
                panelWidth = Math.max(180, Math.min(4096, stored.panelWidth));
                panelHeight = Math.max(140, Math.min(4096, stored.panelHeight));
            }
        } catch (IOException | RuntimeException exception) {
            autoApprove = false;
        }
    }

    private static int scaleAlpha(int color, float factor) {
        int alpha = Math.round(((color >>> 24) & 0xFF) * factor);
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private static int opaqueIfNeeded(int color) {
        if ((color & 0xFF000000) == 0) {
            return 0xFF000000 | color;
        }
        return color;
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Stored stored = new Stored();
            stored.autoApprove = autoApprove;
            stored.site = site;
            stored.panelX = panelX >= 0 ? panelX : null;
            stored.panelY = panelY >= 0 ? panelY : null;
            stored.panelWidth = panelWidth;
            stored.panelHeight = panelHeight;
            stored.brightness = brightness;
            stored.fontSize = fontSize;
            stored.font = font;
            stored.panelColor = panelColor;
            stored.wheelColor = wheelColor;
            stored.textColor = textColor;
            stored.panelGradient = PANEL_GRADIENT.snapshot();
            stored.wheelGradient = WHEEL_GRADIENT.snapshot();
            stored.windowGradient = WINDOW_GRADIENT.snapshot();
            Files.writeString(FILE, GSON.toJson(stored), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            // The toggle still applies until the game closes.
        }
    }

    private static final class Stored {
        boolean autoApprove;
        String site;
        Integer panelX;
        Integer panelY;
        Integer panelWidth;
        Integer panelHeight;
        Float opacity;
        Integer brightness;
        Integer fontSize;
        String font;
        Integer panelColor;
        Integer wheelColor;
        Integer textColor;
        GradientStyle.Saved panelGradient;
        GradientStyle.Saved wheelGradient;
        GradientStyle.Saved windowGradient;
    }
}

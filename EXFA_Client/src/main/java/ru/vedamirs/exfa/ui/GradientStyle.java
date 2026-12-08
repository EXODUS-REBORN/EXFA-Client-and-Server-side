package ru.vedamirs.exfa.ui;

import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.platform.NativeImage;

public final class GradientStyle {
    public static final int MAX = 8;

    public enum Target {
        PANEL,
        WHEEL,
        WINDOW
    }

    public boolean enabled;
    public float angle = 90.0F;
    public float smoothness = 0.55F;
    public float alpha = 1.0F;
    public float intensity = 1.0F;
    public boolean add;
    public final List<Band> bands = new ArrayList<>();

    public static final class Band {
        public int color = 0xFF1AA8A0;
        public float angle;
        public float width = 0.4F;
        public float position = 0.5F;
        public float gap;

        public Band copy() {
            Band copy = new Band();
            copy.color = color;
            copy.angle = angle;
            copy.width = width;
            copy.position = position;
            copy.gap = gap;
            return copy;
        }
    }

    public static final class Saved {
        public Boolean enabled;
        public Float angle;
        public Float smoothness;
        public Float alpha;
        public Float intensity;
        public Boolean add;
        public List<Band> bands;
    }

    public static GradientStyle create() {
        GradientStyle style = new GradientStyle();
        Band left = new Band();
        left.color = 0xFF12304A;
        left.position = 0.18F;
        left.width = 0.42F;
        Band mid = new Band();
        mid.color = 0xFF1AA8A0;
        mid.position = 0.5F;
        mid.width = 0.28F;
        Band right = new Band();
        right.color = 0xFF0E3A3A;
        right.position = 0.82F;
        right.width = 0.42F;
        style.bands.add(left);
        style.bands.add(mid);
        style.bands.add(right);
        return style;
    }

    public Saved snapshot() {
        Saved saved = new Saved();
        saved.enabled = enabled;
        saved.angle = angle;
        saved.smoothness = smoothness;
        saved.alpha = alpha;
        saved.intensity = intensity;
        saved.add = add;
        saved.bands = new ArrayList<>();
        for (Band band : bands) {
            saved.bands.add(band.copy());
        }
        return saved;
    }

    public void apply(Saved saved) {
        if (saved == null) {
            return;
        }
        if (saved.enabled != null) {
            enabled = saved.enabled;
        }
        if (saved.angle != null) {
            angle = saved.angle;
        }
        if (saved.smoothness != null) {
            smoothness = saved.smoothness;
        }
        if (saved.alpha != null) {
            alpha = saved.alpha;
        }
        if (saved.intensity != null) {
            intensity = saved.intensity;
        }
        if (saved.add != null) {
            add = saved.add;
        }
        if (saved.bands != null && !saved.bands.isEmpty()) {
            bands.clear();
            for (Band band : saved.bands) {
                if (band == null || bands.size() >= MAX) {
                    continue;
                }
                bands.add(band.copy());
            }
        }
    }

    public void reset() {
        GradientStyle fresh = create();
        enabled = false;
        angle = fresh.angle;
        smoothness = fresh.smoothness;
        alpha = fresh.alpha;
        intensity = fresh.intensity;
        add = false;
        bands.clear();
        bands.addAll(fresh.bands);
    }

    public static void bake(GradientStyle style, NativeImage image) {
        int size = image.getWidth();
        for (int y = 0; y < size; y++) {
            float py = y / (float) (size - 1) - 0.5F;
            for (int x = 0; x < size; x++) {
                float px = x / (float) (size - 1) - 0.5F;
                int argb = sample(style, px, py);
                int alpha = (argb >>> 24) & 0xFF;
                int red = (argb >>> 16) & 0xFF;
                int green = (argb >>> 8) & 0xFF;
                int blue = argb & 0xFF;
                image.setPixelABGR(x, y, (alpha << 24) | (blue << 16) | (green << 8) | red);
            }
        }
    }

    private static int sample(GradientStyle style, float px, float py) {
        int count = style.bands.size();
        if (count == 0) {
            return 0xFF161820;
        }
        float ang = (float) Math.toRadians(style.angle);
        float along = px * (float) Math.cos(ang) + py * (float) Math.sin(ang) + 0.5F;
        along = Math.max(0.0F, Math.min(1.0F, along));
        if (count == 1) {
            return style.bands.get(0).color;
        }
        float pos = along * (count - 1);
        int index = Math.min(count - 2, (int) Math.floor(pos));
        float frac = pos - index;
        float smooth = frac * frac * (3.0F - 2.0F * frac);
        return mix(style.bands.get(index).color, style.bands.get(index + 1).color, smooth);
    }

    private static int mix(int from, int to, float amount) {
        float blend = Math.max(0.0F, Math.min(1.0F, amount));
        int alpha = lerp((from >>> 24) & 0xFF, (to >>> 24) & 0xFF, blend);
        int red = lerp((from >> 16) & 0xFF, (to >> 16) & 0xFF, blend);
        int green = lerp((from >> 8) & 0xFF, (to >> 8) & 0xFF, blend);
        int blue = lerp(from & 0xFF, to & 0xFF, blend);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private static int lerp(int from, int to, float amount) {
        return Math.round(from + (to - from) * amount);
    }
}

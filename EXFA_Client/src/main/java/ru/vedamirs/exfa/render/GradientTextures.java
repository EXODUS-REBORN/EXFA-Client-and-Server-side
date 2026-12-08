package ru.vedamirs.exfa.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import ru.vedamirs.exfa.browser.ClientSettings;
import ru.vedamirs.exfa.ui.GradientStyle;

public final class GradientTextures {
    private static final int SIZE = 128;
    private static final DynamicTexture[] TEXTURES = new DynamicTexture[GradientStyle.Target.values().length];
    private static final NativeImage[] IMAGES = new NativeImage[TEXTURES.length];
    private static final boolean[] DIRTY = new boolean[TEXTURES.length];

    static {
        for (int index = 0; index < DIRTY.length; index++) {
            DIRTY[index] = true;
        }
    }

    private GradientTextures() {
    }

    public static void mark(GradientStyle.Target target) {
        DIRTY[target.ordinal()] = true;
    }

    public static void markAll() {
        for (GradientStyle.Target target : GradientStyle.Target.values()) {
            mark(target);
        }
    }

    public static DynamicTexture get(GradientStyle.Target target) {
        int index = target.ordinal();
        if (TEXTURES[index] == null) {
            IMAGES[index] = new NativeImage(SIZE, SIZE, false);
            DynamicTexture texture = new DynamicTexture(() -> "exfa-gradient-" + target.name(), IMAGES[index]);
            TEXTURES[index] = texture;
            Minecraft.getInstance().getTextureManager().register(
                    Identifier.fromNamespaceAndPath("exfa", "gradient/" + target.name().toLowerCase(java.util.Locale.ROOT)),
                    texture
            );
            DIRTY[index] = true;
        }
        if (DIRTY[index]) {
            GradientStyle.bake(ClientSettings.gradient(target), IMAGES[index]);
            TEXTURES[index].upload();
            DIRTY[index] = false;
        }
        return TEXTURES[index];
    }
}

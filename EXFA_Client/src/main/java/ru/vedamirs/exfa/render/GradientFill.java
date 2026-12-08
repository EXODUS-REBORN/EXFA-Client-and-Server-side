package ru.vedamirs.exfa.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.DynamicTexture;
import ru.vedamirs.exfa.browser.ClientSettings;
import ru.vedamirs.exfa.ui.GradientStyle;

public final class GradientFill {
    private GradientFill() {
    }

    public static boolean plate(GuiGraphics graphics, float x, float y, float width, float height, float radius, GradientStyle.Target target) {
        return draw(graphics, x, y, width, height, radius, target, false);
    }

    public static boolean preview(GuiGraphics graphics, float x, float y, float width, float height, float radius, GradientStyle.Target target) {
        return draw(graphics, x, y, width, height, radius, target, true);
    }

    private static boolean draw(GuiGraphics graphics, float x, float y, float width, float height, float radius, GradientStyle.Target target, boolean force) {
        GradientStyle.Target source = target == GradientStyle.Target.WINDOW ? GradientStyle.Target.PANEL : target;
        GradientStyle style = ClientSettings.gradient(source);
        if (style == null || (!force && !style.enabled) || width <= 0.0F || height <= 0.0F) {
            return false;
        }
        DynamicTexture texture = GradientTextures.get(source);
        if (texture == null || texture.getTextureView() == null) {
            return false;
        }
        float pad = 1.0F;
        graphics.guiRenderState.submitGuiElement(new GradientRectState(
                ExfaPipelines.GRADIENT,
                TextureSetup.singleTexture(texture.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                graphics.pose(),
                x - pad,
                y - pad,
                x + width + pad,
                y + height + pad,
                0xFFFFFFFF,
                0xFFFFFFFF,
                -Math.abs(radius) - 0.001F,
                0.0F,
                graphics.scissorStack.peek()
        ));
        return true;
    }
}

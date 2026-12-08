package ru.vedamirs.exfa.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

public record GradientRectState(
        RenderPipeline pipeline,
        TextureSetup textureSetup,
        Matrix3x2fc pose,
        float x0,
        float y0,
        float x1,
        float y1,
        int topColor,
        int bottomColor,
        float radius,
        float feather,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
) implements GuiElementRenderState {
    public GradientRectState(
            RenderPipeline pipeline,
            TextureSetup textureSetup,
            Matrix3x2fc pose,
            float x0,
            float y0,
            float x1,
            float y1,
            int topColor,
            int bottomColor,
            float radius,
            float feather,
            ScreenRectangle scissorArea
    ) {
        this(
                pipeline,
                textureSetup,
                new Matrix3x2f(pose),
                x0,
                y0,
                x1,
                y1,
                topColor,
                bottomColor,
                radius,
                feather,
                scissorArea,
                bounds(pose, x0, y0, x1, y1, scissorArea)
        );
    }

    @Override
    public void buildVertices(VertexConsumer consumer) {
        float halfWidth = Math.abs(x1 - x0) * 0.5F;
        float halfHeight = Math.abs(y1 - y0) * 0.5F;
        vertex(consumer, x0, y0, topColor, halfWidth, halfHeight, 0, 0);
        vertex(consumer, x0, y1, bottomColor, halfWidth, halfHeight, 0, 1);
        vertex(consumer, x1, y1, bottomColor, halfWidth, halfHeight, 1, 1);
        vertex(consumer, x1, y0, topColor, halfWidth, halfHeight, 1, 0);
    }

    private void vertex(
            VertexConsumer consumer,
            float x,
            float y,
            int color,
            float halfWidth,
            float halfHeight,
            int cornerX,
            int cornerY
    ) {
        Vector2f point = new Vector2f(x, y);
        pose.transformPosition(point);
        consumer.addVertex(point.x, point.y, radius)
                .setColor(color)
                .setUv(halfWidth, halfHeight)
                .setUv1(cornerX, cornerY)
                .setLineWidth(Math.max(0.0F, feather));
    }

    private static ScreenRectangle bounds(
            Matrix3x2fc pose,
            float x0,
            float y0,
            float x1,
            float y1,
            ScreenRectangle scissor
    ) {
        int left = (int) Math.floor(Math.min(x0, x1));
        int top = (int) Math.floor(Math.min(y0, y1));
        int right = (int) Math.ceil(Math.max(x0, x1));
        int bottom = (int) Math.ceil(Math.max(y0, y1));
        ScreenRectangle area = new ScreenRectangle(left, top, Math.max(0, right - left), Math.max(0, bottom - top))
                .transformMaxBounds(pose);
        if (scissor == null) {
            return area;
        }
        ScreenRectangle hit = scissor.intersection(area);
        return hit == null ? ScreenRectangle.empty() : hit;
    }
}

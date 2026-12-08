package ru.vedamirs.exfa.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class ExfaPipelines {
    public static final VertexFormat ROUNDED_FORMAT = VertexFormat.builder()
            .add("Position", com.mojang.blaze3d.vertex.VertexFormatElement.POSITION)
            .add("Color", com.mojang.blaze3d.vertex.VertexFormatElement.COLOR)
            .add("UV0", com.mojang.blaze3d.vertex.VertexFormatElement.UV0)
            .add("UV1", com.mojang.blaze3d.vertex.VertexFormatElement.UV1)
            .add("LineWidth", com.mojang.blaze3d.vertex.VertexFormatElement.LINE_WIDTH)
            .build();

    public static final RenderPipeline ROUNDED = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("exfa", "rounded"))
            .withVertexShader(Identifier.fromNamespaceAndPath("exfa", "core/rounded"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("exfa", "core/rounded"))
            .withVertexFormat(ROUNDED_FORMAT, VertexFormat.Mode.QUADS)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .build());

    public static final RenderPipeline GRADIENT = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("exfa", "rounded_grad"))
            .withVertexShader(Identifier.fromNamespaceAndPath("exfa", "core/rounded_grad"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("exfa", "core/rounded_grad"))
            .withVertexFormat(ROUNDED_FORMAT, VertexFormat.Mode.QUADS)
            .withSampler("Sampler0")
            .withBlend(BlendFunction.TRANSLUCENT)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .build());

    private ExfaPipelines() {
    }

    public static void register() {
        ROUNDED.getLocation();
        GRADIENT.getLocation();
    }
}

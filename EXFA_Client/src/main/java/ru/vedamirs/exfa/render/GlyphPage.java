package ru.vedamirs.exfa.render;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FreeType;

final class GlyphPage implements AutoCloseable {
    private static final int SIZE = 1024;
    private static int nextPage;

    private final Identifier id;
    private final DynamicTexture texture;
    private final NativeImage image;
    private final FT_Face face;
    private final ByteBuffer file;
    private final int pixelSize;
    private final float guiScale;
    private final int ascent;
    private final Map<Integer, Glyph> glyphs = new HashMap<>();
    private int penX = 1;
    private int penY = 1;
    private int rowHeight;
    private boolean dirty = true;

    private GlyphPage(Identifier id, DynamicTexture texture, NativeImage image, FT_Face face, ByteBuffer file, int pixelSize, float guiScale, int ascent) {
        this.id = id;
        this.texture = texture;
        this.image = image;
        this.face = face;
        this.file = file;
        this.pixelSize = pixelSize;
        this.guiScale = guiScale;
        this.ascent = ascent;
    }

    static GlyphPage open(long library, Path path, int displaySize, float guiScale) {
        if (library == 0L) {
            return null;
        }
        try {
            byte[] data = Files.readAllBytes(path);
            ByteBuffer buffer = MemoryUtil.memAlloc(data.length);
            buffer.put(data).flip();
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer facePtr = stack.mallocPointer(1);
                if (FreeType.FT_New_Memory_Face(library, buffer, 0L, facePtr) != 0) {
                    MemoryUtil.memFree(buffer);
                    return null;
                }
                FT_Face face = FT_Face.create(facePtr.get(0));
                int pixelSize = Math.max(1, Math.round(Math.max(1, displaySize) * Math.max(1.0F, guiScale)));
                if (FreeType.FT_Set_Pixel_Sizes(face, 0, pixelSize) != 0) {
                    FreeType.FT_Done_Face(face);
                    MemoryUtil.memFree(buffer);
                    return null;
                }
                NativeImage image = new NativeImage(SIZE, SIZE, true);
                image.fillRect(0, 0, SIZE, SIZE, 0);
                Identifier id = Identifier.fromNamespaceAndPath("exfa", "font/" + nextPage++);
                DynamicTexture texture = new DynamicTexture(() -> "exfa-font", image);
                Minecraft.getInstance().getTextureManager().register(id, texture);
                int ascent = Math.max(1, Math.round(pixelSize * 0.80F));
                return new GlyphPage(id, texture, image, face, buffer, pixelSize, Math.max(1.0F, guiScale), ascent);
            }
        } catch (IOException | RuntimeException exception) {
            return null;
        }
    }

    int pixelSize() {
        return pixelSize;
    }

    int width(String text) {
        float pen = 0.0F;
        for (int index = 0; index < text.length(); ) {
            int code = text.codePointAt(index);
            index += Character.charCount(code);
            pen += glyph(code).advance;
        }
        return Math.max(0, Math.round(pen / guiScale));
    }

    int lineHeight() {
        return Math.max(1, Math.round(pixelSize / guiScale));
    }

    void draw(GuiGraphics graphics, String text, float x, float y, int color) {
        float pen = x;
        float rise = ascent / guiScale;
        for (int index = 0; index < text.length(); ) {
            int code = text.codePointAt(index);
            index += Character.charCount(code);
            Glyph glyph = glyph(code);
            if (glyph.width > 0 && glyph.height > 0 && texture.getTextureView() != null) {
                int x0 = Math.round(pen + glyph.bearingX / guiScale);
                int y0 = Math.round(y + rise - glyph.bearingY / guiScale);
                int x1 = x0 + Math.max(1, Math.round(glyph.width / guiScale));
                int y1 = y0 + Math.max(1, Math.round(glyph.height / guiScale));
                float u0 = glyph.u / (float) SIZE;
                float u1 = (glyph.u + glyph.width) / (float) SIZE;
                float v0 = glyph.v / (float) SIZE;
                float v1 = (glyph.v + glyph.height) / (float) SIZE;
                if (glyph.width > 1 && glyph.height > 1) {
                    u0 = (glyph.u + 0.5F) / SIZE;
                    u1 = (glyph.u + glyph.width - 0.5F) / SIZE;
                    v0 = (glyph.v + 0.5F) / SIZE;
                    v1 = (glyph.v + glyph.height - 0.5F) / SIZE;
                }
                graphics.guiRenderState.submitGuiElement(new BlitRenderState(
                        RenderPipelines.GUI_TEXTURED,
                        TextureSetup.singleTexture(texture.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)),
                        new Matrix3x2f(graphics.pose()),
                        x0,
                        y0,
                        x1,
                        y1,
                        u0,
                        u1,
                        v0,
                        v1,
                        color,
                        graphics.scissorStack.peek()
                ));
            }
            pen += glyph.advance / guiScale;
        }
        if (dirty) {
            texture.upload();
            dirty = false;
        }
    }

    private Glyph glyph(int code) {
        Glyph cached = glyphs.get(code);
        if (cached != null) {
            return cached;
        }
        Glyph created;
        try {
            created = bake(code);
        } catch (RuntimeException exception) {
            created = new Glyph(0, 0, 0, 0, 0, 0, Math.max(1, pixelSize / 2.0F));
        }
        glyphs.put(code, created);
        return created;
    }

    private Glyph bake(int code) {
        if (FreeType.FT_Load_Char(face, code, FreeType.FT_LOAD_RENDER) != 0) {
            return new Glyph(0, 0, 0, 0, 0, 0, Math.max(1, pixelSize / 2.0F));
        }
        FT_GlyphSlot slot = face.glyph();
        float advance = slot.advance().x() / 64.0F;
        if (advance <= 0.0F) {
            advance = Math.max(1.0F, pixelSize / 3.0F);
        }
        FT_Bitmap bitmap = slot.bitmap();
        int width = bitmap.width();
        int height = bitmap.rows();
        int pitch = bitmap.pitch();
        if (width <= 0 || height <= 0 || pitch == 0) {
            return new Glyph(0, 0, 0, 0, 0, 0, advance);
        }
        ByteBuffer pixels = bitmap.buffer(1);
        if (pixels == null) {
            return new Glyph(0, 0, 0, 0, 0, 0, advance);
        }
        if (penX + width + 1 >= SIZE) {
            penX = 1;
            penY += rowHeight + 1;
            rowHeight = 0;
        }
        if (penY + height + 1 >= SIZE) {
            return new Glyph(0, 0, 0, 0, 0, 0, advance);
        }
        int absPitch = Math.abs(pitch);
        int mode = bitmap.pixel_mode() & 0xFF;
        long top = MemoryUtil.memAddress(pixels);
        if (pitch < 0) {
            top += (long) pitch * (height - 1);
        }
        for (int row = 0; row < height; row++) {
            long rowAddress = top + (long) row * absPitch;
            for (int column = 0; column < width; column++) {
                int coverage = coverage(rowAddress, column, mode, absPitch);
                if (coverage == 0) {
                    continue;
                }
                image.setPixelABGR(penX + column, penY + row, (coverage << 24) | 0x00FFFFFF);
            }
        }
        dirty = true;
        Glyph glyph = new Glyph(penX, penY, width, height, slot.bitmap_left(), slot.bitmap_top(), advance);
        penX += width + 1;
        rowHeight = Math.max(rowHeight, height);
        return glyph;
    }

    private static int coverage(long row, int column, int mode, int absPitch) {
        if (mode == FreeType.FT_PIXEL_MODE_MONO) {
            int byteIndex = column >>> 3;
            if (byteIndex < 0 || byteIndex >= absPitch) {
                return 0;
            }
            int bit = 7 - (column & 7);
            return ((MemoryUtil.memGetByte(row + byteIndex) >> bit) & 1) == 0 ? 0 : 255;
        }
        if (mode == FreeType.FT_PIXEL_MODE_GRAY2) {
            int byteIndex = column >>> 2;
            if (byteIndex < 0 || byteIndex >= absPitch) {
                return 0;
            }
            int shift = (3 - (column & 3)) * 2;
            return ((MemoryUtil.memGetByte(row + byteIndex) >> shift) & 0x3) * 85;
        }
        if (mode == FreeType.FT_PIXEL_MODE_GRAY4) {
            int byteIndex = column >>> 1;
            if (byteIndex < 0 || byteIndex >= absPitch) {
                return 0;
            }
            int shift = (column & 1) == 0 ? 4 : 0;
            return ((MemoryUtil.memGetByte(row + byteIndex) >> shift) & 0xF) * 17;
        }
        if (mode == FreeType.FT_PIXEL_MODE_LCD || mode == FreeType.FT_PIXEL_MODE_LCD_V) {
            int offset = column * 3;
            if (offset < 0 || offset + 2 >= absPitch) {
                return 0;
            }
            int red = MemoryUtil.memGetByte(row + offset) & 0xFF;
            int green = MemoryUtil.memGetByte(row + offset + 1) & 0xFF;
            int blue = MemoryUtil.memGetByte(row + offset + 2) & 0xFF;
            return (red + green + blue) / 3;
        }
        if (mode == FreeType.FT_PIXEL_MODE_BGRA) {
            int offset = column * 4;
            if (offset < 0 || offset + 3 >= absPitch) {
                return 0;
            }
            int blue = MemoryUtil.memGetByte(row + offset) & 0xFF;
            int green = MemoryUtil.memGetByte(row + offset + 1) & 0xFF;
            int red = MemoryUtil.memGetByte(row + offset + 2) & 0xFF;
            int alpha = MemoryUtil.memGetByte(row + offset + 3) & 0xFF;
            return ((red + green + blue) / 3) * alpha / 255;
        }
        if (column < 0 || column >= absPitch) {
            return 0;
        }
        return MemoryUtil.memGetByte(row + column) & 0xFF;
    }

    @Override
    public void close() {
        FreeType.FT_Done_Face(face);
        MemoryUtil.memFree(file);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.getTextureManager().release(id);
        } else {
            texture.close();
        }
    }

    private record Glyph(int u, int v, int width, int height, int bearingX, int bearingY, float advance) {
    }
}

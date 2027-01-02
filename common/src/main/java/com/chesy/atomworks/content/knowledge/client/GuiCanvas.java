package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.Constants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.List;

/** Draws sprites of the handbook sheet and text in our fonts. Neighbouring calls of one kind are sent to the graphics card together. */
public final class GuiCanvas {
    public static final int WHITE = 0xFFFFFFFF;
    private static final String TINY_MARKS = " .,:-+%/()[]?!\u00B0'=";
    /** Languages with other letters than the tiny font get the normal font in this size. */
    private static final float SMALL = 0.75F;
    private static final ResourceLocation SHEET = Constants.id("textures/gui/handbook.png");

    public enum Face {
        NORMAL(null, 7, 0), TINY("tiny", 5, -1), SMALL_SYMBOL("symbol_small", 10, 3), SYMBOL("symbol", 14, 7);

        /** Height of the capitals. */
        public final int height;
        /** The game lines fonts up at their base line, this moves the upper edge of the capitals to the given y. */
        public final int shift;
        private final Style style;

        Face(@Nullable String font, int height, int shift) {
            this.height = height;
            this.shift = shift;
            style = font == null ? Style.EMPTY : Style.EMPTY.withFont(Constants.id(font));
        }

        public Component apply(String text) {
            return Component.literal(text).withStyle(style);
        }
    }

    private final GuiGraphics graphics;
    private final Font font;
    @Nullable
    private BufferBuilder sprites;
    private boolean writing;

    public GuiCanvas(GuiGraphics graphics) {
        this.graphics = graphics;
        font = Minecraft.getInstance().font;
    }

    public GuiGraphics graphics() {
        flush();
        return graphics;
    }

    /** Sends everything that is still waiting. Call it before anybody else draws. */
    public void flush() {
        if (sprites != null) {
            MeshData mesh = sprites.build();
            sprites = null;
            if (mesh != null) {
                RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                RenderSystem.setShaderTexture(0, SHEET);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableDepthTest();
                BufferUploader.drawWithShader(mesh);
                RenderSystem.enableDepthTest();
                RenderSystem.disableBlend();
            }
        }
        if (writing) {
            writing = false;
            graphics.flush();
        }
    }

    private void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int color) {
        if (writing) {
            flush();
        }
        if (sprites == null) {
            sprites = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        }
        float s = 1F / HandbookSprites.SHEET;
        Matrix4f matrix = graphics.pose().last().pose();
        sprites.addVertex(matrix, x0, y0, 0).setUv(u0 * s, v0 * s).setColor(color);
        sprites.addVertex(matrix, x0, y1, 0).setUv(u0 * s, v1 * s).setColor(color);
        sprites.addVertex(matrix, x1, y1, 0).setUv(u1 * s, v1 * s).setColor(color);
        sprites.addVertex(matrix, x1, y0, 0).setUv(u1 * s, v0 * s).setColor(color);
    }

    public void sprite(Sprite sprite, float x, float y) {
        sprite(sprite, x, y, WHITE);
    }

    public void sprite(Sprite sprite, float x, float y, int color) {
        stretched(sprite, x, y, sprite.width(), sprite.height(), color);
    }

    public void stretched(Sprite sprite, float x, float y, float width, float height, int color) {
        quad(x, y, x + width, y + height, sprite.u(), sprite.v(), sprite.u() + sprite.width(), sprite.v() + sprite.height(), color);
    }

    public void mirrored(Sprite sprite, int x, int y, boolean flipX, boolean flipY) {
        int u0 = sprite.u() + (flipX ? sprite.width() : 0);
        int v0 = sprite.v() + (flipY ? sprite.height() : 0);
        int u1 = sprite.u() + (flipX ? 0 : sprite.width());
        int v1 = sprite.v() + (flipY ? 0 : sprite.height());
        quad(x, y, x + sprite.width(), y + sprite.height(), u0, v0, u1, v1, WHITE);
    }

    /** Left part of a sprite, for progress bars. */
    public void cropped(Sprite sprite, int x, int y, int width) {
        quad(x, y, x + width, y + sprite.height(), sprite.u(), sprite.v(), sprite.u() + width, sprite.v() + sprite.height(), WHITE);
    }

    public void plate(Sprite sprite, int x, int y, int width, int height) {
        plate(sprite, x, y, width, height, WHITE);
    }

    /** Stretches a sprite but keeps its borders. */
    public void plate(Sprite sprite, int x, int y, int width, int height, int color) {
        int[] xs = {x, x + sprite.left(), x + width - sprite.right(), x + width};
        int[] ys = {y, y + sprite.top(), y + height - sprite.bottom(), y + height};
        int[] us = {sprite.u(), sprite.u() + sprite.left(), sprite.u() + sprite.width() - sprite.right(), sprite.u() + sprite.width()};
        int[] vs = {sprite.v(), sprite.v() + sprite.top(), sprite.v() + sprite.height() - sprite.bottom(), sprite.v() + sprite.height()};
        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < 3; i++) {
                if (xs[i + 1] > xs[i] && ys[j + 1] > ys[j]) {
                    quad(xs[i], ys[j], xs[i + 1], ys[j + 1], us[i], vs[j], us[i + 1], vs[j + 1], color);
                }
            }
        }
    }

    public void fill(float x, float y, float width, float height, int color) {
        Sprite white = HandbookSprites.WHITE;
        quad(x, y, x + width, y + height, white.u(), white.v(), white.u() + white.width(), white.v() + white.height(), color);
    }

    public void text(Face face, String text, float x, float y, int color) {
        text(face, text, x, y, color, true);
    }

    public void text(Face face, String text, float x, float y, int color, boolean shadow) {
        if (sprites != null) {
            flush();
        }
        writing = true;
        if (shrunk(face, text)) {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(SMALL, SMALL, 1);
            font.drawInBatch(text, 0, 0, color, shadow, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            graphics.pose().popPose();
            return;
        }
        font.drawInBatch(face.apply(text), x, y + face.shift, color, shadow, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }

    public void centered(Face face, String text, int middle, int y, int color) {
        text(face, text, middle - inkWidth(face, text) / 2, y, color);
    }

    /** Text at a multiple of the size of its font. */
    public void enlarged(Face face, String text, int x, int y, int scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        text(face, text, 0, 0, color);
        graphics.pose().popPose();
    }

    private static boolean shrunk(Face face, String text) {
        return face == Face.TINY && !text.chars().allMatch(c -> c < 128 && Character.isLetterOrDigit(c) || TINY_MARKS.indexOf(c) >= 0);
    }

    public int width(Face face, String text) {
        return shrunk(face, text) ? Mth.ceil(font.width(text) * SMALL) : font.width(face.apply(text));
    }

    /** Width without the empty column behind the last letter. */
    public int inkWidth(Face face, String text) {
        return width(face, text) - (face == Face.SYMBOL ? 2 : 1);
    }

    /** Shortens a text that is too wide. */
    public String fit(Face face, String text, int width) {
        if (width(face, text) <= width) {
            return text;
        }
        int end = text.length();
        while (end > 1 && width(face, text.substring(0, end) + "...") > width) {
            end--;
        }
        return text.substring(0, end).stripTrailing() + "...";
    }

    public List<String> wrap(String text, int width) {
        return font.getSplitter().splitLines(text, width, Style.EMPTY).stream().map(FormattedText::getString).toList();
    }

    public void exhibit(Exhibit exhibit, int x, int y) {
        flush();
        exhibit.draw(graphics, font, x, y);
    }

    public void clip(int x, int y, int width, int height) {
        flush();
        graphics.enableScissor(x, y, x + width, y + height);
    }

    public void unclip() {
        flush();
        graphics.disableScissor();
    }
}

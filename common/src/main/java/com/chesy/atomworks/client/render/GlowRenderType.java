package com.chesy.atomworks.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/** Triangles that only add light and write no depth. */
public final class GlowRenderType extends RenderType {
    public static final RenderType GLOW = new GlowRenderType();

    private GlowRenderType() {
        super("atomworks_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES, 1536, false, false, () -> {
            RENDERTYPE_LIGHTNING_SHADER.setupRenderState();
            LIGHTNING_TRANSPARENCY.setupRenderState();
            LEQUAL_DEPTH_TEST.setupRenderState();
            CULL.setupRenderState();
            COLOR_WRITE.setupRenderState();
        }, () -> {
            COLOR_WRITE.clearRenderState();
            CULL.clearRenderState();
            LEQUAL_DEPTH_TEST.clearRenderState();
            LIGHTNING_TRANSPARENCY.clearRenderState();
            RENDERTYPE_LIGHTNING_SHADER.clearRenderState();
        });
    }
}

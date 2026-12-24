package com.chesy.atomworks.content.nuclear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.simibubi.create.foundation.render.RenderTypes;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** Rods, glow and the window in front of them. The window comes last, so everything behind it stays visible. */
public class FissionCoreRenderer extends SafeBlockEntityRenderer<FissionCoreBlockEntity> {
    public FissionCoreRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(FissionCoreBlockEntity core, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = core.getBlockState();
        CachedBuffers.partial(NuclearClient.CORE_ROD, state).light(light).renderInto(pose, buffers.getBuffer(RenderType.cutout()));
        float glow = core.glow(partialTicks);
        if (glow > 0.01f) {
            int shade = Math.min(255, Math.round(glow * 255));
            CachedBuffers.partial(NuclearClient.CORE_GLOW, state).light(LightTexture.FULL_BRIGHT).disableDiffuse().color(shade, shade, shade, 255)
                .renderInto(pose, buffers.getBuffer(RenderTypes.additive()));
        }
        CachedBuffers.partial(NuclearClient.CORE_WINDOW, state).light(light).renderInto(pose, buffers.getBuffer(RenderType.translucent()));
    }
}

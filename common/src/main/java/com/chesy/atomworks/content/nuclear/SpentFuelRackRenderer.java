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

public class SpentFuelRackRenderer extends SafeBlockEntityRenderer<SpentFuelRackBlockEntity> {
    private static final float CELL = 7 / 16f;

    public SpentFuelRackRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(SpentFuelRackBlockEntity rack, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = rack.getBlockState();
        for (int i = 0; i < Math.min(SpentFuelRackBlockEntity.RODS, rack.hot() + rack.cold()); i++) {
            boolean hot = i < rack.hot();
            CachedBuffers.partial(hot ? NuclearClient.HOT_ROD : NuclearClient.COLD_ROD, state).translate(i % 2 * CELL, 0, i / 2 * CELL)
                .light(hot ? LightTexture.FULL_BRIGHT : light).renderInto(pose, buffers.getBuffer(RenderType.cutout()));
        }
        if (rack.hot() > 0 && rack.isWet()) {
            int shade = 90 + 35 * rack.hot();
            CachedBuffers.partial(NuclearClient.RACK_GLOW, state).light(LightTexture.FULL_BRIGHT).disableDiffuse().color(shade, shade, shade, 255)
                .renderInto(pose, buffers.getBuffer(RenderTypes.additive()));
        }
    }
}

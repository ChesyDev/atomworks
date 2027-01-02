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

public class BreedingBlanketRenderer extends SafeBlockEntityRenderer<BreedingBlanketBlockEntity> {
    public BreedingBlanketRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(BreedingBlanketBlockEntity blanket, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = blanket.getBlockState();
        if (!blanket.inventory().getItem(0).isEmpty()) {
            CachedBuffers.partial(NuclearClient.BLANKET_LITHIUM, state).light(light).renderInto(pose, buffers.getBuffer(RenderType.cutout()));
        }
        int shade = Math.round(blanket.glow() * 200);
        if (shade > 4) {
            CachedBuffers.partial(NuclearClient.BLANKET_GLOW, state).light(LightTexture.FULL_BRIGHT).disableDiffuse().color(shade, shade, shade, 255)
                .renderInto(pose, buffers.getBuffer(RenderTypes.additive()));
        }
    }
}

package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

import static com.chesy.atomworks.content.gas.GasClient.PIXEL;

public class CryogenicTankRenderer extends SafeBlockEntityRenderer<CryogenicTankBlockEntity> {
    public CryogenicTankRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(CryogenicTankBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float low = entity.getBlockState().getValue(CryogenicTankBlock.BOTTOM) ? 3 * PIXEL : 0;
        float high = entity.getBlockState().getValue(CryogenicTankBlock.TOP) ? 12 * PIXEL : 1;
        FluidBoxes.tank(entity.tank(), 3.5f * PIXEL, low, 3.5f * PIXEL, 12.5f * PIXEL, high, 12.5f * PIXEL, pose, buffers, light);
        CachedBuffers.partial(GasClient.CRYO_TANK_GLASS, entity.getBlockState()).light(light).renderInto(pose, buffers.getBuffer(RenderType.translucentMovingBlock()));
    }
}

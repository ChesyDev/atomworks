package com.chesy.atomworks.content.power;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class CoolingTowerRenderer extends KineticBlockEntityRenderer<CoolingTowerBlockEntity> {
    public CoolingTowerRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(CoolingTowerBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        Direction back = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).getOpposite();
        standardKineticRotationTransform(CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, back), entity, light)
            .renderInto(pose, buffers.getBuffer(RenderType.solid()));
        CachedBuffers.partial(PowerClient.TOWER_FAN, state).rotateCentered((float) Math.toRadians(entity.fanAngle(partialTicks)), Direction.UP)
            .light(light).renderInto(pose, buffers.getBuffer(RenderType.cutoutMipped()));
        FluidBoxes.tank(entity.tanks().get(1), 2 / 16f, 1.5f / 16, 2 / 16f, 14 / 16f, 3.6f / 16, 14 / 16f, pose, buffers, light);
    }
}

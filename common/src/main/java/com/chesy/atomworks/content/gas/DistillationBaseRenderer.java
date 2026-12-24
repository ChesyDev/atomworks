package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import static com.chesy.atomworks.content.gas.GasClient.PIXEL;

public class DistillationBaseRenderer extends MachineRenderer<DistillationBaseBlockEntity> {
    public DistillationBaseRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderParts(DistillationBaseBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        Direction facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        float turn = entity.pumpAngle(partialTicks) % 360 * GasClient.spinSign(facing);
        draw(facing(GasClient.COLUMN_PUMP, state, facing)
            .translate(3 * PIXEL, -PIXEL, -6.9f * PIXEL)
            .rotateCentered((float) Math.toRadians(turn), Direction.SOUTH), pose, buffers, RenderType.solid(), light);
        HeatLevel heat = entity.heat();
        if (heat.isAtLeast(HeatLevel.FADING)) {
            draw(facing(heat == HeatLevel.SEETHING ? GasClient.COLUMN_SOUL_FIRE : GasClient.COLUMN_FIRE, state, facing).disableDiffuse(),
                pose, buffers, RenderType.cutoutMipped(), LightTexture.FULL_BRIGHT);
        }
        pose.pushPose();
        GasClient.turn(pose, facing);
        FluidBoxes.tank(entity.tanks().get(0), 2.65f * PIXEL, 4.65f * PIXEL, 0.5f * PIXEL, 6.35f * PIXEL, 9.35f * PIXEL, 0.95f * PIXEL, pose, buffers, light);
        pose.popPose();
        draw(facing(GasClient.COLUMN_GLASS, state, facing), pose, buffers, RenderType.translucent(), light);
    }
}

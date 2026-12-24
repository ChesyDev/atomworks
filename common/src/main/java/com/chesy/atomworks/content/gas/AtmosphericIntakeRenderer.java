package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import static com.chesy.atomworks.content.gas.GasClient.PIXEL;

public class AtmosphericIntakeRenderer extends MachineRenderer<AtmosphericIntakeBlockEntity> {
    private static final float NEEDLE_RANGE = 75;

    public AtmosphericIntakeRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderParts(AtmosphericIntakeBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        Direction facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        float turn = entity.fanAngle(partialTicks) % 360 * GasClient.spinSign(facing);
        draw(facing(GasClient.INTAKE_FAN, state, facing)
            .translate(0, -PIXEL, 0)
            .rotateCentered((float) Math.toRadians(turn), Direction.SOUTH), pose, buffers, RenderType.solid(), light);
        float needle = NEEDLE_RANGE * (2 * entity.gauge(partialTicks) - 1);
        draw(facing(GasClient.INTAKE_NEEDLE, state, facing)
            .translate(5 * PIXEL, 5 * PIXEL, 0)
            .rotateCentered((float) Math.toRadians(needle), Direction.SOUTH), pose, buffers, RenderType.solid(), light);
    }
}

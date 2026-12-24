package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.chesy.atomworks.client.render.MachineRenderer;
import com.chesy.atomworks.storage.MachineTank;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import static com.chesy.atomworks.content.gas.GasClient.PIXEL;

public class CryocoolerRenderer extends MachineRenderer<CryocoolerBlockEntity> {
    private static final float STROKE = 1.1f * PIXEL;
    private static final float CYLINDER_X = 3.25f * PIXEL;
    private static final float CYLINDER_Z = 2.5f * PIXEL;
    private static final float HEAD_X = 8 * PIXEL;
    private static final float HEAD_Y = 12.4f * PIXEL;
    private static final float HEAD_Z = 4.5f * PIXEL;
    private static final float INPUT_X = 13.5f * PIXEL;
    private static final float OUTPUT_X = 2.5f * PIXEL;
    private static final float GAUGE_Z = 2.5f * PIXEL;
    private static final float GAUGE_SIZE = 1.25f * PIXEL;

    public CryocoolerRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderParts(CryocoolerBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        Direction facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        float stroke = entity.stroke(partialTicks) * STROKE;
        for (int side : new int[]{-1, 1}) {
            draw(facing(GasClient.CRYO_PISTON, state, facing).translate(side * CYLINDER_X, side * stroke, CYLINDER_Z), pose, buffers, RenderType.solid(), light);
        }
        float chill = entity.chill(partialTicks);
        if (chill > 0.02f) {
            draw(facing(GasClient.CRYO_FROST, state, facing).translate(HEAD_X, HEAD_Y, HEAD_Z).scale(chill).translate(-HEAD_X, -HEAD_Y, -HEAD_Z), pose, buffers, RenderType.solid(), light);
        }
        pose.pushPose();
        GasClient.turn(pose, facing);
        gauge(entity.tanks().get(0), INPUT_X, pose, buffers, light);
        gauge(entity.tanks().get(1), OUTPUT_X, pose, buffers, light);
        pose.popPose();
        draw(facing(GasClient.CRYO_GLASS, state, facing), pose, buffers, RenderType.translucent(), light);
    }

    private static void gauge(MachineTank tank, float x, PoseStack pose, MultiBufferSource buffers, int light) {
        FluidBoxes.tank(tank, x - GAUGE_SIZE, 3.25f * PIXEL, GAUGE_Z - GAUGE_SIZE, x + GAUGE_SIZE, 8.95f * PIXEL, GAUGE_Z + GAUGE_SIZE, pose, buffers, light);
    }
}

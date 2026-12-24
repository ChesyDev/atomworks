package com.chesy.atomworks.content.nuclear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

public class ControlRodDriveRenderer extends SafeBlockEntityRenderer<ControlRodDriveBlockEntity> {
    private static final float STROKE = 6.4f / 16;
    private static final float LAMP_STEP = 2 / 16f;
    private static final int LAMPS = 5;
    private static final float GEAR_TURNS = 3;
    private static final int OUT_COLOR = 0xFFFF5E41;
    private static final int PARTLY_COLOR = 0xFFFFB03A;
    private static final int IN_COLOR = 0xFF8FE645;

    public ControlRodDriveRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(ControlRodDriveBlockEntity drive, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = drive.getBlockState();
        float depth = drive.depth(partialTicks);
        CachedBuffers.partial(NuclearClient.DRIVE_CARRIAGE, state).translate(0, -depth * STROKE, 0).light(light).renderInto(pose, buffers.getBuffer(RenderType.cutout()));
        CachedBuffers.partial(NuclearClient.DRIVE_GEAR, state).rotateCentered(depth * GEAR_TURNS * Mth.TWO_PI, Direction.UP).light(light).renderInto(pose, buffers.getBuffer(RenderType.cutout()));
        int lamp = Math.round((1 - depth) * (LAMPS - 1));
        int color = depth <= 0 ? OUT_COLOR : depth >= 1 ? IN_COLOR : PARTLY_COLOR;
        CachedBuffers.partial(NuclearClient.DRIVE_LAMP, state).translate(0, lamp * LAMP_STEP, 0).light(LightTexture.FULL_BRIGHT).disableDiffuse().color(color)
            .renderInto(pose, buffers.getBuffer(RenderType.cutout()));
    }
}

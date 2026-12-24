package com.chesy.atomworks.content.power;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class SolarArrayRenderer extends MachineRenderer<SolarArrayBlockEntity> {
    private static final float PIVOT = 13 / 16f;
    private static final float LAMP_PITCH = 1.75f / 16;

    public SolarArrayRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderParts(SolarArrayBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        BlockPos pos = entity.getBlockPos();
        // Panels are wider than a block. Neighbours get slightly different heights, so overlapping ones do not flicker.
        float lift = ((pos.getX() & 1) * 2 + (pos.getZ() & 1)) * 0.004f;
        draw(partial(PowerClient.SOLAR_PANEL, state)
            .translate(0.5f, PIVOT + lift, 0.5f)
            .rotateZDegrees(entity.tilt(partialTicks))
            .translate(-0.5f, -PIVOT, -0.5f), pose, buffers, RenderType.solid(), light);
        for (int side = 0; side < 4; side++) {
            for (int i = 0; i < entity.step(); i++) {
                draw(partial(PowerClient.SOLAR_LAMP, state).rotateYCenteredDegrees(side * 90).translate(i * LAMP_PITCH, 0, 0).disableDiffuse(), pose, buffers, RenderType.solid(), LightTexture.FULL_BRIGHT);
            }
        }
    }
}

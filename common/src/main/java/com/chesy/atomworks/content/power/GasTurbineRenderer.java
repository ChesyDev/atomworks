package com.chesy.atomworks.content.power;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

public class GasTurbineRenderer extends MachineRenderer<GasTurbineBlockEntity> {
    private static final int BLADES = 12;
    private static final float NOZZLE = 14 / 16f;

    public GasTurbineRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderParts(GasTurbineBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        Direction front = entity.exhaustSide().getOpposite();
        float angle = entity.rotorAngle(partialTicks) * entity.exhaustSide().getAxisDirection().getStep();
        draw(facing(PowerClient.TURBINE_ROTOR, state, front).rotateZCenteredDegrees(angle), pose, buffers, RenderType.solid(), light);
        for (int i = 0; i < BLADES; i++) {
            draw(facing(PowerClient.TURBINE_BLADE, state, front).rotateZCenteredDegrees(angle + i * 360f / BLADES), pose, buffers, RenderType.solid(), light);
        }
        float spool = entity.spool(partialTicks);
        if (spool < 0.05f) {
            return;
        }
        float time = time(entity) + entity.getBlockPos().hashCode() % 100;
        float flicker = 0.92f + 0.05f * Mth.sin(time * 1.9f) + 0.03f * Mth.sin(time * 3.1f);
        int alpha = Mth.clamp((int) (spool * 255), 0, 255);
        int shine = Mth.clamp((int) (flicker * 255), 0, 255);
        draw(facing(PowerClient.TURBINE_HEAT, state, front).color(shine, shine, shine, alpha).disableDiffuse(), pose, buffers, RenderType.translucent(), LightTexture.FULL_BRIGHT);
        float length = spool * spool * flicker;
        draw(facing(PowerClient.TURBINE_FLAME, state, front)
            .rotateZCenteredDegrees(angle * 0.25f)
            .translate(0.5f, 0.5f, NOZZLE)
            .scale(0.9f + 0.08f * flicker, 0.9f + 0.08f * flicker, length)
            .translate(-0.5f, -0.5f, -NOZZLE)
            .color(255, 255, 255, alpha)
            .disableDiffuse(), pose, buffers, RenderType.translucent(), LightTexture.FULL_BRIGHT);
    }
}

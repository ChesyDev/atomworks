package com.chesy.atomworks.content.power;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** Charge bars on every side without a shaft. While energy moves a dim segment runs up or down the bar. */
public class AccumulatorRenderer extends MachineRenderer<AccumulatorBlockEntity> {
    private static final int SEGMENTS = 8;
    private static final float PITCH = 1.5f / 16;
    private static final int GREEN = 0x8FE645;
    private static final int ORANGE = 0xFF9C2A;

    public AccumulatorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderShaft(AccumulatorBlockEntity entity, PoseStack pose, MultiBufferSource buffers, int light) {
        renderRotatingKineticBlock(entity, shaft(entity.getBlockState().getValue(AccumulatorBlock.AXIS)), pose, buffers.getBuffer(RenderType.solid()), light);
    }

    @Override
    protected void renderParts(AccumulatorBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        Direction.Axis axis = state.getValue(AccumulatorBlock.AXIS);
        int sides = axis == Direction.Axis.Y ? 4 : 2;
        float start = axis == Direction.Axis.X ? 90 : 0;
        int lit = Mth.ceil(entity.fill() * SEGMENTS);
        int color = AccumulatorItem.color(entity.fill());
        boolean charging = entity.mode() == AccumulatorBlockEntity.Mode.CHARGING;
        boolean active = entity.isActive();
        float phase = time(entity) / 20 % 1;
        int runner = !active ? -1 : (int) ((charging ? phase : 1 - phase) * SEGMENTS);
        for (int side = 0; side < sides; side++) {
            float turn = start + side * 360f / sides;
            for (int i = 0; i < SEGMENTS; i++) {
                boolean on = i < lit;
                if (on || i == runner && charging) {
                    float shine = on ? i == runner ? 1 : active ? 0.82f : 0.9f : 0.3f;
                    glow(partial(PowerClient.ACCUMULATOR_SEGMENT, state).rotateYCenteredDegrees(turn).translate(0, i * PITCH, 0), color, shine, pose, buffers);
                }
            }
            if (active) {
                float pulse = 0.7f + 0.3f * Mth.sin(phase * Mth.TWO_PI);
                glow(partial(PowerClient.ACCUMULATOR_LAMP, state).rotateYCenteredDegrees(turn), charging ? GREEN : ORANGE, pulse, pose, buffers);
            }
        }
    }

    /** Draws a white part in a colour that ignores the light of the world. */
    static void glow(SuperByteBuffer buffer, int color, float shine, PoseStack pose, MultiBufferSource buffers) {
        int red = (int) ((color >> 16 & 255) * shine);
        int green = (int) ((color >> 8 & 255) * shine);
        int blue = (int) ((color & 255) * shine);
        draw(buffer.color(red, green, blue, 255).disableDiffuse(), pose, buffers, RenderType.solid(), LightTexture.FULL_BRIGHT);
    }
}

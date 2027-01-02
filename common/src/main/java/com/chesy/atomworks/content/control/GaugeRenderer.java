package com.chesy.atomworks.content.control;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** The needle and the number below it. */
public class GaugeRenderer extends SafeBlockEntityRenderer<GaugeBlockEntity> {
    private static final float SWEEP = 62;
    private static final float PIVOT_Y = 7.5f;
    private static final float TEXT_Y = 3.5f;
    private static final float TEXT_WIDTH = 11;
    private static final float TEXT_HEIGHT = 2.6f;
    private static final float FRONT = -3.45f;
    private static final int GOOD = 0xFF8FE645;
    private static final int BAD = 0xFFFF5A3C;
    private static final int OFF = 0xFF55606A;

    private final Font font;

    public GaugeRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    @Override
    protected void renderSafe(GaugeBlockEntity gauge, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction facing = gauge.getBlockState().getValue(ControlBlock.FACING);
        float pivot = PIVOT_Y / 16;
        CachedBuffers.partial(ControlClient.NEEDLE, gauge.getBlockState())
            .rotateYCenteredDegrees(180 - facing.toYRot())
            .translate(0.5f, pivot, 0)
            .rotateZDegrees(SWEEP - 2 * SWEEP * gauge.needle(partialTicks))
            .translate(-0.5f, -pivot, 0)
            .light(light).renderInto(pose, buffers.getBuffer(RenderType.solid()));
        Monitored.Reading reading = gauge.reading();
        String text = reading == null ? "---" : reading.value();
        float scale = Math.min(TEXT_HEIGHT / 7, TEXT_WIDTH / font.width(text)) / 16;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(0, (TEXT_Y - 8) / 16, FRONT / 16);
        pose.scale(scale, -scale, scale);
        font.drawInBatch(text, -(font.width(text) - 1) / 2f, -3.5f, reading == null ? OFF : reading.bad() ? BAD : GOOD, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0,
            LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}

package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.chesy.atomworks.content.power.AccumulatorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;

/** Charge bars on the three sides that take energy. A bright segment runs up while it charges and down while it gives energy. */
public class BatteryRenderer extends SafeBlockEntityRenderer<BatteryBlockEntity> {
    private static final int SEGMENTS = 8;
    private static final float PITCH = 1.25f / 16;

    public BatteryRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(BatteryBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int lit = Mth.ceil(entity.fill() * SEGMENTS);
        int color = AccumulatorItem.color(entity.fill());
        float phase = AnimationTickHolder.getRenderTime(entity.getLevel()) / 20 % 1;
        boolean active = Math.abs(entity.flow()) >= 1;
        int runner = active ? (int) ((entity.flow() > 0 ? phase : 1 - phase) * SEGMENTS) : -1;
        float front = 180 - entity.getBlockState().getValue(BatteryBlock.FACING).toYRot();
        for (int side = 1; side < 4; side++) {
            for (int i = 0; i < SEGMENTS; i++) {
                if (i < lit || i == runner && entity.flow() > 0) {
                    float shine = i >= lit ? 0.3f : i == runner || !active ? 1 : 0.8f;
                    MachineRenderer.glow(CachedBuffers.partial(ElectricClient.BATTERY_SEGMENT, entity.getBlockState()).rotateYCenteredDegrees(front + side * 90).translate(0, i * PITCH, 0),
                        color, shine, pose, buffers);
                }
            }
        }
    }
}

package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** Generator wheel above the middle column. */
public class FusionOutputRenderer extends MachineRenderer<FusionOutputBlockEntity> {
    public FusionOutputRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderParts(FusionOutputBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        draw(partial(FusionClient.WHEEL, entity.getBlockState())
            .rotateCentered((float) Math.toRadians(entity.wheelAngle(partialTicks) % 360), Direction.UP), pose, buffers, RenderType.solid(), light);
    }
}

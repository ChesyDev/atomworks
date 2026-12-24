package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

public class CentrifugeRenderer extends MachineRenderer<CentrifugeBlockEntity> {
    public CentrifugeRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderParts(CentrifugeBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        draw(partial(ChemistryClient.CENTRIFUGE_ROTOR, entity.getBlockState())
            .rotateCentered((float) Math.toRadians(entity.rotorAngle(partialTicks) % 360), Direction.UP), pose, buffers, RenderType.cutout(), light);
    }
}

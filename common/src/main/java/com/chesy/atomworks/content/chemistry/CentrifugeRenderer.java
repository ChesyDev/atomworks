package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
            .rotateCentered((float) Math.toRadians(entity.rotorAngle(partialTicks)), Direction.UP), pose, buffers, RenderType.cutout(), light);
        for (int side = 0; side < 4; side++) {
            pose.pushPose();
            pose.rotateAround(Axis.YP.rotationDegrees(side * 90), 0.5f, 0, 0.5f);
            ChemistryRendering.lamps(entity, ChemistryClient.CENTRIFUGE_LAMP, -1, 0, partialTicks, pose, buffers);
            pose.popPose();
        }
    }
}

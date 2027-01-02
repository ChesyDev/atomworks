package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;

/** Fills the inside of the vessel with water. The blue glow of the cores lights it up. */
public class ReactorVesselRenderer extends SafeBlockEntityRenderer<ReactorControllerBlockEntity> {
    private static final float GAP = 0.01f;

    public ReactorVesselRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(ReactorControllerBlockEntity controller, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!controller.isFormed() || controller.water().isEmpty()) {
            return;
        }
        BlockPos pos = controller.getBlockPos();
        BlockPos min = controller.min(), max = controller.max();
        float x0 = min.getX() + 1 - pos.getX() + GAP, x1 = max.getX() - pos.getX() - GAP;
        float y0 = min.getY() + 1 - pos.getY() + GAP, z0 = min.getZ() + 1 - pos.getZ() + GAP;
        float z1 = max.getZ() - pos.getZ() - GAP;
        float y1 = y0 + (max.getY() - min.getY() - 1 - 2 * GAP) * controller.water().fill();
        FluidBoxes.pool(controller.water().fluid(), x0, y0, z0, x1, y1, z1, pose, buffers, controller.hottest() > ReactorRules.VESSEL_START ? LightTexture.pack(12, 15) : light);
    }
}

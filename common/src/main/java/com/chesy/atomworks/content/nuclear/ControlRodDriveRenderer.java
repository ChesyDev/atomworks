package com.chesy.atomworks.content.nuclear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class ControlRodDriveRenderer extends SafeBlockEntityRenderer<ControlRodDriveBlockEntity> {
    public ControlRodDriveRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(ControlRodDriveBlockEntity drive, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        CachedBuffers.partial(NuclearClient.DRIVE_ROD, drive.getBlockState()).translate(0, -drive.depth(partialTicks) * 6.5f / 16, 0)
            .light(light).renderInto(pose, buffers.getBuffer(RenderType.cutout()));
    }
}

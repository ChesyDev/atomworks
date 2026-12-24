package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

import static com.chesy.atomworks.content.gas.GasClient.PIXEL;

/** Draws the product behind the four windows and lights up the number while the tray is filled. */
public class DistillationTrayRenderer extends SafeBlockEntityRenderer<DistillationTrayBlockEntity> {
    private static final float LOW = 4.2f * PIXEL;
    private static final float HIGH = 10 * PIXEL;
    private static final float LEFT = 5.35f * PIXEL;
    private static final float RIGHT = 10.65f * PIXEL;
    private static final float OUTER = 2 * PIXEL;
    private static final float INNER = 5 * PIXEL;

    public DistillationTrayRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(DistillationTrayBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        if (entity.isLit()) {
            CachedBuffers.partial(GasClient.TRAY_LIT[entity.number() - 1], state).disableDiffuse().light(LightTexture.FULL_BRIGHT).renderInto(pose, buffers.getBuffer(RenderType.cutoutMipped()));
        }
        window(entity, LEFT, OUTER, RIGHT, INNER, pose, buffers, light);
        window(entity, LEFT, 1 - INNER, RIGHT, 1 - OUTER, pose, buffers, light);
        window(entity, OUTER, LEFT, INNER, RIGHT, pose, buffers, light);
        window(entity, 1 - INNER, LEFT, 1 - OUTER, RIGHT, pose, buffers, light);
        CachedBuffers.partial(GasClient.TRAY_GLASS, state).light(light).renderInto(pose, buffers.getBuffer(RenderType.translucent()));
    }

    private static void window(DistillationTrayBlockEntity entity, float x0, float z0, float x1, float z1, PoseStack pose, MultiBufferSource buffers, int light) {
        FluidBoxes.tank(entity.tank(), x0, LOW, z0, x1, HIGH, z1, pose, buffers, light);
    }
}

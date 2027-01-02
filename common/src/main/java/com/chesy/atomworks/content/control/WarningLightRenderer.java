package com.chesy.atomworks.content.control;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/** A mirror turns around the bulb and throws two beams of light. The siren has nothing to draw. */
public class WarningLightRenderer extends SafeBlockEntityRenderer<AlarmBlockEntity> {
    private static final float SPEED = 9;
    private static final float HEIGHT = 7 / 16f;
    private static final float LENGTH = 2.2f;
    private static final int COLOR = 0xFF5A30;

    public WarningLightRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(AlarmBlockEntity light, float partialTicks, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
        if (!light.getBlockState().is(ControlContent.LIGHT.get())) {
            return;
        }
        Direction facing = light.getBlockState().getValue(ControlBlock.FACING);
        boolean active = light.isActive();
        float angle = active ? AnimationTickHolder.getRenderTime(light.getLevel()) * SPEED % 360 : 0;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(facing.getRotation());
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.translate(-0.5, -0.5, -0.5);
        if (active) {
            MachineRenderer.glow(CachedBuffers.partial(ControlClient.BULB, light.getBlockState()), 0xFFD9A0, 1, pose, buffers);
        }
        CachedBuffers.partial(ControlClient.MIRROR, light.getBlockState()).light(packedLight).renderInto(pose, buffers.getBuffer(RenderType.solid()));
        if (active) {
            pose.translate(0.5, HEIGHT, 0.5);
            VertexConsumer beams = buffers.getBuffer(RenderType.lightning());
            for (int side = 0; side < 2; side++) {
                beam(beams, pose.last().pose());
                pose.mulPose(Axis.YP.rotationDegrees(180));
            }
        }
        pose.popPose();
    }

    /** Four sides of a beam that gets wider and fades out. */
    private static void beam(VertexConsumer beams, Matrix4f matrix) {
        float near = 0.09f;
        float far = 0.42f;
        float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            float[] a = corners[i];
            float[] b = corners[(i + 1) % 4];
            vertex(beams, matrix, a[0] * near, a[1] * near, 0.3f, 150);
            vertex(beams, matrix, b[0] * near, b[1] * near, 0.3f, 150);
            vertex(beams, matrix, b[0] * far, b[1] * far, LENGTH, 0);
            vertex(beams, matrix, a[0] * far, a[1] * far, LENGTH, 0);
            vertex(beams, matrix, a[0] * near, a[1] * near, 0.3f, 150);
            vertex(beams, matrix, a[0] * far, a[1] * far, LENGTH, 0);
            vertex(beams, matrix, b[0] * far, b[1] * far, LENGTH, 0);
            vertex(beams, matrix, b[0] * near, b[1] * near, 0.3f, 150);
        }
    }

    private static void vertex(VertexConsumer beams, Matrix4f matrix, float x, float y, float z, int alpha) {
        beams.addVertex(matrix, x, y, z).setColor(COLOR | alpha << 24);
    }

    /** Called by the loader on NeoForge. */
    public AABB getRenderBoundingBox(AlarmBlockEntity light) {
        return new AABB(light.getBlockPos()).inflate(LENGTH);
    }
}

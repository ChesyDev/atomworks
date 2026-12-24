package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class LaserEtcherRenderer extends MachineRenderer<LaserEtcherBlockEntity> {
    private static final float NOZZLE = -7.5f;
    private static final float DISTANCE = 32;
    private static final int WHITE = 0xFFFFFF;

    public LaserEtcherRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderShaft(LaserEtcherBlockEntity entity, PoseStack pose, MultiBufferSource buffers, int light) {
        KineticBlockEntityRenderer.renderRotatingKineticBlock(entity, shaft(getRotationAxisOf(entity)), pose, buffers.getBuffer(RenderType.solid()), light);
    }

    @Override
    protected void renderParts(LaserEtcherBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        Direction facing = state.getValue(HorizontalMachineBlock.HORIZONTAL_FACING);
        LaserHead head = entity.head();
        ItemStack stack = entity.lens();
        LaserLens lens = LaserLens.of(stack);
        boolean burning = head.isBurning() && !stack.isEmpty();
        float x = head.x(partialTicks);
        float z = head.z(partialTicks);

        draw(facing(HeatClient.ETCHER_BRIDGE, state, facing).translate(0, 0, z / 16), pose, buffers, RenderType.solid(), light);
        draw(facing(HeatClient.ETCHER_HEAD, state, facing).translate(x / 16, 0, z / 16), pose, buffers, RenderType.solid(), light);
        PartialModel glass = HeatClient.lens(lens);
        if (glass != null && !stack.isEmpty()) {
            draw(facing(glass, state, facing), pose, buffers, RenderType.solid(), burning ? LightTexture.FULL_BRIGHT : light);
        }
        if (burning) {
            int color = 0xFF000000 | lens.color;
            draw(facing(HeatClient.ETCHER_PLASMA, state, facing).disableDiffuse().color(color), pose, buffers, RenderType.solid(), LightTexture.FULL_BRIGHT);
            draw(facing(HeatClient.ETCHER_RING, state, facing).translate(x / 16, 0, z / 16).disableDiffuse().color(color), pose, buffers, RenderType.solid(), LightTexture.FULL_BRIGHT);
        }

        MachinePose.turn(pose, facing);
        if (glass == null && !stack.isEmpty()) {
            renderItemLens(entity, stack, pose, buffers, burning ? LightTexture.FULL_BRIGHT : light, overlay);
        }
        if (burning) {
            renderBeam(entity, head, lens, x, z, state, pose, buffers);
        }
        pose.popPose();
        facing(HeatClient.ETCHER_WINDOW, state, facing).light(light).renderInto(pose, buffers.getBuffer(RenderType.translucent()));
    }

    /** Lenses from data packs have no model, their item is shown in both rings. */
    private static void renderItemLens(LaserEtcherBlockEntity entity, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            pose.translate(side == 0 ? 0.9f / 16 : 15.1f / 16, 8.5f / 16, 0.5f);
            pose.mulPose(Axis.YP.rotationDegrees(side == 0 ? 90 : -90));
            pose.scale(0.4f, 0.4f, 0.4f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, entity.getLevel(), 0);
            pose.popPose();
        }
    }

    private static void renderBeam(LaserEtcherBlockEntity entity, LaserHead head, LaserLens lens, float x, float z, BlockState state, PoseStack pose, MultiBufferSource buffers) {
        float flicker = 0.8f + 0.2f * GlowShapes.noise(entity.getBlockPos().hashCode(), Mth.floor(time(entity)));
        float bottom = head.height() - DISTANCE;
        float length = NOZZLE - bottom;
        float beamX = 8 + x;
        float beamZ = 8 + z;
        column(state, pose, buffers, RenderType.solid(), beamX, bottom, beamZ, 0.4f, length, lens.core, 1);
        column(state, pose, buffers, RenderType.translucent(), beamX, bottom, beamZ, 0.9f, length, lens.color, 0.55f);

        VertexConsumer halo = GlowShapes.halo(buffers);
        GlowShapes.beam(halo, true, pose, beamX, bottom, beamZ, beamX, NOZZLE, beamZ, 2, GlowShapes.color(lens.color, 0.2f * flicker));
        float surface = bottom + 0.06f;
        GlowShapes.spot(halo, true, pose, beamX, surface, beamZ, 1, 1, GlowShapes.color(WHITE, 1));
        GlowShapes.spot(halo, true, pose, beamX, surface, beamZ, 2, 2, GlowShapes.color(lens.core, 0.6f * flicker));
        GlowShapes.spot(halo, true, pose, beamX, surface, beamZ, 3.6f, 3.6f, GlowShapes.color(lens.color, 0.4f * flicker));
        GlowShapes.spot(halo, true, pose, beamX, surface, beamZ, 6, 6, GlowShapes.color(lens.color, 0.16f * flicker));
        for (int i = 0; i + 1 < head.trailLength(); i++) {
            float fade = 1 - i / (float) LaserHead.TRAIL;
            GlowShapes.beam(halo, true, pose, 8 + head.trailX(i), surface - 0.04f, 8 + head.trailZ(i), 8 + head.trailX(i + 1), surface - 0.04f, 8 + head.trailZ(i + 1),
                0.35f, GlowShapes.color(lens.color, 0.8f * fade * fade));
        }
    }

    private static void column(BlockState state, PoseStack pose, MultiBufferSource buffers, RenderType type, float x, float y, float z, float width, float length, int rgb, float alpha) {
        partial(HeatClient.ETCHER_BEAM, state).translate((x - width / 2) / 16, y / 16, (z - width / 2) / 16).scale(width, length, width)
            .disableDiffuse().light(LightTexture.FULL_BRIGHT).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, Math.round(alpha * 255))
            .renderInto(pose, buffers.getBuffer(type));
    }

    @Override
    public boolean shouldRenderOffScreen(LaserEtcherBlockEntity entity) {
        return true;
    }
}

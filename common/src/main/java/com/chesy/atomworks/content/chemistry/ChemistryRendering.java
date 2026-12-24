package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.fluid.FluidKind;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** Helpers for the renderers of the chemistry machines. Coordinates are pixels of a model that looks north. */
final class ChemistryRendering {
    static final float PIXEL = 1 / 16f;
    private static final double DETAIL_RANGE = 32;
    private static final int LAMPS = 5;
    private static final int WORKING = 0x9CF25A;
    private static final int WAITING = 0xFFA531;
    private static final int READY = 0x3F8A2C;

    private ChemistryRendering() {
    }

    /** Turns the pose to the front of the block, after that everything is drawn like in the model. */
    static void turn(PoseStack pose, MachineBlockEntity entity) {
        Direction front = entity.getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        pose.translate(0.5f, 0, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(180 - front.toYRot()));
        pose.translate(-0.5f, 0, -0.5f);
    }

    /** Small things are left out when the camera is far away. */
    static boolean isNear(MachineBlockEntity entity) {
        return entity.isVirtual() || entity.getBlockPos().closerToCenterThan(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), DETAIL_RANGE);
    }

    /** Draws everything collected for a layer now. Things inside a fluid have to come before it and the glass has to come after it. */
    static void flush(MultiBufferSource buffers, RenderType... layers) {
        if (buffers instanceof MultiBufferSource.BufferSource source) {
            for (RenderType layer : layers) {
                source.endBatch(layer);
            }
        }
    }

    static void flushItems(MultiBufferSource buffers) {
        flush(buffers, Sheets.solidBlockSheet(), Sheets.cutoutBlockSheet(), Sheets.translucentCullBlockSheet());
    }

    /** One upright item that looks to the front, or a flat one. The size is in pixels. */
    static void item(ItemRenderer renderer, MachineBlockEntity entity, ItemStack stack, float x, float y, float z, float size, float turn, boolean flat, PoseStack pose, MultiBufferSource buffers, int light) {
        if (stack.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(x * PIXEL, y * PIXEL, z * PIXEL);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        if (flat) {
            pose.mulPose(Axis.XP.rotationDegrees(90));
        }
        float scale = size * PIXEL;
        pose.scale(scale, scale, scale);
        renderer.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, entity.getLevel(), 0);
        pose.popPose();
    }

    /**
     * Row of five status lamps. Green lamps count the progress, an orange one blinks while the machine waits for something.
     * The model is the first lamp, the others follow in the given direction.
     */
    static void lamps(MachineBlockEntity entity, PartialModel lamp, float stepX, float stepY, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        if (entity.getSpeed() == 0) {
            return;
        }
        int lit = 1;
        int color = READY;
        if (entity.isRunning()) {
            lit = Math.min(LAMPS, 1 + (int) (entity.progressFraction(partialTicks) * LAMPS));
            color = WORKING;
        } else if (!entity.waitReasons().isEmpty()) {
            if (AnimationTickHolder.getTicks(entity.getLevel()) % 20 >= 12) {
                return;
            }
            color = WAITING;
        }
        for (int i = 0; i < lit; i++) {
            CachedBuffers.partial(lamp, entity.getBlockState())
                .translate(i * stepX * PIXEL, i * stepY * PIXEL, 0)
                .color(color)
                .disableDiffuse()
                .light(LightTexture.FULL_BRIGHT)
                .renderInto(pose, buffers.getBuffer(RenderType.solid()));
        }
    }

    /** Raises the block light, so that a working machine is easy to see in the dark. */
    static int glow(int light, float blockLight) {
        return LightTexture.pack(Math.max(LightTexture.block(light), Math.round(Mth.clamp(blockLight, 0, 15))), LightTexture.sky(light));
    }

    /** Alpha that keeps things inside a fluid visible. Molten fluids, metals and slurries have opaque textures and need less. */
    static float clearness(Fluid fluid) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        return definition != null && (definition.kind() == FluidKind.MOLTEN || definition.kind() == FluidKind.METAL || definition.kind() == FluidKind.SLURRY) ? 0.64f : 0.8f;
    }

    /** Mixes two RGB colours. */
    static int mix(int from, int to, float share) {
        int r = Math.round(Mth.lerp(share, from >> 16 & 255, to >> 16 & 255));
        int g = Math.round(Mth.lerp(share, from >> 8 & 255, to >> 8 & 255));
        int b = Math.round(Mth.lerp(share, from & 255, to & 255));
        return r << 16 | g << 8 | b;
    }
}

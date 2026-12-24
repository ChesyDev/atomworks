package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.chesy.atomworks.storage.MachineInventory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class ArcFurnaceRenderer extends GlowingMachineRenderer<ArcFurnaceBlockEntity> {
    private static final float TRAVEL = 3.75f;
    private static final float TIP = 17.5f;
    private static final float FLOOR = 5.6f;
    private static final float FULL = 8.9f;
    private static final float LINING = 4.47f;
    private static final int SPOUT_SIDE = 6;
    private static final int ARCS = 2;
    private static final int JOINTS = 6;
    private static final int ARC_WHITE = 0xF4FAFF;
    private static final int ARC_BLUE = 0x7FB2FF;
    private static final int ARC_DEEP = 0x3C64FF;
    private static final double ARC_RANGE = 48;
    private static final double HALO_RANGE = 24;

    public ArcFurnaceRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderParts(ArcFurnaceBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        Direction facing = state.getValue(HorizontalMachineBlock.HORIZONTAL_FACING);
        float time = time(entity);
        float heat = entity.heat(partialTicks);
        float lowered = entity.lowered(partialTicks);
        boolean arcing = entity.isRunning() && lowered > 0.7f;
        float drop = -lowered * TRAVEL;
        int step = Mth.floor(time / 2);
        int seed = entity.getBlockPos().hashCode();

        draw(facing(HeatClient.ARC_YOKE, state, facing).translate(0, drop / 16, 0), pose, buffers, RenderType.solid(), light);
        for (int i = 0; i < ArcFurnaceBlockEntity.ELECTRODES.length; i++) {
            draw(electrode(HeatClient.ARC_ELECTRODE, state, facing, i, drop + (arcing ? wobble(time, seed + i) : 0)), pose, buffers, RenderType.solid(), light);
        }
        float melt = entity.melt(partialTicks);
        float surface = Mth.lerp(melt, FLOOR, FULL);
        float glow = heat * (0.45f + 0.55f * entity.progressFraction(partialTicks));
        if (melt > 0.01f) {
            facing(HeatClient.ARC_MELT, state, facing).translate(0, surface / 16, 0).disableDiffuse().light(LightTexture.FULL_BRIGHT).color(meltColor(glow))
                .renderInto(pose, buffers.getBuffer(RenderType.solid()));
        }
        if (heat > 0.02f) {
            int green = Math.round(255 * Mth.clampedLerp(0.4f, 1, heat * 1.4f));
            int blue = Math.round(255 * Mth.clampedLerp(0.2f, 1, heat * 1.2f));
            for (int i = 0; i < ArcFurnaceBlockEntity.ELECTRODES.length; i++) {
                electrode(HeatClient.ARC_TIP, state, facing, i, drop + (arcing ? wobble(time, seed + i) : 0)).disableDiffuse().light(LightTexture.FULL_BRIGHT)
                    .color(255, green, blue, Math.round(255 * heat)).renderInto(pose, buffers.getBuffer(RenderType.translucent()));
            }
        }

        MachinePose.turn(pose, facing);
        if (melt < 0.9f) {
            renderCharge(entity, pose, buffers, light, overlay, seed);
        }
        renderResults(entity, pose, buffers, light, overlay);
        if (glow > 0.02f && melt > 0.01f) {
            float flicker = 0.85f + 0.15f * GlowShapes.noise(seed, step);
            lightLining(pose, GlowShapes.halo(buffers), surface, glow * flicker);
        }
        double distance = distance(entity);
        if (arcing && distance < ARC_RANGE) {
            renderArcs(pose, buffers, seed, step, time, drop, surface, distance < HALO_RANGE);
        }
        FluidBoxes.tank(entity.tanks().get(0), 0.45f / 16, 14 / 16f, 4.2f / 16, 1.55f / 16, 19 / 16f, 5.3f / 16, pose, buffers, light);
        pose.popPose();
        facing(HeatClient.ARC_WINDOW, state, facing).light(light).renderInto(pose, buffers.getBuffer(RenderType.translucent()));
    }

    private static SuperByteBuffer electrode(PartialModel model, BlockState state, Direction facing, int index, float y) {
        float[] place = ArcFurnaceBlockEntity.ELECTRODES[index];
        return facing(model, state, facing).translate(place[0] / 16, y / 16, place[1] / 16);
    }

    /** The control moves every electrode up and down all the time to keep its arc alive. */
    private static float wobble(float time, int seed) {
        return Mth.sin(time * 0.21f + seed % 17) * 0.22f + Mth.sin(time * 0.57f + seed % 11) * 0.12f;
    }

    /** From dark red over orange to nearly white. */
    static int meltColor(float glow) {
        return FastColor.ARGB32.color(255, Math.round(255 * Mth.clampedLerp(0.55f, 1, glow * 1.8f)), Math.round(255 * Mth.clampedLerp(0.28f, 1, glow * 1.1f)), Math.round(255 * Mth.clampedLerp(0.2f, 1, glow)));
    }

    /** Ingredients on the floor of the crucible, the melt rises over them. */
    private static void renderCharge(ArcFurnaceBlockEntity entity, PoseStack pose, MultiBufferSource buffers, int light, int overlay, int seed) {
        int[] slots = entity.inventory().slots(MachineInventory.Role.INPUT);
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = entity.inventory().getItem(slots[i]);
            if (stack.isEmpty()) {
                continue;
            }
            float angle = i * 90 + 45 + GlowShapes.jitter(seed, i) * 25;
            pose.pushPose();
            pose.translate(0.5f, (FLOOR + 0.5f + i * 0.35f) / 16, 0.5f);
            pose.mulPose(Axis.YP.rotationDegrees(angle));
            pose.translate(1.9f / 16, 0, 0);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(0.34f, 0.34f, 0.34f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, entity.getLevel(), 0);
            pose.popPose();
        }
    }

    /** Finished pieces stand in the tray below the spout. */
    private static void renderResults(ArcFurnaceBlockEntity entity, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int[] slots = entity.inventory().slots(MachineInventory.Role.OUTPUT);
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = entity.inventory().getItem(slots[i]);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate((10.5f - i * 5) / 16, 5.4f / 16, 1.25f / 16);
            pose.scale(0.3f, 0.3f, 0.3f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, entity.getLevel(), 0);
            pose.popPose();
        }
    }

    /** Orange light on the bricks above the melt, one step per pixel. */
    private static void lightLining(PoseStack pose, VertexConsumer halo, float surface, float strength) {
        for (int row = 0; row < 3; row++) {
            int color = GlowShapes.color(0xFF7A1E, strength * (0.5f - row * 0.17f));
            for (int side = 0; side < 8; side++) {
                float top = side == SPOUT_SIDE ? 9.35f : 12;
                float low = surface + row;
                if (low < top) {
                    GlowShapes.facet(halo, pose, side, LINING, low, Math.min(top, low + 1), color, true);
                }
            }
        }
    }

    /** Jagged lines from the side of an electrode over a bow down into the melt. They jump to a new place every two ticks. */
    private static void renderArcs(PoseStack pose, MultiBufferSource buffers, int seed, int step, float time, float drop, float surface, boolean halos) {
        float[] points = new float[(JOINTS + 1) * 3];
        for (int pass = 0; pass < (halos ? 2 : 1); pass++) {
            VertexConsumer buffer = pass == 0 ? GlowShapes.core(buffers) : GlowShapes.halo(buffers);
            for (int electrode = 0; electrode < ArcFurnaceBlockEntity.ELECTRODES.length; electrode++) {
                float x = 8 + ArcFurnaceBlockEntity.ELECTRODES[electrode][0];
                float z = 8 + ArcFurnaceBlockEntity.ELECTRODES[electrode][1];
                float y = TIP + drop + wobble(time, seed + electrode);
                for (int arc = 0; arc < ARCS; arc++) {
                    int salt = seed + electrode * 7919 + arc * 104729;
                    if (GlowShapes.noise(salt, step) < 0.2f) {
                        continue;
                    }
                    path(points, x, y, z, surface, salt, step);
                    float power = 0.7f + 0.3f * GlowShapes.noise(salt + 1, step);
                    for (int i = 0; i < JOINTS; i++) {
                        int p = i * 3;
                        if (pass == 0) {
                            segment(buffer, false, pose, points, p, 0.3f, GlowShapes.color(ARC_WHITE, power));
                        } else {
                            segment(buffer, true, pose, points, p, 0.85f, GlowShapes.color(ARC_BLUE, 0.5f * power));
                            segment(buffer, true, pose, points, p, 1.8f, GlowShapes.color(ARC_DEEP, 0.2f * power));
                        }
                    }
                }
                if (pass == 1) {
                    GlowShapes.spot(buffer, true, pose, x, surface + 0.05f, z, 4, 4, GlowShapes.color(0xBFD8FF, 0.25f + 0.25f * GlowShapes.noise(seed + electrode, step)));
                }
            }
        }
    }

    private static void segment(VertexConsumer buffer, boolean halo, PoseStack pose, float[] points, int p, float width, int color) {
        GlowShapes.beam(buffer, halo, pose, points[p], points[p + 1], points[p + 2], points[p + 3], points[p + 4], points[p + 5], width, color);
    }

    private static void path(float[] points, float x, float y, float z, float surface, int salt, int step) {
        float turn = GlowShapes.noise(salt + 2, step) * Mth.TWO_PI;
        float dx = Mth.cos(turn);
        float dz = Mth.sin(turn);
        float endX = x + dx * 2.4f;
        float endZ = z + dz * 2.4f;
        float far = Mth.sqrt((endX - 8) * (endX - 8) + (endZ - 8) * (endZ - 8));
        if (far > 4) {
            endX = 8 + (endX - 8) * 4 / far;
            endZ = 8 + (endZ - 8) * 4 / far;
        }
        float startY = y + GlowShapes.noise(salt + 3, step) * 0.8f;
        float bowY = y - 0.4f + GlowShapes.jitter(salt + 4, step);
        for (int i = 0; i <= JOINTS; i++) {
            float t = i / (float) JOINTS;
            float a = (1 - t) * (1 - t);
            float b = 2 * t * (1 - t);
            float c = t * t;
            float shake = i == 0 || i == JOINTS ? 0 : 0.6f;
            points[i * 3] = a * (x + dx * 1.2f) + b * (x + dx * 3) + c * endX + GlowShapes.jitter(salt + 5 + i * 3, step) * shake;
            points[i * 3 + 1] = a * startY + b * bowY + c * surface + GlowShapes.jitter(salt + 6 + i * 3, step) * shake * 0.5f;
            points[i * 3 + 2] = a * (z + dz * 1.2f) + b * (z + dz * 3) + c * endZ + GlowShapes.jitter(salt + 7 + i * 3, step) * shake;
        }
    }
}

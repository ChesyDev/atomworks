package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.chesy.atomworks.registry.ModItems;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.IdentityHashMap;
import java.util.Map;

public class CrystalPullerRenderer extends GlowingMachineRenderer<CrystalPullerBlockEntity> {
    private static final float TRAVEL = 10.1f;
    private static final float SEED = 23.75f;
    private static final float ROD_TOP = 27;
    private static final float ROD_BOTTOM = 25.4f;
    private static final float SURFACE = 13.5f;
    private static final int GLOWING_ROWS = 3;
    private static final int DEFAULT_TINT = 0xDDE4F0;
    private static final Map<Item, Integer> TINTS = new IdentityHashMap<>();

    public CrystalPullerRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    static void initTints() {
        TINTS.put(ModItems.get("silicon_boule"), 0x9EADCC);
        TINTS.put(ModItems.get("gallium_arsenide_boule"), 0xC7B3D6);
        TINTS.put(ModItems.get("ruby_boule"), 0xFF334D);
        TINTS.put(ModItems.get("garnet_boule"), 0xB86BED);
    }

    @Override
    protected void renderParts(CrystalPullerBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        Direction facing = state.getValue(HorizontalMachineBlock.HORIZONTAL_FACING);
        float heat = entity.heat(partialTicks);
        float turn = Mth.DEG_TO_RAD * (entity.turn(partialTicks) % 360);
        float offset = (entity.lift(partialTicks) - 1) * TRAVEL;
        int tint = TINTS.getOrDefault(entity.crystal(), DEFAULT_TINT);

        draw(turned(HeatClient.PULLER_GEAR, state, turn), pose, buffers, RenderType.solid(), light);
        draw(turned(HeatClient.PULLER_CHUCK, state, turn).translate(0, offset / 16, 0), pose, buffers, RenderType.solid(), light);
        draw(turned(HeatClient.PULLER_ROD, state, turn).translate(0, (ROD_BOTTOM + offset) / 16, 0).scale(1, ROD_TOP - ROD_BOTTOM - offset, 1), pose, buffers, RenderType.solid(), light);
        if (entity.holdsCrystal()) {
            draw(turned(HeatClient.PULLER_BOULE, state, turn).translate(0, offset / 16, 0).color(0xFF000000 | tint), pose, buffers, RenderType.solid(), light);
        }
        facing(HeatClient.PULLER_COILS, state, facing).light(heated(light, heat)).color(coilColor(heat)).renderInto(pose, buffers.getBuffer(RenderType.solid()));
        if (entity.molten()) {
            facing(HeatClient.PULLER_MELT, state, facing).translate(0, SURFACE / 16, 0).light(heated(light, 0.4f + heat)).color(ArcFurnaceRenderer.meltColor(heat * 0.85f))
                .renderInto(pose, buffers.getBuffer(RenderType.solid()));
        }

        MachinePose.turn(pose, facing);
        if (!entity.molten()) {
            renderCharge(entity, pose, buffers, light, overlay);
        }
        if (heat > 0.02f) {
            VertexConsumer halo = GlowShapes.halo(buffers);
            GlowShapes.panel(halo, true, pose, 5, 4.75f, 11, 10.25f, 4.05f, GlowShapes.color(0xFF6A1A, 0.55f * heat));
            if (entity.molten() && entity.holdsCrystal()) {
                lightCrystal(pose, halo, SEED + offset, heat);
            }
        }
        renderGas(entity, pose, buffers, light);
        pose.popPose();
        facing(HeatClient.PULLER_WINDOW, state, facing).light(light).renderInto(pose, buffers.getBuffer(RenderType.translucent()));
    }

    private static SuperByteBuffer turned(PartialModel model, BlockState state, float turn) {
        return partial(model, state).rotateCentered(turn, Direction.UP);
    }

    private static int heated(int light, float heat) {
        return LightTexture.pack(Math.max(LightTexture.block(light), Math.min(15, Math.round(heat * 15))), LightTexture.sky(light));
    }

    private static int coilColor(float heat) {
        return FastColor.ARGB32.color(255, Math.round(255 * Mth.lerp(heat, 0.42f, 1)), Math.round(255 * Mth.lerp(heat * heat, 0.33f, 1)), Math.round(255 * Mth.lerp(heat * heat, 0.38f, 1)));
    }

    /** The crystal is still red hot where it leaves the melt. */
    private static void lightCrystal(PoseStack pose, VertexConsumer halo, float seed, float heat) {
        for (int row = 0; row < GLOWING_ROWS; row++) {
            float low = SURFACE + row;
            float radius = radius(seed - low - 0.5f);
            if (radius == 0) {
                return;
            }
            int color = GlowShapes.color(0xFF6A1A, heat * (0.75f - row * 0.28f));
            for (int side = 0; side < 8; side++) {
                GlowShapes.facet(halo, pose, side, radius + 0.12f, low, Math.min(seed, low + 1), color, false);
            }
        }
    }

    /** Shape of the crystal model below its seed: neck, shoulder and body. */
    private static float radius(float depth) {
        return depth < 0 ? 0 : depth < 0.75f ? 0.75f : depth < 1.25f ? 1.25f : depth < 1.75f ? 1.7f : depth < 2.25f ? 2.1f : depth < 8.75f ? 2.5f : 1.75f;
    }

    private static void renderCharge(CrystalPullerBlockEntity entity, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int[] slots = entity.inventory().slots(MachineInventory.Role.INPUT);
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = entity.inventory().getItem(slots[i]);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5f, (13 + i * 0.4f) / 16, 0.5f);
            pose.mulPose(Axis.YP.rotationDegrees(i * 120 + 20));
            pose.translate(0.8f / 16, 0, 0);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(0.27f, 0.27f, 0.27f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, entity.getLevel(), 0);
            pose.popPose();
        }
    }

    private static void renderGas(CrystalPullerBlockEntity entity, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(2.2f / 16, 0, 3.1f / 16);
        pose.mulPose(Axis.YP.rotationDegrees(45));
        FluidBoxes.tank(entity.tanks().get(0), -0.65f / 16, 4 / 16f, -0.65f / 16, 0.65f / 16, 10.5f / 16, 0.65f / 16, pose, buffers, light);
        pose.popPose();
    }
}

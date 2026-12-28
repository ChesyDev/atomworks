package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.fluid.FluidKind;
import com.chesy.atomworks.platform.ClientServices;
import com.chesy.atomworks.storage.MachineInventory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.render.RenderTypes;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public class ChemicalReactorRenderer extends MachineRenderer<ChemicalReactorBlockEntity> {
    private static final float PIXEL = ChemistryRendering.PIXEL;
    /** Visible range behind the sight glass. */
    private static final float BOTTOM = 10;
    private static final float LOWEST_SURFACE = 11.2f;
    private static final float TOP = 21;
    private static final float FRONT = 2.7f;
    /** Half width of the opening at some heights, the corners are cut like those of the frame. */
    private static final float[][] OPENING = {{BOTTOM, 2.5f}, {12.1f, 4.6f}, {18.9f, 4.6f}, {TOP, 2.5f}};
    private static final float NEEDLE_X = 12.5f;
    private static final float NEEDLE_Y = 28.5f;
    private static final float NEEDLE_RANGE = 240;
    private static final int RED_HEAT = 0xFF6A1E;
    private static final int BLUE_HEAT = 0x4FA0FF;

    private final ItemRenderer items;

    public ChemicalReactorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    protected void renderParts(ChemicalReactorBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        float angle = entity.agitatorAngle(partialTicks);
        pose.pushPose();
        ChemistryRendering.turn(pose, entity);
        draw(partial(ChemistryClient.REACTOR_AGITATOR, state).rotateCentered((float) Math.toRadians(angle), Direction.UP), pose, buffers, RenderType.solid(), light);
        needle(entity, partialTicks, state, pose, buffers, light);
        ChemistryRendering.lamps(entity, ChemistryClient.REACTOR_LAMP, 0, 1, partialTicks, pose, buffers);
        heat(entity, partialTicks, state, pose, buffers);
        float surface = Mth.lerp(entity.liquidLevel(partialTicks), LOWEST_SURFACE, TOP);
        if (ChemistryRendering.isNear(entity)) {
            items(entity, angle, entity.liquids().main() == Fluids.EMPTY ? LOWEST_SURFACE : surface, pose, buffers, light);
        }
        contents(entity, surface, partialTicks, pose, buffers, light);
        ChemistryRendering.flush(buffers, RenderType.translucentMovingBlock());
        draw(partial(ChemistryClient.REACTOR_GLASS, state), pose, buffers, RenderType.translucentMovingBlock(), light);
        pose.popPose();
    }

    private static void needle(ChemicalReactorBlockEntity entity, float partialTicks, BlockState state, PoseStack pose, MultiBufferSource buffers, int light) {
        float tremble = entity.isRunning() ? 2.5f * Mth.sin(time(entity) * 0.9f) : 0;
        float turn = (entity.pressure(partialTicks) - 0.5f) * NEEDLE_RANGE + tremble;
        SuperByteBuffer needle = partial(ChemistryClient.REACTOR_NEEDLE, state);
        needle.translate(NEEDLE_X * PIXEL, NEEDLE_Y * PIXEL, 0).rotateZDegrees(turn).translate(-NEEDLE_X * PIXEL, -NEEDLE_Y * PIXEL, 0);
        draw(needle, pose, buffers, RenderType.solid(), light);
    }

    /** The copper bottom glows over a burning Blaze Burner. */
    private static void heat(ChemicalReactorBlockEntity entity, float partialTicks, BlockState state, PoseStack pose, MultiBufferSource buffers) {
        float strength = entity.glow(partialTicks);
        if (strength < 0.02f) {
            return;
        }
        float flicker = 0.75f + 0.1f * Mth.sin(time(entity) * 0.27f) + 0.05f * Mth.sin(time(entity) * 0.71f);
        int color = ChemistryRendering.mix(0, entity.superheated() ? BLUE_HEAT : RED_HEAT, strength * flicker);
        SuperByteBuffer glow = partial(ChemistryClient.REACTOR_HEAT, state);
        glow.color(color).disableDiffuse().light(LightTexture.FULL_BRIGHT).renderInto(pose, buffers.getBuffer(RenderTypes.additive()));
    }

    /** Ingredients circle around the agitator, products wait behind the glass, the catalyst hangs above. */
    private void items(ChemicalReactorBlockEntity entity, float angle, float surface, PoseStack pose, MultiBufferSource buffers, int light) {
        MachineInventory inventory = entity.inventory();
        if (inventory.isEmpty()) {
            return;
        }
        int place = 0;
        for (int slot : inventory.slots(MachineInventory.Role.INPUT)) {
            float around = (float) Math.toRadians(angle * 0.35f + place * 120 + 20);
            float y = Mth.clamp(surface - 0.9f - place * 1.4f, LOWEST_SURFACE, TOP - 2) + 0.25f * Mth.sin(time(entity) * 0.09f + place * 2);
            ChemistryRendering.item(items, entity, inventory.getItem(slot), 8 + 3.4f * Mth.sin(around), y, 8 + 3.4f * Mth.cos(around), 4, (float) Math.toDegrees(around), false, pose, buffers, light);
            place++;
        }
        place = 0;
        for (int slot : inventory.slots(MachineInventory.Role.OUTPUT)) {
            ChemistryRendering.item(items, entity, inventory.getItem(slot), place == 0 ? 9.9f : 6.1f, 12.4f, 3.7f, 3.4f, 0, false, pose, buffers, light);
            place++;
        }
        for (int slot : inventory.slots(MachineInventory.Role.CATALYST)) {
            ChemistryRendering.item(items, entity, inventory.getItem(slot), 8, 19.1f, 3.4f, 2.6f, 0, false, pose, buffers, light);
        }
        ChemistryRendering.flushItems(buffers);
    }

    private static void contents(ChemicalReactorBlockEntity entity, float surface, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        Mixture liquids = entity.liquids();
        Mixture gases = entity.gases();
        boolean wet = liquids.main() != Fluids.EMPTY;
        if (wet) {
            float alpha = ChemistryRendering.clearness(liquids.main());
            surface(liquids.main(), argb(liquids.color(), Math.min(1, alpha * 1.15f), 1), surface, pose, buffers, glowing(liquids.main(), light));
            front(liquids.main(), argb(liquids.color(), alpha, 0.88f), BOTTOM, surface, pose, buffers, glowing(liquids.main(), light));
        }
        if (gases.main() != Fluids.EMPTY) {
            float density = 0.14f + 0.4f * Math.min(1, gases.amount(partialTicks) / 6000);
            front(gases.main(), argb(gases.color(), density, 0.95f), wet ? surface : BOTTOM, TOP, pose, buffers, light);
        }
    }

    private static int glowing(Fluid fluid, int light) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        return definition != null && (definition.kind() == FluidKind.MOLTEN || definition.radioactive()) ? LightTexture.FULL_BRIGHT : light;
    }

    private static int argb(int color, float alpha, float shade) {
        return Math.round(alpha * 255) << 24 | ChemistryRendering.mix(0, color, shade);
    }

    /** Front face behind the glass between two heights. */
    private static void front(Fluid fluid, int color, float from, float to, PoseStack pose, MultiBufferSource buffers, int light) {
        TextureAtlasSprite sprite = ClientServices.CLIENT.fluidSprite(fluid, false);
        VertexConsumer consumer = buffers.getBuffer(RenderType.translucentMovingBlock());
        for (int i = 0; i + 1 < OPENING.length; i++) {
            float low = Math.max(from, OPENING[i][0]);
            float high = Math.min(to, OPENING[i + 1][0]);
            if (high <= low) {
                continue;
            }
            float wideLow = halfWidth(i, low);
            float wideHigh = halfWidth(i, high);
            vertex(consumer, pose, sprite, 8 + wideHigh, high, FRONT, 8 - wideHigh, TOP - high, Direction.NORTH, color, light);
            vertex(consumer, pose, sprite, 8 + wideLow, low, FRONT, 8 - wideLow, TOP - low, Direction.NORTH, color, light);
            vertex(consumer, pose, sprite, 8 - wideLow, low, FRONT, 8 + wideLow, TOP - low, Direction.NORTH, color, light);
            vertex(consumer, pose, sprite, 8 - wideHigh, high, FRONT, 8 + wideHigh, TOP - high, Direction.NORTH, color, light);
        }
    }

    private static float halfWidth(int part, float y) {
        float[] low = OPENING[part];
        float[] high = OPENING[part + 1];
        return Mth.lerp((y - low[0]) / (high[0] - low[0]), low[1], high[1]);
    }

    /** Top of the liquid, from the glass to the back wall of the round vessel. */
    private static void surface(Fluid fluid, int color, float y, PoseStack pose, MultiBufferSource buffers, int light) {
        TextureAtlasSprite sprite = ClientServices.CLIENT.fluidSprite(fluid, false);
        VertexConsumer consumer = buffers.getBuffer(RenderType.translucentMovingBlock());
        float neck = 2.5f;
        for (int i = 0; i + 1 < OPENING.length; i++) {
            if (y >= OPENING[i][0] && y <= OPENING[i + 1][0]) {
                neck = halfWidth(i, y);
            }
        }
        slab(consumer, pose, sprite, y, FRONT, neck, 5.4f, neck, color, light);
        slab(consumer, pose, sprite, y, 5.4f, 5.3f, 10.2f, 5.3f, color, light);
        slab(consumer, pose, sprite, y, 10.2f, 5.3f, 13.3f, 2.2f, color, light);
    }

    private static void slab(VertexConsumer consumer, PoseStack pose, TextureAtlasSprite sprite, float y, float z0, float half0, float z1, float half1, int color, int light) {
        vertex(consumer, pose, sprite, 8 - half0, y, z0, 8 - half0, z0, Direction.UP, color, light);
        vertex(consumer, pose, sprite, 8 - half1, y, z1, 8 - half1, z1, Direction.UP, color, light);
        vertex(consumer, pose, sprite, 8 + half1, y, z1, 8 + half1, z1, Direction.UP, color, light);
        vertex(consumer, pose, sprite, 8 + half0, y, z0, 8 + half0, z0, Direction.UP, color, light);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, TextureAtlasSprite sprite, float x, float y, float z, float u, float v, Direction normal, int color, int light) {
        consumer.vertex(pose.last().pose(), x * PIXEL, y * PIXEL, z * PIXEL)
            .color(color)
            .uv(sprite.getU(u * PIXEL), sprite.getV(v * PIXEL))
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(light)
            .normal(pose.last().normal(), normal.getStepX(), normal.getStepY(), normal.getStepZ()).endVertex();
    }
}

package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.chesy.atomworks.client.render.MachineRenderer;
import com.chesy.atomworks.content.chemistry.ElectrolyzerBlockEntity.Port;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.storage.MachineInventory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.render.RenderTypes;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public class ElectrolyzerRenderer extends MachineRenderer<ElectrolyzerBlockEntity> {
    private static final float PIXEL = ChemistryRendering.PIXEL;
    private static final float BOTTOM = 4.05f;
    private static final float TOP = 11.8f;
    private static final float TUBE_BOTTOM = 4.75f;
    private static final float TUBE_TOP = 11.25f;
    private static final float CATHODE_X = 11;
    private static final float ANODE_X = 5;
    private static final int GAS_BUBBLES = 10;
    private static final int FEW_BUBBLES = 3;
    private static final int PALE = 0xE8F4FA;

    private final ItemRenderer items;

    public ElectrolyzerRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    protected void renderShaft(ElectrolyzerBlockEntity entity, PoseStack pose, MultiBufferSource buffers, int light) {
        BlockState state = entity.getBlockState();
        Direction back = state.getValue(ElectrolyzerBlock.HORIZONTAL_FACING).getOpposite();
        SuperByteBuffer rotor = CachedBuffers.partialFacing(ChemistryClient.ELECTROLYZER_ROTOR, state, back);
        kineticRotationTransform(rotor, entity, back.getAxis(), getAngleForBe(entity, entity.getBlockPos(), back.getAxis()), light)
            .renderInto(pose, buffers.getBuffer(RenderType.solid()));
    }

    @Override
    protected void renderParts(ElectrolyzerBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        float activity = entity.activity(partialTicks);
        Fluid fluid = entity.tanks().get(0).fluid();
        boolean filled = fluid != Fluids.EMPTY;
        float surface = Mth.lerp(ChemicalFluid.isGas(fluid) ? 1 : Math.max(0.05f, entity.shownLevel(0, partialTicks)), BOTTOM, TOP);
        int inside = ChemistryRendering.glow(light, activity * (11 + Mth.sin(time(entity) * 0.21f)));
        pose.pushPose();
        ChemistryRendering.turn(pose, entity);
        ChemistryRendering.lamps(entity, ChemistryClient.ELECTROLYZER_LAMP, -1, 0, partialTicks, pose, buffers);
        if (ChemistryRendering.isNear(entity)) {
            if (activity > 0.01f && filled) {
                bubbles(entity, Port.CATHODE, CATHODE_X, surface, activity, partialTicks, pose, buffers, inside);
                bubbles(entity, Port.ANODE, ANODE_X, surface, activity, partialTicks, pose, buffers, inside);
            }
            items(entity, activity, pose, buffers, inside);
        }
        if (activity > 0.01f) {
            charge(entity, Port.CATHODE, ChemistryClient.CATHODE_GLOW, activity, state, pose, buffers);
            charge(entity, Port.ANODE, ChemistryClient.ANODE_GLOW, activity, state, pose, buffers);
        }
        if (filled) {
            boolean gas = ChemicalFluid.isGas(fluid);
            box(fluid, 2.55f, BOTTOM, 1.85f, 13.45f, surface, 9.95f, gas ? 0.2f + 0.5f * entity.shownLevel(0, partialTicks) : ChemistryRendering.clearness(fluid), pose, buffers, inside);
        }
        tube(entity, 1, 13.25f, partialTicks, pose, buffers, light);
        tube(entity, 2, 1.25f, partialTicks, pose, buffers, light);
        ChemistryRendering.flush(buffers, RenderType.translucentMovingBlock());
        draw(partial(ChemistryClient.ELECTROLYZER_GLASS, state), pose, buffers, RenderType.translucentMovingBlock(), light);
        pose.popPose();
    }

    private static void box(Fluid fluid, float x0, float y0, float z0, float x1, float y1, float z1, float alpha, PoseStack pose, MultiBufferSource buffers, int light) {
        FluidBoxes.box(fluid, x0 * PIXEL, y0 * PIXEL, z0 * PIXEL, x1 * PIXEL, y1 * PIXEL, z1 * PIXEL, alpha, pose, buffers, light);
    }

    /** The front corner posts are glass tubes that show how full the product tanks are. */
    private static void tube(ElectrolyzerBlockEntity entity, int tank, float x, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        Fluid fluid = entity.tanks().get(tank).fluid();
        if (fluid == Fluids.EMPTY) {
            return;
        }
        float level = Math.max(0.06f, entity.shownLevel(tank, partialTicks));
        box(fluid, x, TUBE_BOTTOM, 1.25f, x + 1.5f, Mth.lerp(level, TUBE_BOTTOM, TUBE_TOP), 2.75f, 1, pose, buffers, light);
    }

    /** Bubbles rise in front of an electrode and grow on the way. An electrode that only makes a solid has a few pale ones. */
    private static void bubbles(ElectrolyzerBlockEntity entity, Port port, float center, float surface, float activity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        Fluid product = entity.product(port);
        int color = product == Fluids.EMPTY ? PALE : ChemistryRendering.mix(Mixture.color(product), PALE, 0.5f);
        float clock = entity.bubbleTime(partialTicks);
        int count = product == Fluids.EMPTY ? FEW_BUBBLES : GAS_BUBBLES;
        for (int i = 0; i < count; i++) {
            float seed = i * 0.618f + port.ordinal() * 0.37f;
            float rise = Mth.frac(clock * (0.016f + 0.009f * Mth.frac(seed * 5.3f)) + seed);
            float size = (0.55f + 0.5f * Mth.frac(seed * 7.1f)) * (0.5f + 0.5f * rise) * Math.min(1, rise * 8) * Math.min(1, (1 - rise) * 12) * activity;
            if (size < 0.05f) {
                continue;
            }
            float x = center + (Mth.frac(seed * 3.7f) - 0.5f) * 4.6f + Mth.sin(clock * 0.13f + i) * 0.3f;
            float y = Mth.lerp(rise, BOTTOM + 0.4f, surface - 0.2f);
            float z = i % 3 == 0 ? 6.4f : 2.1f + 0.9f * Mth.frac(seed * 2.3f);
            SuperByteBuffer bubble = partial(ChemistryClient.BUBBLE, entity.getBlockState());
            bubble.translate((x - size / 2) * PIXEL, (y - size) * PIXEL, z * PIXEL).scale(size);
            bubble.color(color).disableDiffuse().light(light).renderInto(pose, buffers.getBuffer(RenderType.solid()));
        }
    }

    /** The input dissolves in front of the anode, the first solid product grows on the cathode. */
    private void items(ElectrolyzerBlockEntity entity, float activity, PoseStack pose, MultiBufferSource buffers, int light) {
        MachineInventory inventory = entity.inventory();
        if (inventory.isEmpty()) {
            return;
        }
        float bob = activity * 0.2f * Mth.sin(time(entity) * 0.08f);
        ChemistryRendering.item(items, entity, inventory.getItem(0), ANODE_X, 6.3f + bob, 2.75f, 3.6f, 0, false, pose, buffers, light);
        ChemistryRendering.item(items, entity, inventory.getItem(1), CATHODE_X, 6.3f - bob, 2.75f, 3.6f, 0, false, pose, buffers, light);
        ChemistryRendering.item(items, entity, inventory.getItem(2), 8, 5.6f, 2.15f, 2.6f, 0, false, pose, buffers, light);
        ChemistryRendering.flushItems(buffers);
    }

    /** Shimmer on the electrodes in the colour of their product, weaker on the bright metal of the cathode. */
    private static void charge(ElectrolyzerBlockEntity entity, Port port, PartialModel model, float activity, BlockState state, PoseStack pose, MultiBufferSource buffers) {
        Fluid product = entity.product(port);
        float strength = activity * (port == Port.CATHODE ? 0.14f : 0.3f) * (1 + 0.35f * Mth.sin(time(entity) * 0.35f + port.ordinal() * 2));
        int color = ChemistryRendering.mix(0, product == Fluids.EMPTY ? PALE : Mixture.color(product), strength);
        SuperByteBuffer glow = partial(model, state);
        glow.color(color).disableDiffuse().light(LightTexture.FULL_BRIGHT).renderInto(pose, buffers.getBuffer(RenderTypes.additive()));
    }
}

package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Shared by the two tall furnaces. Their shaft ends in the dynamo at the back, a normal half shaft would reach into the melt. */
abstract class GlowingMachineRenderer<T extends GlowingMachineBlockEntity> extends MachineRenderer<T> {
    protected GlowingMachineRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderShaft(T entity, PoseStack pose, MultiBufferSource buffers, int light) {
        Direction side = entity.getBlockState().getValue(HorizontalMachineBlock.HORIZONTAL_FACING).getOpposite();
        KineticBlockEntityRenderer.kineticRotationTransform(CachedBuffers.partialFacing(HeatClient.SHAFT_STUB, entity.getBlockState(), side), entity, side.getAxis(),
            KineticBlockEntityRenderer.getAngleForBe(entity, entity.getBlockPos(), side.getAxis()), light).renderInto(pose, buffers.getBuffer(RenderType.solid()));
    }

    protected static double distance(GlowingMachineBlockEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        // Ponder scenes have their own level, there the camera of the player means nothing.
        return entity.getLevel() != minecraft.level ? 0 : minecraft.gameRenderer.getMainCamera().getPosition().distanceTo(Vec3.atCenterOf(entity.getBlockPos()));
    }

    @Override
    public boolean shouldRenderOffScreen(T entity) {
        return true;
    }
}

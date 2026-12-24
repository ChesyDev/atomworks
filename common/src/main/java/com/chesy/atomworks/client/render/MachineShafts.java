package com.chesy.atomworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/** Shafts of our machines, instanced through Flywheel. Call these from ClientEvents.SETUP. */
public final class MachineShafts {
    private MachineShafts() {
    }

    /** Half shaft towards every side the block accepts rotation from. Use it for machines with exactly one shaft side. */
    public static <T extends KineticBlockEntity> void half(Supplier<BlockEntityType<T>> type) {
        SimpleBlockEntityVisualizer.builder(type.get())
            .factory((context, entity, partialTick) -> new OrientedRotatingVisual<>(context, entity, partialTick, Direction.SOUTH, shaftSide(entity), Models.partial(AllPartialModels.SHAFT_HALF)))
            .skipVanillaRender(entity -> false)
            .apply();
    }

    /** Shaft through the whole block. */
    public static <T extends KineticBlockEntity> void full(Supplier<BlockEntityType<T>> type) {
        SimpleBlockEntityVisualizer.builder(type.get())
            .factory(SingleAxisRotatingVisual::shaft)
            .skipVanillaRender(entity -> false)
            .apply();
    }

    private static Direction shaftSide(KineticBlockEntity entity) {
        BlockState state = entity.getBlockState();
        for (Direction direction : Direction.values()) {
            if (((IRotate) state.getBlock()).hasShaftTowards(entity.getLevel(), entity.getBlockPos(), state, direction)) {
                return direction;
            }
        }
        return Direction.DOWN;
    }

    static void renderFallback(KineticBlockEntity entity, PoseStack pose, MultiBufferSource buffers, int light) {
        BlockState state = entity.getBlockState();
        Direction side = shaftSide(entity);
        SuperByteBuffer shaft = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, side);
        KineticBlockEntityRenderer.kineticRotationTransform(shaft, entity, side.getAxis(), KineticBlockEntityRenderer.getAngleForBe(entity, entity.getBlockPos(), side.getAxis()), light)
            .renderInto(pose, buffers.getBuffer(RenderType.solid()));
    }
}

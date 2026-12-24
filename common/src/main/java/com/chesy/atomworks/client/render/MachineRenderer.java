package com.chesy.atomworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Base for machine renderers. Create's shafts are drawn by the Flywheel visual when instancing is on, everything in renderParts is always
 * drawn here. Partial models are made for facing north and get turned to the facing of the block.
 */
public abstract class MachineRenderer<T extends KineticBlockEntity> extends KineticBlockEntityRenderer<T> {
    protected MachineRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(T entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!VisualizationManager.supportsVisualization(entity.getLevel())) {
            renderShaft(entity, pose, buffers, light);
        }
        renderParts(entity, partialTicks, pose, buffers, light, overlay);
    }

    /** Fallback without Flywheel, override it for machines without a shaft at the back. */
    protected void renderShaft(T entity, PoseStack pose, MultiBufferSource buffers, int light) {
        MachineShafts.renderFallback(entity, pose, buffers, light);
    }

    protected abstract void renderParts(T entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay);

    protected static SuperByteBuffer partial(PartialModel model, BlockState state) {
        return CachedBuffers.partial(model, state);
    }

    /** Partial turned to a horizontal facing, the model itself looks north. */
    protected static SuperByteBuffer facing(PartialModel model, BlockState state, Direction facing) {
        return CachedBuffers.partial(model, state).rotateCentered((float) Math.toRadians(180 - facing.toYRot()), Direction.UP);
    }

    protected static void draw(SuperByteBuffer buffer, PoseStack pose, MultiBufferSource buffers, RenderType type, int light) {
        buffer.light(light).renderInto(pose, buffers.getBuffer(type));
    }

    protected static float time(KineticBlockEntity entity) {
        return AnimationTickHolder.getRenderTime(entity.getLevel());
    }

    /** Angle in radians that follows the rotation speed of the machine. */
    protected static float angle(KineticBlockEntity entity, float factor) {
        return (float) Math.toRadians(time(entity) * entity.getSpeed() * 0.3f * factor % 360);
    }
}

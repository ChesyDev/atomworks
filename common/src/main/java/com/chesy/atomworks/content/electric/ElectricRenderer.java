package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

import java.util.function.Predicate;

/** Lights the lamp of a generator or motor while it works. */
public class ElectricRenderer<T extends KineticBlockEntity> extends MachineRenderer<T> {
    private final PartialModel lamp;
    private final int color;
    private final Predicate<T> working;

    public ElectricRenderer(BlockEntityRendererProvider.Context context, PartialModel lamp, int color, Predicate<T> working) {
        super(context);
        this.lamp = lamp;
        this.color = color;
        this.working = working;
    }

    @Override
    protected void renderParts(T entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (working.test(entity)) {
            Direction facing = entity.getBlockState().getValue(ElectricBlock.FACING);
            SuperByteBuffer buffer = partial(lamp, entity.getBlockState());
            switch (facing) {
                case UP -> buffer.rotateXCenteredDegrees(90);
                case DOWN -> buffer.rotateXCenteredDegrees(-90);
                default -> buffer.rotateYCenteredDegrees(180 - facing.toYRot());
            }
            glow(buffer, color, 1, pose, buffers);
        }
    }
}

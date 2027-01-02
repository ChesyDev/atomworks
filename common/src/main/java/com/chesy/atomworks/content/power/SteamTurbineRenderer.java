package com.chesy.atomworks.content.power;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** The bladed rotor behind the window, a shaft runs through the whole turbine. */
public class SteamTurbineRenderer extends KineticBlockEntityRenderer<SteamTurbineBlockEntity> {
    public SteamTurbineRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(SteamTurbineBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction.Axis axis = entity.getBlockState().getValue(SteamTurbineBlock.HORIZONTAL_AXIS);
        SuperByteBuffer rotor = CachedBuffers.partial(PowerClient.STEAM_ROTOR, entity.getBlockState());
        rotor.rotateCentered(getAngleForBe(entity, entity.getBlockPos(), axis), Direction.get(Direction.AxisDirection.POSITIVE, axis));
        if (axis == Direction.Axis.X) {
            rotor.rotateCentered((float) Math.PI / 2, Direction.UP);
        }
        rotor.light(light).renderInto(pose, buffers.getBuffer(RenderType.cutoutMipped()));
    }
}

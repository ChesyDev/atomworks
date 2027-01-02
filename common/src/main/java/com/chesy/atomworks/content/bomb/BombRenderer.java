package com.chesy.atomworks.content.bomb;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.chesy.atomworks.client.render.PanelText;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** The clock on the front and a lamp that blinks once per second. */
public class BombRenderer extends SafeBlockEntityRenderer<NuclearBombBlockEntity> {
    private static final int RED = 0xFFFF4A32;
    private static final int OFF = 0xFF5A2A26;

    private final Font font;

    public BombRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    @Override
    protected void renderSafe(NuclearBombBlockEntity bomb, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction facing = bomb.getBlockState().getValue(NuclearBombBlock.FACING);
        boolean armed = bomb.isArmed();
        PanelText.draw(font, bomb.clock(), armed ? RED : OFF, facing, 8, 7.5f, 7.75f, 6.4f, 3, pose, buffers);
        if (armed && bomb.getLevel().getGameTime() % 20 < 10) {
            MachineRenderer.glow(CachedBuffers.partial(BombClient.LAMP, bomb.getBlockState()).rotateYCenteredDegrees(180 - facing.toYRot()), 0xFF3A20, 1, pose, buffers);
        }
    }
}

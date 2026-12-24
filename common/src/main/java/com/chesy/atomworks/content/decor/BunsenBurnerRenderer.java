package com.chesy.atomworks.content.decor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Draws the flame. Plume and heart are grey textures that get the colour of the sample, the inner cone always stays blue. */
public class BunsenBurnerRenderer extends SafeBlockEntityRenderer<BunsenBurnerBlockEntity> {
    private static final float MOUTH = 0.625f;

    public BunsenBurnerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(BunsenBurnerBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!entity.getBlockState().getValue(BunsenBurnerBlock.LIT)) {
            return;
        }
        int seed = Math.floorMod(entity.getBlockPos().asLong() * 31, 97);
        float time = AnimationTickHolder.getRenderTime(entity.getLevel()) + seed * 7;
        float turn = Mth.TWO_PI * seed / 97;
        float sway = 1 + 0.05f * Mth.sin(time * 0.31f) + 0.03f * Mth.sin(time * 0.83f);
        float size = Mth.lerp(entity.strength(partialTicks), 0.8f, 1);
        int color = entity.flameColor(partialTicks);
        draw(DecorClient.PLUME, entity, turn, size, size * sway, color, pose, buffers);
        draw(DecorClient.HEART, entity, turn, size, size * sway, FastColor.ARGB32.lerp(0.55f, color, 0xFFFFFFFF), pose, buffers);
        draw(DecorClient.CONE, entity, turn, 1, 1, 0xFFFFFFFF, pose, buffers);
    }

    private static void draw(PartialModel model, BunsenBurnerBlockEntity entity, float turn, float width, float height, int color, PoseStack pose, MultiBufferSource buffers) {
        SuperByteBuffer buffer = CachedBuffers.partial(model, entity.getBlockState());
        buffer.rotateCentered(turn, Direction.UP);
        buffer.translate(0.5f, MOUTH, 0.5f).scale(width, height, width).translate(-0.5f, -MOUTH, -0.5f);
        buffer.color(FastColor.ARGB32.red(color), FastColor.ARGB32.green(color), FastColor.ARGB32.blue(color), 255);
        buffer.disableDiffuse();
        buffer.light(LightTexture.FULL_BRIGHT);
        buffer.renderInto(pose, buffers.getBuffer(RenderType.cutout()));
    }
}

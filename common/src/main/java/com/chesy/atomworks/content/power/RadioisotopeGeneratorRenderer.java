package com.chesy.atomworks.content.power;

import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

public class RadioisotopeGeneratorRenderer extends MachineRenderer<RadioisotopeGeneratorBlockEntity> {
    public RadioisotopeGeneratorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderShaft(RadioisotopeGeneratorBlockEntity entity, PoseStack pose, MultiBufferSource buffers, int light) {
        renderRotatingKineticBlock(entity, shaft(Direction.Axis.Y), pose, buffers.getBuffer(RenderType.solid()), light);
    }

    @Override
    protected void renderParts(RadioisotopeGeneratorBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        float glow = entity.glow(partialTicks);
        if (glow > 0.02f) {
            float wave = Mth.sin(time(entity) * 0.09f);
            AccumulatorRenderer.glow(partial(PowerClient.GENERATOR_CORE, state), vivid(entity.glowColor()), Mth.clamp(glow * (1 + 0.06f * wave), 0, 1), pose, buffers);
            draw(partial(PowerClient.GENERATOR_EMBERS, state).color(255, 255, 255, (int) (glow * (170 + 60 * wave))).disableDiffuse(), pose, buffers, RenderType.translucent(), LightTexture.FULL_BRIGHT);
        }
        draw(partial(PowerClient.GENERATOR_WINDOW, state), pose, buffers, RenderType.translucent(), light);
    }

    /** Element colours are made for metal. As a light they need full brightness and more saturation. */
    static int vivid(int color) {
        float red = (color >> 16 & 255) / 255f;
        float green = (color >> 8 & 255) / 255f;
        float blue = (color & 255) / 255f;
        float max = Math.max(red, Math.max(green, blue));
        float spread = max - Math.min(red, Math.min(green, blue));
        if (max <= 0 || spread < 0.02f) {
            return 0xFFE2B8;
        }
        float saturation = Math.min(1, spread / max * 1.8f + 0.1f);
        return channel(red, max, spread, saturation) << 16 | channel(green, max, spread, saturation) << 8 | channel(blue, max, spread, saturation);
    }

    private static int channel(float value, float max, float spread, float saturation) {
        return Math.round(255 * (1 - (max - value) / spread * saturation));
    }
}

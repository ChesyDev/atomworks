package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.chesy.atomworks.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.simibubi.create.foundation.render.RenderTypes;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Draws from the inside out, so light and glass never hide what is behind them. */
public class FissionCoreRenderer extends SafeBlockEntityRenderer<FissionCoreBlockEntity> {
    private static final float CORNER = 10 / 16f;
    private static final float DIAL_CENTER = 8.5f / 16;
    private static final float DIAL_ANGLE = 110;

    public FissionCoreRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(FissionCoreBlockEntity core, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = core.getBlockState();
        float time = AnimationTickHolder.getRenderTime(core.getLevel());
        float glow = Mth.clamp(core.glow(partialTicks), 0, 1);
        float temperature = core.shownTemperature(partialTicks);
        rods(core, state, pose, buffers, light);
        needles(temperature, state, pose, buffers, light);
        sample(core, time, pose, buffers, glow > 0.3f ? LightTexture.FULL_BRIGHT : light);
        shine(NuclearClient.CORE_POOL, glow, time, state, pose, buffers);
        FluidBoxes.tank(core.coolant(), 4.1f / 16, 3.5f / 16, 4.1f / 16, 11.9f / 16, 12f / 16, 11.9f / 16, pose, buffers, light);
        FluidBoxes.tank(core.coolant(), 1.2f / 16, 3f / 16, 1.2f / 16, 14.8f / 16, 13f / 16, 14.8f / 16, pose, buffers, light);
        shine(NuclearClient.CORE_GLOW, glow, time, state, pose, buffers);
        if (temperature >= ReactorRules.HOT && time % (temperature >= ReactorRules.ALARM ? 8 : 20) < (temperature >= ReactorRules.ALARM ? 4 : 10)) {
            CachedBuffers.partial(NuclearClient.CORE_ALARM, state).light(LightTexture.FULL_BRIGHT).disableDiffuse().renderInto(pose, buffers.getBuffer(RenderType.cutout()));
        }
        float heat = Mth.clamp((temperature - ReactorRules.HOT * 0.9f) / (ReactorRules.MELTING - ReactorRules.HOT * 0.9f), 0, 1);
        if (heat > 0) {
            CachedBuffers.partial(NuclearClient.CORE_HEAT, state).light(LightTexture.FULL_BRIGHT).disableDiffuse().color(255, 255, 255, Math.round(heat * 255))
                .renderInto(pose, buffers.getBuffer(RenderType.translucent()));
        }
        CachedBuffers.partial(NuclearClient.CORE_WINDOW, state).light(light).renderInto(pose, buffers.getBuffer(RenderType.translucent()));
    }

    /** One corner for every fuel rod. Free corners show the spent rods that wait to be taken out. */
    private static void rods(FissionCoreBlockEntity core, BlockState state, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack fuel = core.inventory().getItem(FissionCoreBlockEntity.FUEL);
        int fresh = Math.min(FissionCoreBlockEntity.RODS, fuel.getCount());
        int all = Math.min(FissionCoreBlockEntity.RODS, fresh + core.inventory().getItem(FissionCoreBlockEntity.SPENT).getCount());
        PartialModel model = fuel.is(ModItems.get("mox_fuel_rod")) ? NuclearClient.MOX_ROD : fuel.is(ModItems.get("thorium_fuel_rod")) ? NuclearClient.THORIUM_ROD : NuclearClient.URANIUM_ROD;
        for (int i = 0; i < all; i++) {
            boolean east = i == 1 || i == 2;
            CachedBuffers.partial(i < fresh ? model : NuclearClient.SPENT_ROD, state).translate(east ? CORNER : 0, 0, i % 2 == 1 ? CORNER : 0)
                .light(light).renderInto(pose, buffers.getBuffer(RenderType.cutout()));
        }
    }

    private static void needles(float temperature, BlockState state, PoseStack pose, MultiBufferSource buffers, int light) {
        float angle = Mth.lerp(Math.min(1.1f, temperature / ReactorRules.MELTING), -DIAL_ANGLE, DIAL_ANGLE);
        for (int side = 90; side < 360; side += 180) {
            CachedBuffers.partial(NuclearClient.CORE_NEEDLE, state)
                .rotateCentered((float) Math.toRadians(side), Direction.UP)
                .translate(0.5f, DIAL_CENTER, 0)
                .rotateZDegrees(angle)
                .translate(-0.5f, -DIAL_CENTER, 0)
                .light(light).renderInto(pose, buffers.getBuffer(RenderType.cutout()));
        }
    }

    /** The sample turns slowly in the middle channel, a finished one stays there until it is taken out. */
    private static void sample(FissionCoreBlockEntity core, float time, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack sample = core.inventory().getItem(FissionCoreBlockEntity.SAMPLE);
        if (sample.isEmpty()) {
            sample = core.inventory().getItem(FissionCoreBlockEntity.PRODUCT);
        }
        if (sample.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5f, 0.68f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(time * 2 % 360));
        pose.scale(0.42f, 0.42f, 0.42f);
        Minecraft.getInstance().getItemRenderer().renderStatic(sample, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, core.getLevel(), 0);
        pose.popPose();
    }

    private static void shine(PartialModel model, float glow, float time, BlockState state, PoseStack pose, MultiBufferSource buffers) {
        if (glow < 0.01f) {
            return;
        }
        int shade = Math.round(255 * Math.min(1, (0.15f + 0.85f * glow) * (0.96f + 0.04f * Mth.sin(time * 0.15f))));
        CachedBuffers.partial(model, state).light(LightTexture.FULL_BRIGHT).disableDiffuse().color(shade, shade, shade, 255)
            .renderInto(pose, buffers.getBuffer(RenderTypes.additive()));
    }
}

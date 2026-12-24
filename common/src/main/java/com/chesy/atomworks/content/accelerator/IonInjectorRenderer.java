package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.client.render.FluidBoxes;
import com.chesy.atomworks.client.render.MachineRenderer;
import com.chesy.atomworks.platform.ClientServices;
import com.chesy.atomworks.storage.MachineTank;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Draws the ion source, the sparks on the insulators and the beam of the whole ring. */
public class IonInjectorRenderer extends MachineRenderer<IonInjectorBlockEntity> {
    private static final float[][] BALLS = {{2.25f, 2.25f}, {13.75f, 2.25f}, {13.75f, 13.75f}, {2.25f, 13.75f}};
    private static final int SPARK_PARTS = 7;
    private static final int SPARK_TICKS = 3;
    private static final int ION_GLOW = 0xB45CFF;

    private final ItemRenderer items;

    public IonInjectorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    protected void renderParts(IonInjectorBlockEntity injector, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float level = injector.glow(partialTicks);
        contents(injector, partialTicks, pose, buffers, light, overlay);
        if (level > 0.01f) {
            Glow glow = new Glow(injector, pose, buffers);
            source(injector, partialTicks, level, glow);
            sparks(injector, level, glow);
            BeamTrack track = injector.track();
            if (track != null) {
                new BeamRenderer(track, injector.light(partialTicks), glow).render();
            }
        }
        draw(facing(AcceleratorClient.INJECTOR_GLASS, injector.getBlockState(), injector.getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING)),
            pose, buffers, RenderType.translucentMovingBlock(), light);
    }

    private void contents(IonInjectorBlockEntity injector, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        MachineTank tank = injector.tanks().get(0);
        ItemStack stack = injector.inventory().getItem(0);
        if (!stack.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5, 0.56 + Mth.sin(time(injector) * 0.07f) * 0.015, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(time(injector) * (1.5f + 10 * injector.glow(partialTicks)) % 360));
            pose.scale(0.3f, 0.3f, 0.3f);
            items.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, injector.getLevel(), 0);
            pose.popPose();
        }
        if (!tank.isEmpty()) {
            FluidBoxes.box(tank.fluid(), 0.325f, 0.34f, 0.325f, 0.675f, 0.69f, 0.675f, 0.2f + 0.6f * tank.fill(), pose, buffers, light);
        }
    }

    /** Glowing ions in the glass drum, in the colour of the gas. */
    private static void source(IonInjectorBlockEntity injector, float partialTicks, float level, Glow glow) {
        MachineTank tank = injector.tanks().get(0);
        int color = tank.isEmpty() ? ION_GLOW : ClientServices.CLIENT.fluidColor(tank.fluid());
        float pulse = level * (0.85f + 0.15f * Mth.sin((float) injector.travel(partialTicks) * 0.9f));
        float red = (color >> 16 & 255) / 255f * 0.6f + 0.3f;
        float green = (color >> 8 & 255) / 255f * 0.6f + 0.1f;
        float blue = (color & 255) / 255f * 0.6f + 0.4f;
        glow.sprite(Glow.Sprite.SOFT, 0.5f, 0.56f, 0.5f, 0.32f, 0.05f, red * pulse, green * pulse, blue * pulse);
        glow.sprite(Glow.Sprite.SOFT, 0.5f, 0.56f, 0.5f, 0.13f, 0.05f, 0.7f * pulse, 0.6f * pulse, 0.7f * pulse);
    }

    /** Lightning jumps from ball to ball, a new one every few ticks. */
    private static void sparks(IonInjectorBlockEntity injector, float level, Glow glow) {
        if (!glow.sees(0.5f, 0.8f, 0.5f, 32) || injector.getLevel() == null) {
            return;
        }
        long beat = injector.getLevel().getGameTime() / SPARK_TICKS;
        int seed = (int) (beat * 31 + injector.getBlockPos().asLong() * 7);
        if (noise(seed) > 0.35f + 0.5f * level) {
            return;
        }
        int from = Mth.floor(noise(seed + 1) * 4) & 3;
        float[] a = BALLS[from];
        float[] b = BALLS[from + 1 & 3];
        float x = a[0] / 16;
        float y = 0.79f;
        float z = a[1] / 16;
        for (int i = 1; i <= SPARK_PARTS; i++) {
            float t = i / (float) SPARK_PARTS;
            float bend = i == SPARK_PARTS ? 0 : 0.09f;
            float nextX = Mth.lerp(t, a[0], b[0]) / 16 + (noise(seed + i * 5) - 0.5f) * bend;
            float nextY = 0.79f + 0.11f * Mth.sin(t * Mth.PI) + (noise(seed + i * 5 + 1) - 0.5f) * bend;
            float nextZ = Mth.lerp(t, a[1], b[1]) / 16 + (noise(seed + i * 5 + 2) - 0.5f) * bend;
            glow.strip(x, y, z, nextX, nextY, nextZ, 0.09f, 0.28f * level, 0.16f * level, 0.8f * level);
            glow.strip(x, y, z, nextX, nextY, nextZ, 0.022f, 0.9f * level, 0.85f * level, level);
            x = nextX;
            y = nextY;
            z = nextZ;
        }
        glow.sprite(Glow.Sprite.SOFT, a[0] / 16, 0.79f, a[1] / 16, 0.16f, 0.12f, 0.5f * level, 0.35f * level, level);
        glow.sprite(Glow.Sprite.SOFT, x, y, z, 0.16f, 0.12f, 0.5f * level, 0.35f * level, level);
    }

    /** Repeatable random number from 0 to 1. */
    private static float noise(int seed) {
        int value = seed * 0x27D4EB2D;
        value ^= value >>> 15;
        value *= 0x2C1B3C6D;
        value ^= value >>> 13;
        return (value & 0xFFFF) / 65536f;
    }

    /** The beam has to stay visible when the injector itself is behind the player. */
    @Override
    public boolean shouldRenderOffScreen(IonInjectorBlockEntity injector) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRender(IonInjectorBlockEntity injector, Vec3 camera) {
        return injector.renderBounds().inflate(BeamRenderer.RANGE).contains(camera);
    }
}

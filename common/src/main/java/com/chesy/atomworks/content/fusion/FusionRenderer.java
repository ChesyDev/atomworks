package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.render.MachineRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws the plasma, the light around the ring and the picture on the screen of the controller. The ring itself is made of block models. */
public class FusionRenderer extends MachineRenderer<FusionControllerBlockEntity> {
    private static final RenderType PLASMA = RenderType.eyes(Constants.id("textures/effect/fusion_plasma.png"));
    private static final RenderType GLOW = RenderType.eyes(Constants.id("textures/effect/fusion_glow.png"));
    private static final double FAR = 40;
    private static final float PIXEL = 1 / 16f;
    private static final float LEAN = 22.5f;
    private static final int GREEN = 0xFF8FE645;
    private static final int GREY = 0xFF6FA3B5;

    public FusionRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRenderOffScreen(FusionControllerBlockEntity entity) {
        return entity.isFormed();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    protected void renderParts(FusionControllerBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float turn = 180 - entity.front().toYRot();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        screen(entity, partialTicks, pose, buffers);
        if (entity.isFormed()) {
            pose.translate(0, -1, 4);
            glow(entity, partialTicks, pose, buffers);
        }
        pose.popPose();
    }

    private static void glow(FusionControllerBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        FusionVisuals visuals = entity.visuals();
        FusionPlasma.State state = new FusionPlasma.State(time(entity) % 72000, visuals.power(partialTicks), visuals.white(partialTicks),
            visuals.flash(partialTicks), visuals.shake(partialTicks), visuals.collapse(partialTicks));
        if (state.power() <= 0.01f && state.flash() <= 0.03f) {
            return;
        }
        Matrix4f matrix = pose.last().pose();
        Vector3f eye = eye(entity, matrix);
        FusionPlasma plasma = new FusionPlasma(matrix, eye, state);
        plasma.ring(buffers.getBuffer(PLASMA), eye.length() > FAR);
        var glow = buffers.getBuffer(GLOW);
        plasma.coils(glow);
        plasma.solenoid(glow);
        plasma.arcs(glow);
        plasma.halos(glow);
        plasma.shockwave(glow);
    }

    /** Camera in the coordinates of the ring. In the level the pose only moves things relative to the camera, other scenes look along the z axis. */
    private static Vector3f eye(FusionControllerBlockEntity entity, Matrix4f matrix) {
        Matrix4f back = new Matrix4f(matrix).invert();
        if (entity.getLevel() == Minecraft.getInstance().level) {
            return back.transformPosition(new Vector3f());
        }
        return back.transformDirection(new Vector3f(0, 0, 1)).normalize(100);
    }

    private static void screen(FusionControllerBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (entity.getLevel() == Minecraft.getInstance().level && camera.distanceToSqr(Vec3.atCenterOf(entity.getBlockPos())) > 24 * 24) {
            return;
        }
        boolean formed = entity.isFormed();
        pose.pushPose();
        if (formed) {
            pose.translate(0, 19 * PIXEL, 2 * PIXEL);
            pose.mulPose(Axis.XP.rotationDegrees(LEAN));
            pose.translate(0, 5 * PIXEL, -6.04f * PIXEL);
        } else {
            pose.translate(0, 16 * PIXEL, PIXEL);
            pose.mulPose(Axis.XP.rotationDegrees(LEAN));
            pose.translate(0, 4.2f * PIXEL, -5.04f * PIXEL);
        }
        pose.mulPose(Axis.YP.rotationDegrees(180));
        float scale = formed ? 1 / 84f : 1 / 96f;
        pose.scale(scale, -scale, scale);
        if (formed) {
            running(entity, pose, buffers);
        } else {
            FusionReport report = entity.report();
            line(Component.translatable("goggles.atomworks.fusion_screen_blocks"), -14, 0.9f, GREY, pose, buffers);
            line(Component.literal(report.present() + " / " + FusionPattern.SIZE), -2, 1.4f, report.isComplete() ? GREEN : 0xFFFFD93F, pose, buffers);
        }
        pose.popPose();
    }

    private static void running(FusionControllerBlockEntity entity, PoseStack pose, MultiBufferSource buffers) {
        int color = switch (entity.phase()) {
            case COLD -> GREY;
            case HEATING -> 0xFFF971DF;
            case BURNING -> entity.isUnstable() && entity.getLevel().getGameTime() / 4 % 2 == 0 ? 0xFFFF5E41 : 0xFF58E2F0;
            case COOLDOWN -> 0xFFFF9C2A;
        };
        line(Component.translatable("goggles.atomworks.fusion_screen_" + entity.phase().name().toLowerCase(java.util.Locale.ROOT)), -19, 1, color, pose, buffers);
        line(Component.translatable("goggles.atomworks.fusion_temperature_short", Math.round(entity.visuals().temperature())), -7, 1.7f, color, pose, buffers);
        int filled = Math.round((entity.phase() == FusionControllerBlockEntity.Phase.BURNING ? 1 : entity.heat()) * 16);
        line(Component.literal("|".repeat(filled)).append(Component.literal("|".repeat(16 - filled)).withStyle(style -> style.withColor(0x1E3A4A))), 11, 1, color, pose, buffers);
    }

    private static void line(Component text, float y, float size, int color, PoseStack pose, MultiBufferSource buffers) {
        Font font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(0, y, 0);
        pose.scale(size, size, size);
        font.drawInBatch(text, -font.width(text) / 2f, 0, color, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}

package com.chesy.atomworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;

/** Glowing text on the front of a machine. All sizes are block pixels. */
public final class PanelText {
    private PanelText() {
    }

    /** The place is seen from the front, z is the distance from the middle of the block to the front. The text shrinks until it fits. */
    public static void draw(Font font, String text, int color, Direction front, float x, float y, float z, float width, float height, PoseStack pose, MultiBufferSource buffers) {
        int length = Math.max(1, font.width(text) - 1);
        float scale = Math.min(height / 7, width / length) / 16;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-front.toYRot()));
        pose.translate((x - 8) / 16, (y - 8) / 16, z / 16);
        pose.scale(scale, -scale, scale);
        font.drawInBatch(text, -length / 2f, -3.5f, color, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}

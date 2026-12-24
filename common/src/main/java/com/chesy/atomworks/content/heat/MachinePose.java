package com.chesy.atomworks.content.heat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.Direction;

final class MachinePose {
    private MachinePose() {
    }

    /** Pushes a pose in which the machine faces north, like its partial models. */
    static void turn(PoseStack pose, Direction facing) {
        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        pose.translate(-0.5f, 0, -0.5f);
    }
}

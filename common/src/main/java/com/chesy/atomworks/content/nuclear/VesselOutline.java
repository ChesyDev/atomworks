package com.chesy.atomworks.content.nuclear;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Shows the size of a finished vessel, or the place where something is wrong. Client only. */
final class VesselOutline {
    private static final int DURATION = 160;
    private static final int GOOD = 0x8FE645;
    private static final int BAD = 0xE5432D;

    @Nullable
    private static BlockPos controller;
    private static int remaining;

    private VesselOutline() {
    }

    static void inspect(ReactorControllerBlockEntity entity, Player player) {
        player.displayClientMessage(entity.message(), true);
        controller = entity.getBlockPos();
        remaining = DURATION;
    }

    static void tick(Minecraft minecraft) {
        if (controller == null) {
            return;
        }
        if (minecraft.level == null || --remaining <= 0 || !(minecraft.level.getBlockEntity(controller) instanceof ReactorControllerBlockEntity entity)) {
            controller = null;
            return;
        }
        if (entity.isFormed()) {
            Outliner.getInstance().showAABB(controller, AABB.encapsulatingFullBlocks(entity.min(), entity.max()).inflate(1 / 64.0)).colored(GOOD).lineWidth(1 / 16f);
        } else if (entity.problem() != null) {
            Outliner.getInstance().showAABB(controller, new AABB(entity.problem()).inflate(1 / 64.0)).colored(BAD).lineWidth(1 / 16f);
        }
    }
}

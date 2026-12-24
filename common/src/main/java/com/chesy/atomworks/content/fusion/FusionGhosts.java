package com.chesy.atomworks.content.fusion;

import net.createmod.catnip.ghostblock.GhostBlocks;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Shows what is missing around an unfinished controller, client only. Ghost blocks for free places and red boxes for everything in the way. */
final class FusionGhosts {
    private static final int DURATION = 200;
    private static final int RED = 0xE5432D;

    /** Slot in the outliner of Create. */
    private record Slot(BlockPos pos) {
    }

    @Nullable
    private static BlockPos controller;
    private static int remaining;

    private FusionGhosts() {
    }

    static void inspect(FusionControllerBlockEntity entity, Player player) {
        if (entity.isFormed()) {
            player.displayClientMessage(entity.status(), true);
            return;
        }
        FusionReport report = entity.report();
        player.displayClientMessage(report.summary(), true);
        controller = report.isComplete() ? null : entity.getBlockPos();
        remaining = DURATION;
    }

    static void tick(Minecraft minecraft) {
        if (controller == null) {
            return;
        }
        if (minecraft.level == null || --remaining <= 0 || !(minecraft.level.getBlockEntity(controller) instanceof FusionControllerBlockEntity entity) || entity.isFormed()) {
            controller = null;
            return;
        }
        for (FusionPattern.Mismatch mismatch : entity.report().mismatches()) {
            BlockPos pos = mismatch.pos();
            if (mismatch.problem() == FusionPattern.Problem.MISSING) {
                GhostBlocks.getInstance().showGhostState(new Slot(pos), mismatch.cell().state(entity.report().front(), false)).at(pos).breathingAlpha();
                Outliner.getInstance().showAABB(new Slot(pos), new AABB(pos).deflate(1 / 16.0)).colored(color(mismatch.cell().kind())).lineWidth(1 / 64f);
            } else {
                Outliner.getInstance().showAABB(new Slot(pos), new AABB(pos).inflate(1 / 64.0)).colored(RED).lineWidth(1 / 16f);
            }
        }
    }

    private static int color(FusionPattern.Kind kind) {
        return switch (kind) {
            case VESSEL -> 0xE8EEF2;
            case GLASS -> 0x58E2F0;
            case COIL -> 0xEC8A4B;
            default -> 0xFBDE82;
        };
    }
}

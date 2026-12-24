package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.machine.GoggleText;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Result of a look at the unfinished ring. */
public final class FusionReport {
    private static final int LIFETIME = 10;

    private final long time;
    private final Direction front;
    private final List<FusionPattern.Mismatch> mismatches;
    private final Map<FusionPattern.Kind, Integer> missing = new EnumMap<>(FusionPattern.Kind.class);
    private int wrong;
    private int blocked;

    FusionReport(Level level, BlockPos controller, Direction current) {
        time = level.getGameTime();
        front = FusionPattern.bestFront(level, controller, current);
        mismatches = FusionPattern.check(level, FusionPattern.center(controller, front), front);
        for (FusionPattern.Mismatch mismatch : mismatches) {
            switch (mismatch.problem()) {
                case MISSING -> missing.merge(mismatch.cell().kind(), 1, Integer::sum);
                case WRONG -> wrong++;
                case BLOCKED -> blocked++;
            }
        }
    }

    boolean isOutdated(Level level) {
        return Math.abs(level.getGameTime() - time) > LIFETIME;
    }

    public boolean isComplete() {
        return mismatches.isEmpty();
    }

    public Direction front() {
        return front;
    }

    public List<FusionPattern.Mismatch> mismatches() {
        return mismatches;
    }

    /** Number of blocks that are in the right place. */
    public int present() {
        return FusionPattern.SIZE - wrong - missing.values().stream().mapToInt(Integer::intValue).sum();
    }

    void addTo(List<Component> tooltip) {
        if (isComplete()) {
            GoggleText.line(tooltip, "fusion_complete", ChatFormatting.GREEN);
            return;
        }
        GoggleText.line(tooltip, "fusion_incomplete", ChatFormatting.GOLD, present(), FusionPattern.SIZE);
        missing.forEach((kind, count) -> GoggleText.line(tooltip, line(kind, count)));
        if (wrong > 0) {
            GoggleText.line(tooltip, "fusion_wrong", ChatFormatting.RED, wrong);
        }
        if (blocked > 0) {
            GoggleText.line(tooltip, "fusion_blocked", ChatFormatting.RED, blocked);
        }
        GoggleText.line(tooltip, "fusion_show", ChatFormatting.DARK_GRAY);
    }

    private static MutableComponent line(FusionPattern.Kind kind, int count) {
        return Component.literal(count + "x ").withStyle(ChatFormatting.AQUA).append(kind.block().getName().withStyle(ChatFormatting.GRAY));
    }

    /** One sentence for the action bar. */
    MutableComponent summary() {
        if (isComplete()) {
            return Component.translatable("goggles.atomworks.fusion_complete").withStyle(ChatFormatting.GREEN);
        }
        MutableComponent text = Component.translatable("goggles.atomworks.fusion_missing").withStyle(ChatFormatting.GOLD);
        String gap = " ";
        for (Map.Entry<FusionPattern.Kind, Integer> entry : missing.entrySet()) {
            text.append(gap).append(line(entry.getKey(), entry.getValue()));
            gap = ", ";
        }
        if (wrong + blocked > 0) {
            text.append(gap).append(Component.translatable("goggles.atomworks.fusion_wrong", wrong + blocked).withStyle(ChatFormatting.RED));
        }
        return text;
    }
}

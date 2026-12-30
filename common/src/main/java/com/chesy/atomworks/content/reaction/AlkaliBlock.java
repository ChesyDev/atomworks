package com.chesy.atomworks.content.reaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Storage block that goes off when water touches one of its sides. */
public class AlkaliBlock extends Block {
    private static final int LITHIUM_STEPS = 6;

    private final Alkali metal;

    public AlkaliBlock(Alkali metal, Properties properties) {
        super(properties);
        this.metal = metal;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        check(level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moved) {
        check(level, pos);
    }

    private void check(Level level, BlockPos pos) {
        if (!level.isClientSide && isWet(level, pos)) {
            level.scheduleTick(pos, this, Math.max(2, metal.fuse / 2));
        }
    }

    private static boolean isWet(LevelReader level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** Lithium needs some time to dissolve, the others are gone at once. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!isWet(level, pos)) {
            return;
        }
        Vec3 center = Vec3.atCenterOf(pos);
        float blast = metal.explosion(9);
        if (blast > 0) {
            level.removeBlock(pos, false);
            Blasts.explode(level, center, blast);
            WaterReactions.flame(level, center, metal, 40);
        } else if (random.nextInt(LITHIUM_STEPS) == 0) {
            level.removeBlock(pos, false);
        } else {
            WaterReactions.fizz(level, center.add(0, 0.6, 0), metal);
            level.scheduleTick(pos, this, 20);
        }
    }
}

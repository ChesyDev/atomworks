package com.chesy.atomworks.content.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.WaterloggedTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Solid to walk on, but light, air and water pass. Vanilla lets water leave a block when its collision shape has a hole. */
public class VentGrateBlock extends WaterloggedTransparentBlock {
    private static final VoxelShape HOLES = Shapes.or(box(7, 7, 0, 9, 9, 16), box(7, 0, 7, 9, 16, 9), box(0, 7, 7, 16, 9, 9));
    private static final VoxelShape COLLISION = Shapes.join(Shapes.block(), HOLES, BooleanOp.ONLY_FIRST);

    public VentGrateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }
}

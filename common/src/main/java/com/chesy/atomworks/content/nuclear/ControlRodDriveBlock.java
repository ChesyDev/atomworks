package com.chesy.atomworks.content.nuclear;

import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;

/** Lowers a control rod next to fission cores, as deep as the redstone signal is strong. */
public class ControlRodDriveBlock extends Block implements IBE<ControlRodDriveBlockEntity> {
    public ControlRodDriveBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos neighbour, boolean moved) {
        if (!level.isClientSide) {
            withBlockEntityDo(level, pos, ControlRodDriveBlockEntity::updateSignal);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<ControlRodDriveBlockEntity> getBlockEntityClass() {
        return ControlRodDriveBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ControlRodDriveBlockEntity> getBlockEntityType() {
        return NuclearContent.CONTROL_ROD_DRIVE_ENTITY.get();
    }
}

package com.chesy.atomworks.content.electric;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;

import java.util.function.Supplier;

/** Generator or motor. The shaft is at the front, cables fit on all other sides. */
public class ElectricBlock<T extends BlockEntity & ElectricBlock.Switchable> extends DirectionalKineticBlock implements IBE<T> {
    /** Machine that looks at redstone. */
    public interface Switchable {
        void updateSignal();
    }

    private final Class<T> type;
    private final Supplier<BlockEntityType<T>> entity;

    public ElectricBlock(Properties properties, Class<T> type, Supplier<BlockEntityType<T>> entity) {
        super(properties);
        this.type = type;
        this.entity = entity;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, BlockPos neighbourPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbour, neighbourPos, movedByPiston);
        if (!level.isClientSide) {
            withBlockEntityDo(level, pos, Switchable::updateSignal);
        }
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<T> getBlockEntityClass() {
        return type;
    }

    @Override
    public BlockEntityType<? extends T> getBlockEntityType() {
        return entity.get();
    }
}

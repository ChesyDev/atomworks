package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

/** Start of the ring. The beam passes from side to side, the shaft goes in at the back. */
public class IonInjectorBlock extends HorizontalMachineBlock<IonInjectorBlockEntity> implements RingSegment {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public IonInjectorBlock(Properties properties) {
        super(properties, IonInjectorBlockEntity.class, () -> AcceleratorContent.ION_INJECTOR_ENTITY.get(), Block.box(0, 0, 0, 16, 14, 16));
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(LIT));
    }

    static Direction.Axis beamAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getClockWise().getAxis();
    }

    @Override
    @Nullable
    public Direction exit(BlockState state, Direction entry) {
        return RingSegment.through(beamAxis(state), entry);
    }

    /** Lines up with the ring next to it. The back turns to a shaft if there is one, otherwise the front looks at the player. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction.Axis wanted = RingSegment.wantedAxis(level, pos);
        if (state == null || wanted == null || wanted == beamAxis(state) || context.isSecondaryUseActive()) {
            return state;
        }
        for (Direction back : Direction.Plane.HORIZONTAL) {
            BlockPos behind = pos.relative(back);
            BlockState other = level.getBlockState(behind);
            if (back.getAxis() != wanted && other.getBlock() instanceof IRotate rotating && rotating.hasShaftTowards(level, behind, other, back.getOpposite())) {
                return state.setValue(HORIZONTAL_FACING, back.getOpposite());
            }
        }
        for (Direction look : context.getNearestLookingDirections()) {
            if (look.getAxis().isHorizontal() && look.getAxis() != wanted) {
                return state.setValue(HORIZONTAL_FACING, look.getOpposite());
            }
        }
        return state;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(this) || beamAxis(old) != beamAxis(state)) {
            RingChanges.mark(level);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        super.onRemove(state, level, pos, next, moved);
        if (!next.is(this)) {
            RingChanges.mark(level);
        }
    }

    /** Another light level must not restart the shaft. */
    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState old, BlockState next) {
        return old.is(this) && next.is(this) && old.getValue(HORIZONTAL_FACING) == next.getValue(HORIZONTAL_FACING);
    }
}

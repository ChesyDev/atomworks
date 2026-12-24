package com.chesy.atomworks.content.fusion;

import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

/**
 * Block of the ring. Part 0 is the loose block, every other number is one place in a quarter of the finished reactor. Together with the
 * direction of the quarter the state alone tells where the center is, so the blocks do not have to remember their controller.
 */
public interface FusionPart extends IProxyHoveringInformation {
    FusionPattern.Kind kind();

    IntegerProperty partProperty();

    DirectionProperty directionProperty();

    default int part(BlockState state) {
        return state.getValue(partProperty());
    }

    default Direction direction(BlockState state) {
        return state.getValue(directionProperty());
    }

    default BlockState stateFor(int part, Direction direction) {
        BlockState loose = ((Block) this).defaultBlockState();
        return part == 0 ? loose : loose.setValue(partProperty(), part).setValue(directionProperty(), direction);
    }

    static boolean isFormed(BlockState state) {
        return state.getBlock() instanceof FusionPart part && part.part(state) > 0;
    }

    /** Position of the finished controller this block belongs to. Null for loose blocks and for leftovers without a controller. */
    @Nullable
    static BlockPos controllerPos(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof FusionControllerBlock) {
            return state.getValue(FusionControllerBlock.FORMED) ? pos : null;
        }
        if (!isFormed(state)) {
            return null;
        }
        FusionPart part = (FusionPart) state.getBlock();
        BlockPos center = pos.subtract(FusionPattern.spot(part.kind(), part.part(state)).offset(part.direction(state)));
        for (Direction front : Direction.Plane.HORIZONTAL) {
            BlockPos candidate = FusionPattern.controller(center, front);
            BlockState found = level.getBlockState(candidate);
            if (found.getBlock() instanceof FusionControllerBlock && found.getValue(FusionControllerBlock.FORMED) && found.getValue(FusionControllerBlock.HORIZONTAL_FACING) == front) {
                return candidate;
            }
        }
        return null;
    }

    @Nullable
    static FusionControllerBlockEntity controller(BlockGetter level, BlockPos pos, BlockState state) {
        BlockPos controller = controllerPos(level, pos, state);
        return controller != null && level.getBlockEntity(controller) instanceof FusionControllerBlockEntity entity ? entity : null;
    }

    /** Goggles show the whole reactor, no matter which block is looked at. */
    @Override
    default BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        BlockPos controller = controllerPos(level, pos, state);
        return controller == null ? pos : controller;
    }

    /** Call it from onRemove. The reactor falls apart into loose blocks when one of them is gone. */
    default void removed(Level level, BlockPos pos, BlockState state, BlockState newState) {
        if (!level.isClientSide && part(state) > 0 && !newState.is((Block) this)) {
            FusionControllerBlockEntity controller = controller(level, pos, state);
            if (controller != null) {
                controller.breakUp();
            }
        }
    }
}

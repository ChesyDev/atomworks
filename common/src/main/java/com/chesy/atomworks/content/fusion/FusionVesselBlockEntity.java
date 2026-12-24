package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Hands the tanks of the controller to pipes, which ignore blocks without a block entity. Loose vessel blocks have none. */
public class FusionVesselBlockEntity extends BlockEntity implements MachineStorage {
    public FusionVesselBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean isValidBlockState(BlockState state) {
        return super.isValidBlockState(state) && FusionPart.isFormed(state);
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        FusionControllerBlockEntity controller = level == null ? null : FusionPart.controller(level, worldPosition, getBlockState());
        return controller == null ? List.of() : controller.getTanks(side);
    }
}

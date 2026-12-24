package com.chesy.atomworks.machine;

import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Forwards the storage of a tall machine. Create pipes only connect to blocks that have a block entity. */
public class UpperHalfBlockEntity extends BlockEntity implements MachineStorage {
    private static final List<Supplier<? extends Block>> BLOCKS = new ArrayList<>();
    private static RegistryHandler<BlockEntityType<UpperHalfBlockEntity>> type;

    public UpperHalfBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void add(Supplier<? extends Block> block) {
        BLOCKS.add(block);
    }

    /** Runs after all content packages, the type needs to know every tall block. */
    @SuppressWarnings("unchecked")
    public static void register() {
        type = ModBlocks.blockEntity("upper_half", UpperHalfBlockEntity::new, BLOCKS.toArray(Supplier[]::new));
        Services.STORAGE.registerUpperHalf(type);
    }

    static UpperHalfBlockEntity create(BlockPos pos, BlockState state) {
        return new UpperHalfBlockEntity(type.get(), pos, state);
    }

    @Nullable
    private MachineStorage lower() {
        return level != null && level.getBlockEntity(worldPosition.below()) instanceof MachineStorage storage ? storage : null;
    }

    @Override
    public WorldlyContainer getItems(@Nullable Direction side) {
        MachineStorage lower = lower();
        return lower == null ? null : lower.getItems(side);
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        MachineStorage lower = lower();
        return lower == null ? List.of() : lower.getTanks(side);
    }
}

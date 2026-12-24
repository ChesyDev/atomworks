package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.machine.TallMachineBlock;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/** Two blocks tall machine with a hot melt inside. It gives light while it works and takes items that are thrown into it. */
public class GlowingMachineBlock<T extends BlockEntity> extends TallMachineBlock<T> {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final VoxelShaper lower;
    private final VoxelShaper upper;

    /** Both shapes are for a machine that faces north. */
    public GlowingMachineBlock(Properties properties, int light, Class<T> blockEntityClass, Supplier<? extends BlockEntityType<? extends T>> blockEntityType, VoxelShape lower, VoxelShape upper) {
        super(properties.lightLevel(state -> state.getValue(LIT) ? light : 0), blockEntityClass, blockEntityType, lower, upper);
        this.lower = VoxelShaper.forHorizontal(lower, Direction.NORTH);
        this.upper = VoxelShaper.forHorizontal(upper, Direction.NORTH);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(LIT));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (isUpper(state) ? upper : lower).get(state.getValue(HORIZONTAL_FACING));
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityAfterFallOn(level, entity);
        if (!(entity instanceof ItemEntity item) || !item.isAlive() || item.level().isClientSide || !(level.getBlockEntity(item.blockPosition()) instanceof MachineBlockEntity machine)
            || machine.getBlockState().getBlock() != this) {
            return;
        }
        ItemStack rest = machine.inventory().addInput(item.getItem(), false);
        if (rest.isEmpty()) {
            item.discard();
        } else if (rest.getCount() < item.getItem().getCount()) {
            item.setItem(rest);
        }
    }

    /** Switches the light of both halves. */
    static void light(Level level, BlockPos pos, BlockState state, boolean lit) {
        if (state.getValue(LIT) == lit) {
            return;
        }
        level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        BlockState above = level.getBlockState(pos.above());
        if (above.is(state.getBlock())) {
            level.setBlock(pos.above(), above.setValue(LIT, lit), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}

package com.chesy.atomworks.content.power;

import com.chesy.atomworks.machine.HorizontalMachineBlock;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GasTurbineBlock extends HorizontalMachineBlock<GasTurbineBlockEntity> {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Wide intake in front of a slimmer body, both with cut corners. */
    private static final VoxelShaper SHAPE = VoxelShaper.forHorizontal(Shapes.or(
        Block.box(3, 0, 0, 13, 16, 4), Block.box(0, 3, 0, 16, 13, 4),
        Block.box(4, 1, 4, 12, 15, 16), Block.box(1, 4, 4, 15, 12, 16), Block.box(2, 0, 4, 14, 2, 15)), Direction.NORTH);

    public GasTurbineBlock(Properties properties) {
        super(properties.lightLevel(state -> state.getValue(LIT) ? 9 : 0), GasTurbineBlockEntity.class, () -> PowerContent.GAS_TURBINE_ENTITY.get(), Shapes.block());
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(LIT));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(state.getValue(HORIZONTAL_FACING));
    }

    /** Pipes do not fit on the intake and the exhaust, but players may click there with a canister. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean open = hit.getDirection().getAxis() != state.getValue(HORIZONTAL_FACING).getAxis();
        return super.useItemOn(stack, state, level, pos, player, hand, open ? hit : hit.withDirection(Direction.UP));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, BlockPos neighbourPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbour, neighbourPos, movedByPiston);
        if (!level.isClientSide) {
            withBlockEntityDo(level, pos, GasTurbineBlockEntity::updateSignal);
        }
    }
}

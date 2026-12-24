package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.machine.HorizontalMachineBlock;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The cell gives a little light while it works. */
public class ElectrolyzerBlock extends HorizontalMachineBlock<ElectrolyzerBlockEntity> {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final int LIGHT = 7;
    private static final VoxelShape SHAPE = Shapes.or(
        Block.box(0, 0, 0, 16, 3, 16),
        Block.box(1, 3, 1, 15, 13, 11),
        Block.box(2, 3, 11, 14, 14, 16),
        Block.box(1.5, 13, 3, 14.5, 16, 8),
        Block.box(0, 4, 4, 16, 12, 12));
    private static final VoxelShaper SHAPES = VoxelShaper.forHorizontal(SHAPE, Direction.NORTH);

    public ElectrolyzerBlock(Properties properties) {
        super(properties.lightLevel(state -> state.getValue(LIT) ? LIGHT : 0), ElectrolyzerBlockEntity.class, () -> ChemistryContent.ELECTROLYZER_ENTITY.get(), SHAPE);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(LIT));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(HORIZONTAL_FACING));
    }
}

package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.machine.TallMachineBlock;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Pressure vessel on legs, the space below the vessel is open for a Blaze Burner. */
public class ChemicalReactorBlock extends TallMachineBlock<ChemicalReactorBlockEntity> {
    private static final VoxelShape LOWER = Shapes.or(
        Block.box(1, 0, 1, 3.5, 9, 3.5),
        Block.box(12.5, 0, 1, 15, 9, 3.5),
        Block.box(1, 0, 12.5, 3.5, 9, 15),
        Block.box(12.5, 0, 12.5, 15, 9, 15),
        Block.box(2.5, 5, 2.5, 13.5, 7.5, 13.5),
        Block.box(1.5, 7.5, 1.5, 14.5, 16, 14.5),
        Block.box(2, 9, 0.75, 14, 16, 1.5),
        Block.box(0, 4.5, 4.5, 16, 11.5, 11.5),
        Block.box(4, 3, 11.5, 12, 13, 16));
    private static final VoxelShape UPPER = Shapes.or(
        Block.box(1.5, 0, 1.5, 14.5, 8.5, 14.5),
        Block.box(2, 0, 0.75, 14, 6, 1.5),
        Block.box(2.5, 8.5, 2.5, 13.5, 11, 13.5),
        Block.box(0, 4.5, 4.5, 16, 11.5, 11.5),
        Block.box(5, 11, 5, 11, 16, 11),
        Block.box(6.75, 0, 11, 9.25, 14, 15.5));
    private static final VoxelShaper LOWER_SHAPES = VoxelShaper.forHorizontal(LOWER, Direction.NORTH);
    private static final VoxelShaper UPPER_SHAPES = VoxelShaper.forHorizontal(UPPER, Direction.NORTH);

    public ChemicalReactorBlock(Properties properties) {
        super(properties, ChemicalReactorBlockEntity.class, () -> ChemistryContent.CHEMICAL_REACTOR_ENTITY.get(), LOWER, UPPER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (isUpper(state) ? UPPER_SHAPES : LOWER_SHAPES).get(state.getValue(HORIZONTAL_FACING));
    }
}

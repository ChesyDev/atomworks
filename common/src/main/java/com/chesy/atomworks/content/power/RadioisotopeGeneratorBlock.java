package com.chesy.atomworks.content.power;

import com.chesy.atomworks.machine.VerticalMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class RadioisotopeGeneratorBlock extends VerticalMachineBlock<RadioisotopeGeneratorBlockEntity> {
    public static final int MAX_HEAT = 4;
    /** Zero is cold, higher values belong to stronger isotopes and give more light. */
    public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, MAX_HEAT);
    /** One pixel away from the border, otherwise entityInside would not notice somebody who touches the side. */
    private static final VoxelShape SHAPE = Shapes.or(Block.box(3, 0, 1, 13, 16, 15), Block.box(1, 0, 3, 15, 16, 13));

    public RadioisotopeGeneratorBlock(Properties properties) {
        super(properties.lightLevel(state -> state.getValue(HEAT) == 0 ? 0 : 3 + 2 * state.getValue(HEAT)), RadioisotopeGeneratorBlockEntity.class,
            () -> PowerContent.RADIOISOTOPE_GENERATOR_ENTITY.get(), SHAPE);
        registerDefaultState(defaultBlockState().setValue(HEAT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(HEAT));
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == Direction.Axis.Y;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        burn(state, level, entity);
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        burn(state, level, entity);
        super.entityInside(state, level, pos, entity);
    }

    private static void burn(BlockState state, Level level, Entity entity) {
        if (state.getValue(HEAT) > 0 && !level.isClientSide && entity instanceof LivingEntity living && living.getItemBySlot(EquipmentSlot.FEET).isEmpty()) {
            living.hurt(level.damageSources().hotFloor(), 1);
        }
    }
}

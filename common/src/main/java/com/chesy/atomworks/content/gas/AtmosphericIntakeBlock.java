package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.chesy.atomworks.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;

/** The fan looks forward, the shaft comes in at the back and pipes connect to all other sides. */
public class AtmosphericIntakeBlock extends HorizontalMachineBlock<AtmosphericIntakeBlockEntity> {
    public AtmosphericIntakeBlock(Properties properties) {
        super(properties, AtmosphericIntakeBlockEntity.class, () -> GasContent.ATMOSPHERIC_INTAKE_ENTITY.get(),
            Shapes.or(Block.box(0, 0, 0, 16, 2, 16), Block.box(1, 2, 1, 15, 16, 15)));
    }

    /** The front and the back have no fluid access, so containers are always filled through the top. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return Services.STORAGE.useFluidContainer(level, pos, player, hand, Direction.UP) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return getBlockEntityOptional(level, pos).map(intake -> Mth.lerpDiscrete(intake.tank().fill(), 0, 15)).orElse(0);
    }
}

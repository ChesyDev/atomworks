package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.machine.HorizontalMachineBlock;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The shaft goes through from front to back like in a mechanical press. */
public class LaserEtcherBlock extends HorizontalMachineBlock<LaserEtcherBlockEntity> {
    private static final VoxelShape NORTH = Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(2.5, 3, 0, 13.5, 15, 16), Block.box(0, 3.5, 3, 16, 13.5, 13));
    private static final VoxelShaper SHAPE = VoxelShaper.forHorizontal(NORTH, Direction.NORTH);

    public LaserEtcherBlock(Properties properties) {
        super(properties, LaserEtcherBlockEntity.class, () -> HeatContent.LASER_ETCHER_ENTITY.get(), NORTH);
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(state.getValue(HORIZONTAL_FACING));
    }

    /** Another lens in the hand is exchanged with the one inside. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof LaserEtcherBlockEntity etcher) || !etcher.isLens(stack) || etcher.lens().isEmpty()) {
            return super.use(state, level, pos, player, hand, hit);
        }
        if (ItemStack.isSameItemSameTags(stack, etcher.lens())) {
            return InteractionResult.CONSUME;
        }
        if (!level.isClientSide) {
            ItemStack old = etcher.exchangeLens(stack.copyWithCount(1));
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.getInventory().placeItemBackInInventory(old);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.5f, 1.2f);
        }
        return InteractionResult.SUCCESS;
    }
}

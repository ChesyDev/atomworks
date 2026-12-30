package com.chesy.atomworks.content.decor;

import com.chesy.atomworks.element.Element;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Burns on its own, water or a redstone signal turns it off. A sample of an element colours the flame. */
public class BunsenBurnerBlock extends HorizontalDirectionalBlock implements IBE<BunsenBurnerBlockEntity>, SimpleWaterloggedBlock, IWrenchable {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape SHAPE = Shapes.or(box(4, 0, 4, 12, 2, 12), box(6, 2, 6, 10, 10, 10));
    private static final AABB FLAME = new AABB(0.4, 0.6, 0.4, 0.6, 1, 0.6);

    public BunsenBurnerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, true).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState()
            .setValue(FACING, context.getHorizontalDirection().getOpposite())
            .setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        return state.setValue(LIT, canBurn(state, level, pos));
    }

    private static boolean canBurn(BlockState state, LevelAccessor level, BlockPos pos) {
        return !state.getValue(WATERLOGGED) && !level.hasNeighborSignal(pos)
            && !(level.getBlockEntity(pos) instanceof BunsenBurnerBlockEntity burner && burner.isClosed());
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        light(state, level, pos);
    }

    private static void light(BlockState state, Level level, BlockPos pos) {
        boolean lit = canBurn(state, level, pos);
        if (!level.isClientSide && lit != state.getValue(LIT)) {
            level.setBlock(pos, state.setValue(LIT, lit), UPDATE_ALL);
            level.playSound(null, pos, lit ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.2f);
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        if (state.getValue(WATERLOGGED) || fluid.getType() != Fluids.WATER) {
            return false;
        }
        if (!level.isClientSide()) {
            if (state.getValue(LIT)) {
                level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 1);
            }
            level.setBlock(pos, state.setValue(WATERLOGGED, true).setValue(LIT, false), UPDATE_ALL);
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return true;
    }

    @Override
    public ItemStack pickupBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        ItemStack bucket = SimpleWaterloggedBlock.super.pickupBlock(level, pos, state);
        BlockState dry = level.getBlockState(pos);
        if (!bucket.isEmpty() && dry.is(this)) {
            level.setBlock(pos, dry.setValue(LIT, canBurn(dry, level, pos)), UPDATE_ALL);
        }
        return bucket;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isSecondaryUseActive()) {
            return hand == InteractionHand.MAIN_HAND ? turnValve(state, level, pos, player) : InteractionResult.PASS;
        }
        InteractionResult result = useItem(player.getItemInHand(hand), state, level, pos, player, hand, hit);
        return result.consumesAction() || hand == InteractionHand.OFF_HAND ? result : useEmpty(state, level, pos, player, hit);
    }

    private InteractionResult useItem(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Element element = FlameColors.sample(stack);
        if (element == null) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            testFlame(state, server, pos, player, element);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void testFlame(BlockState state, ServerLevel level, BlockPos pos, Player player, Element element) {
        if (!state.getValue(LIT)) {
            player.displayClientMessage(Component.translatable("message.atomworks.burner_off"), true);
            return;
        }
        int color = FlameColors.of(element);
        withBlockEntityDo(level, pos, burner -> burner.setSample(element));
        player.displayClientMessage(Component.translatable("message.atomworks.flame_test", element.displayName().withStyle(style -> style.withColor(color))), true);
        level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.25f, 1.7f);
        level.sendParticles(new DustParticleOptions(Vec3.fromRGB24(color).toVector3f(), 0.6f), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 10, 0.08, 0.15, 0.08, 0.02);
    }

    /** The gas valve, for players without redstone. */
    private InteractionResult turnValve(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide) {
            withBlockEntityDo(level, pos, burner -> {
                burner.setClosed(!burner.isClosed());
                player.displayClientMessage(Component.translatable("message.atomworks.burner_" + (burner.isClosed() ? "closed" : "open")), true);
            });
            light(state, level, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** An empty hand cleans the wire, the flame turns back to blue. */
    private InteractionResult useEmpty(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BunsenBurnerBlockEntity burner = getBlockEntity(level, pos);
        if (burner == null || burner.sample() == null || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            burner.setSample(null);
            player.displayClientMessage(Component.translatable("message.atomworks.flame_clean"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && state.getValue(LIT) && entity instanceof LivingEntity living && entity.getBoundingBox().intersects(FLAME.move(pos))) {
            withBlockEntityDo(level, pos, burner -> burner.touch(living));
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.15;
        double z = pos.getZ() + 0.5;
        if (random.nextInt(10) == 0) {
            level.playLocalSound(x, y, z, SoundEvents.CANDLE_AMBIENT, SoundSource.BLOCKS, 0.6f + random.nextFloat() * 0.4f, 0.5f + random.nextFloat() * 0.3f, false);
        }
        BunsenBurnerBlockEntity burner = getBlockEntity(level, pos);
        if (burner != null && burner.sample() != null && random.nextInt(3) == 0) {
            level.addParticle(new DustParticleOptions(Vec3.fromRGB24(FlameColors.of(burner.sample())).toVector3f(), 0.35f), x, y, z, 0, 0.02, 0);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    @Override
    public Class<BunsenBurnerBlockEntity> getBlockEntityClass() {
        return BunsenBurnerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends BunsenBurnerBlockEntity> getBlockEntityType() {
        return DecorContent.BUNSEN_BURNER_ENTITY.get();
    }
}

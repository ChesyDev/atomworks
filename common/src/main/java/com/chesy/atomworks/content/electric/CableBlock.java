package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.platform.Services;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/** Cable without a block entity. All touching cables share one {@link CableNetwork}. */
public class CableBlock extends Block implements IWrenchable {
    /** A plug is the end at a machine. */
    public enum Connection implements StringRepresentable {
        NONE, CABLE, PLUG;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final Map<Direction, EnumProperty<Connection>> SIDES = new EnumMap<>(Direction.class);
    /** Only superconducting cables get cold. */
    public static final BooleanProperty COLD = BooleanProperty.create("cold");

    static {
        for (Direction direction : Direction.values()) {
            SIDES.put(direction, EnumProperty.create(direction.getName(), Connection.class));
        }
    }

    private final int limit;
    private final boolean superconducting;
    private final VoxelShape[] shapes = new VoxelShape[64];

    public CableBlock(Properties properties, int limit, boolean superconducting, int width) {
        super(properties);
        this.limit = limit;
        this.superconducting = superconducting;
        BlockState state = defaultBlockState().setValue(COLD, false);
        for (EnumProperty<Connection> side : SIDES.values()) {
            state = state.setValue(side, Connection.NONE);
        }
        registerDefaultState(state);
        double low = 8 - width / 2.0, high = 8 + width / 2.0;
        for (int mask = 0; mask < shapes.length; mask++) {
            VoxelShape shape = Block.box(low, low, low, high, high, high);
            for (Direction direction : Direction.values()) {
                if ((mask >> direction.ordinal() & 1) == 1) {
                    shape = Shapes.or(shape, Block.box(direction == Direction.WEST ? 0 : low, direction == Direction.DOWN ? 0 : low, direction == Direction.NORTH ? 0 : low,
                        direction == Direction.EAST ? 16 : high, direction == Direction.UP ? 16 : high, direction == Direction.SOUTH ? 16 : high));
                }
            }
            shapes[mask] = shape;
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(COLD));
        SIDES.values().forEach(builder::add);
    }

    /** FE per tick, a warm superconductor is only a bad wire. */
    public int limit(boolean cold) {
        return superconducting && !cold ? ElectricContent.COPPER_LIMIT : limit;
    }

    public boolean isSuperconducting() {
        return superconducting;
    }

    private Connection connection(Level level, BlockPos pos, Direction side) {
        BlockPos other = pos.relative(side);
        if (level.getBlockState(other).getBlock() instanceof CableBlock) {
            return Connection.CABLE;
        }
        EnergyPort port = Services.STORAGE.energy(level, other, side.getOpposite());
        return port != null && (port.canInsert() || port.canExtract()) || superconducting && CableNetwork.coldTank(level, other) != null ? Connection.PLUG : Connection.NONE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction side : Direction.values()) {
            state = state.setValue(SIDES.get(side), connection(context.getLevel(), context.getClickedPos(), side));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor accessor, BlockPos pos, BlockPos neighbourPos) {
        if (!(accessor instanceof Level level)) {
            return state;
        }
        if (!level.isClientSide) {
            CableNetwork.forget(level, pos);
        }
        return state.setValue(SIDES.get(direction), connection(level, pos, direction));
    }

    /** Some machines open their sides a moment after they were placed. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, BlockPos neighbourPos, boolean movedByPiston) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, 2);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState next = state;
        for (Direction side : Direction.values()) {
            next = next.setValue(SIDES.get(side), connection(level, pos, side));
        }
        if (next != state) {
            CableNetwork.forget(level, pos);
            level.setBlock(pos, next, UPDATE_CLIENTS);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide && !oldState.is(this)) {
            CableNetwork.forget(level, pos);
            level.scheduleTick(pos, this, 2);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !newState.is(this)) {
            CableNetwork.forget(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            CableNetwork network = CableNetwork.of(level, pos);
            Component text = Component.translatable("message.atomworks.cable_flow", Component.literal(String.format("%,d", Math.round(network.flow()))).withStyle(ChatFormatting.AQUA),
                Component.literal(Electricity.rate(network.limit())).withStyle(ChatFormatting.AQUA));
            player.displayClientMessage(network.isWarm() ? Component.translatable("message.atomworks.cable_warm").withStyle(ChatFormatting.GOLD) : text, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int mask = 0;
        for (Direction direction : Direction.values()) {
            if (state.getValue(SIDES.get(direction)) != Connection.NONE) {
                mask |= 1 << direction.ordinal();
            }
        }
        return shapes[mask];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}

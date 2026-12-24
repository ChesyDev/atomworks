package com.chesy.atomworks.content.accelerator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Result of one walk along the beam pipes. It never changes, a new walk makes a new ring. */
public final class BeamRing {
    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 256;
    public static final BeamRing NONE = new BeamRing(BlockPos.ZERO, new byte[0], 0, Status.OPEN, null);

    public enum Status {
        CLOSED, OPEN, UNLOADED, TOO_LONG, TOO_SHORT, NO_INJECTOR, NO_CHAMBER, TWO_INJECTORS, TWO_CHAMBERS;

        public String key() {
            return "ring_" + name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Kind { PIPE, MAGNET, COLD_MAGNET, INJECTOR, CHAMBER }

    private final BlockPos start;
    /** One byte per block in walking order: the kind times four plus the direction to the next block. */
    private final byte[] cells;
    private final int length;
    private final Status status;
    @Nullable
    private final BlockPos problem;
    private final BlockPos[] path;
    private final List<BlockPos> magnets = new ArrayList<>();
    private int coldMagnets;
    @Nullable
    private BlockPos chamber;
    @Nullable
    private BlockPos injector;

    private BeamRing(BlockPos start, byte[] cells, int length, Status status, @Nullable BlockPos problem) {
        this.start = start;
        this.cells = cells;
        this.length = length;
        this.status = status;
        this.problem = problem;
        path = new BlockPos[cells.length];
        BlockPos pos = start;
        for (int i = 0; i < cells.length; i++) {
            path[i] = pos;
            switch (kind(i)) {
                case COLD_MAGNET -> {
                    coldMagnets++;
                    magnets.add(pos);
                }
                case MAGNET -> magnets.add(pos);
                case CHAMBER -> chamber = pos;
                case INJECTOR -> injector = pos;
                default -> {
                }
            }
            pos = pos.relative(direction(i));
        }
    }

    private static final class Walk {
        private final byte[] cells = new byte[MAX_LENGTH];
        private int size;
        private Status end;
        private BlockPos last;

        private Walk end(Status status, BlockPos pos) {
            end = status;
            last = pos;
            return this;
        }
    }

    /** Follows the open sides from block to block, both ways when the ring is not closed. Chunks that are not loaded end the walk. */
    public static BeamRing scan(LevelReader level, BlockPos start) {
        BlockState state = level.getBlockState(start);
        Direction out = null;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (RingSegment.opensTo(state, side)) {
                out = side;
            }
        }
        if (out == null) {
            return NONE;
        }
        Walk walk = walk(level, start, state, out);
        if (walk.end == Status.CLOSED) {
            return check(start, Arrays.copyOf(walk.cells, walk.size));
        }
        Walk back = walk(level, start, state, ((RingSegment) state.getBlock()).exit(state, out));
        int length = Math.min(MAX_LENGTH, walk.size + back.size - 1);
        return new BeamRing(start, Arrays.copyOf(walk.cells, walk.size), length, walk.end, walk.last);
    }

    private static Walk walk(LevelReader level, BlockPos start, BlockState state, Direction direction) {
        Walk walk = new Walk();
        BlockPos pos = start;
        while (walk.size < MAX_LENGTH) {
            walk.cells[walk.size++] = (byte) (kindOf(state).ordinal() << 2 | direction.get2DDataValue());
            pos = pos.relative(direction);
            if (!level.hasChunkAt(pos)) {
                return walk.end(Status.UNLOADED, pos);
            }
            if (pos.equals(start)) {
                return walk.end(Status.CLOSED, pos);
            }
            state = level.getBlockState(pos);
            Direction next = state.getBlock() instanceof RingSegment segment ? segment.exit(state, direction.getOpposite()) : null;
            if (next == null) {
                return walk.end(Status.OPEN, pos);
            }
            direction = next;
        }
        return walk.end(Status.TOO_LONG, pos);
    }

    private static Kind kindOf(BlockState state) {
        if (state.getBlock() instanceof SuperconductingMagnetBlock) {
            return state.getValue(SuperconductingMagnetBlock.COLD) ? Kind.COLD_MAGNET : Kind.MAGNET;
        }
        return state.getBlock() instanceof IonInjectorBlock ? Kind.INJECTOR : state.getBlock() instanceof CollisionChamberBlock ? Kind.CHAMBER : Kind.PIPE;
    }

    private static BeamRing check(BlockPos start, byte[] cells) {
        BeamRing ring = new BeamRing(start, cells, cells.length, Status.CLOSED, null);
        int chambers = 0;
        int injectors = 0;
        for (int i = 0; i < cells.length; i++) {
            chambers += ring.kind(i) == Kind.CHAMBER ? 1 : 0;
            injectors += ring.kind(i) == Kind.INJECTOR ? 1 : 0;
        }
        Status status = chambers > 1 ? Status.TWO_CHAMBERS : injectors > 1 ? Status.TWO_INJECTORS : chambers == 0 ? Status.NO_CHAMBER
            : injectors == 0 ? Status.NO_INJECTOR : cells.length < MIN_LENGTH ? Status.TOO_SHORT : Status.CLOSED;
        BlockPos problem = status == Status.TWO_CHAMBERS ? ring.chamber : status == Status.TWO_INJECTORS ? ring.injector : null;
        return status == Status.CLOSED ? ring : new BeamRing(start, cells, cells.length, status, problem);
    }

    public Kind kind(int index) {
        return Kind.values()[cells[index] >> 2];
    }

    /** Side where the beam leaves the block. */
    public Direction direction(int index) {
        return Direction.from2DDataValue(cells[index] & 3);
    }

    public BlockPos pos(int index) {
        return path[index];
    }

    /** Blocks on the way from the start to the end of the walk, for a closed ring these are all of them. */
    public int size() {
        return cells.length;
    }

    /** All connected blocks, also those behind the start of an open ring. */
    public int length() {
        return length;
    }

    public Status status() {
        return status;
    }

    public boolean isClosed() {
        return status == Status.CLOSED;
    }

    /** Where the ring is open or which block is one too many. */
    @Nullable
    public BlockPos problem() {
        return problem;
    }

    public List<BlockPos> magnets() {
        return magnets;
    }

    public int coldMagnets() {
        return coldMagnets;
    }

    @Nullable
    public BlockPos chamber() {
        return chamber;
    }

    @Nullable
    public BlockPos injector() {
        return injector;
    }

    public AABB bounds() {
        AABB box = new AABB(start);
        for (BlockPos pos : path) {
            box = box.minmax(new AABB(pos));
        }
        return box;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putByteArray("Cells", cells);
        tag.putInt("Length", length);
        tag.putString("Status", status.name());
        if (problem != null) {
            tag.putLong("Problem", problem.asLong());
        }
        return tag;
    }

    public static BeamRing load(BlockPos start, CompoundTag tag) {
        Status status = Arrays.stream(Status.values()).filter(value -> value.name().equals(tag.getString("Status"))).findFirst().orElse(Status.OPEN);
        return new BeamRing(start, tag.getByteArray("Cells"), tag.getInt("Length"), status, tag.contains("Problem") ? BlockPos.of(tag.getLong("Problem")) : null);
    }

    public boolean isSame(BeamRing other) {
        return status == other.status && length == other.length && Objects.equals(problem, other.problem) && Arrays.equals(cells, other.cells) && start.equals(other.start);
    }
}

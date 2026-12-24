package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.element.DataFiles;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * Shape of the reactor, read from atomworks/fusion.json. The ring has four equal quarters, so every place is written as the blocks out from
 * the center, the blocks clockwise from there and the height. The art in tools/content/fusion.py counts the places in the same order.
 */
public final class FusionPattern {
    public enum Kind {
        VESSEL('V', () -> FusionContent.VESSEL.get()),
        GLASS('G', () -> FusionContent.GLASS.get()),
        COIL('C', () -> FusionContent.COIL.get()),
        CONTROLLER('K', () -> FusionContent.CONTROLLER.get()),
        /** Inside of the ring, this has to stay free. */
        EMPTY(' ', () -> Blocks.AIR);

        private final char key;
        private final Supplier<Block> block;

        Kind(char key, Supplier<Block> block) {
            this.key = key;
            this.block = block;
        }

        public Block block() {
            return block.get();
        }

        private static Kind of(char key) {
            for (Kind kind : values()) {
                if (kind.key == key) {
                    return kind;
                }
            }
            throw new IllegalArgumentException("Unknown key " + key + " in fusion.json");
        }
    }

    public record Spot(int up, int out, int side) implements Comparable<Spot> {
        private static final Comparator<Spot> ORDER = Comparator.comparingInt(Spot::up).thenComparingInt(Spot::out).thenComparingInt(Spot::side);

        @Override
        public int compareTo(Spot other) {
            return ORDER.compare(this, other);
        }

        BlockPos offset(Direction direction) {
            return BlockPos.ZERO.relative(direction, out).relative(direction.getClockWise(), side).above(up);
        }
    }

    /** One place of the reactor. The quarter is seen with the controller in the north, part is the number in the blockstates. */
    public record Cell(Kind kind, Direction quarter, Spot spot, int part) {
        public Direction direction(Direction front) {
            return Direction.from2DDataValue(Math.floorMod(quarter.get2DDataValue() + front.get2DDataValue() - Direction.NORTH.get2DDataValue(), 4));
        }

        /** Position relative to the center on the ground. */
        public BlockPos offset(Direction front) {
            return spot.offset(direction(front));
        }

        public BlockState state(Direction front, boolean formed) {
            return switch (kind) {
                case EMPTY -> Blocks.AIR.defaultBlockState();
                case CONTROLLER -> kind.block().defaultBlockState().setValue(FusionControllerBlock.HORIZONTAL_FACING, front).setValue(FusionControllerBlock.FORMED, formed);
                default -> ((FusionPart) kind.block()).stateFor(formed ? part : 0, direction(front));
            };
        }
    }

    public enum Problem {
        MISSING, WRONG, BLOCKED
    }

    public record Mismatch(Cell cell, BlockPos pos, Problem problem) {
    }

    public static final List<Cell> CELLS;
    /** Outer surface of one coil as inner radius, outer radius, bottom and top of its segments in pixels. */
    public static final float[][] COIL;
    /** Number of blocks, without the free places. */
    public static final int SIZE;
    private static final Map<Kind, List<Spot>> SPOTS = new EnumMap<>(Kind.class);
    private static final Spot CONTROLLER;

    static {
        JsonObject json = DataFiles.object("fusion");
        Map<Kind, TreeSet<Spot>> places = new EnumMap<>(Kind.class);
        List<Cell> raw = new ArrayList<>();
        JsonArray layers = json.getAsJsonArray("layers");
        for (int y = 0; y < layers.size(); y++) {
            JsonArray rows = layers.get(y).getAsJsonArray();
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z).getAsString();
                for (int x = 0; x < row.length(); x++) {
                    if (row.charAt(x) != '.') {
                        Cell cell = cell(Kind.of(row.charAt(x)), x - row.length() / 2, y, z - rows.size() / 2);
                        raw.add(cell);
                        places.computeIfAbsent(cell.kind, key -> new TreeSet<>()).add(cell.spot);
                    }
                }
            }
        }
        places.forEach((kind, spots) -> SPOTS.put(kind, List.copyOf(spots)));
        CONTROLLER = SPOTS.get(Kind.CONTROLLER).get(0);
        CELLS = raw.stream().map(cell -> new Cell(cell.kind, cell.quarter, cell.spot, SPOTS.get(cell.kind).indexOf(cell.spot) + 1)).toList();
        SIZE = (int) CELLS.stream().filter(cell -> cell.kind != Kind.EMPTY).count();
        JsonArray path = json.getAsJsonArray("coil");
        COIL = new float[path.size()][4];
        for (int i = 0; i < COIL.length; i++) {
            for (int k = 0; k < 4; k++) {
                COIL[i][k] = path.get(i).getAsJsonArray().get(k).getAsFloat();
            }
        }
    }

    private FusionPattern() {
    }

    private static Cell cell(Kind kind, int x, int y, int z) {
        for (Direction quarter : Direction.Plane.HORIZONTAL) {
            Direction clockwise = quarter.getClockWise();
            int out = x * quarter.getStepX() + z * quarter.getStepZ();
            int side = x * clockwise.getStepX() + z * clockwise.getStepZ();
            if (out > 0 && -out < side && side <= out) {
                return new Cell(kind, quarter, new Spot(y, out, side), 0);
            }
        }
        return new Cell(kind, Direction.NORTH, new Spot(y, 0, 0), 0);
    }

    /** How many different places a block has in one quarter. */
    public static int parts(Kind kind) {
        return SPOTS.get(kind).size();
    }

    public static Spot spot(Kind kind, int part) {
        return SPOTS.get(kind).get(part - 1);
    }

    /** Number of the coil on top of the middle column, the output shaft sits there. */
    public static int outputPart() {
        List<Spot> spots = SPOTS.get(Kind.COIL);
        int found = 0;
        for (int i = 0; i < spots.size(); i++) {
            if (spots.get(i).out == 0) {
                found = i + 1;
            }
        }
        return found;
    }

    public static BlockPos center(BlockPos controller, Direction front) {
        return controller.relative(front, -CONTROLLER.out).below(CONTROLLER.up);
    }

    public static BlockPos controller(BlockPos center, Direction front) {
        return center.relative(front, CONTROLLER.out).above(CONTROLLER.up);
    }

    /** All blocks relative to the center on the ground, for Ponder scenes, tests and tools. */
    public static Map<BlockPos, BlockState> blocks(Direction front, boolean formed) {
        Map<BlockPos, BlockState> result = new LinkedHashMap<>();
        for (Cell cell : CELLS) {
            if (cell.kind != Kind.EMPTY) {
                result.put(cell.offset(front), cell.state(front, formed));
            }
        }
        return Collections.unmodifiableMap(result);
    }

    /** Everything that is missing, wrong or in the way. The reactor can be built when the list is empty. */
    public static List<Mismatch> check(BlockGetter level, BlockPos center, Direction front) {
        List<Mismatch> result = new ArrayList<>();
        for (Cell cell : CELLS) {
            BlockPos pos = center.offset(cell.offset(front));
            BlockState state = level.getBlockState(pos);
            if (cell.kind == Kind.EMPTY) {
                if (!state.isAir()) {
                    result.add(new Mismatch(cell, pos, Problem.BLOCKED));
                }
            } else if (!state.is(cell.kind.block())) {
                result.add(new Mismatch(cell, pos, state.canBeReplaced() ? Problem.MISSING : Problem.WRONG));
            } else if (FusionPart.controllerPos(level, pos, state) != null) {
                result.add(new Mismatch(cell, pos, Problem.WRONG));
            }
        }
        return result;
    }

    /** Direction in which most blocks fit, so it does not matter how the controller was placed. */
    public static Direction bestFront(BlockGetter level, BlockPos controller, Direction current) {
        Direction best = current;
        int least = check(level, center(controller, current), current).size();
        for (Direction front : Direction.Plane.HORIZONTAL) {
            int count = front == current ? least : check(level, center(controller, front), front).size();
            if (count < least) {
                best = front;
                least = count;
            }
        }
        return best;
    }

    /** True while every block of a finished reactor is still in its place. */
    static boolean isIntact(BlockGetter level, BlockPos center, Direction front) {
        for (Cell cell : CELLS) {
            if (cell.kind != Kind.EMPTY && !matches(cell, level.getBlockState(center.offset(cell.offset(front))), front)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matches(Cell cell, BlockState state, Direction front) {
        if (!state.is(cell.kind.block())) {
            return false;
        }
        return state.getBlock() instanceof FusionPart part ? part.part(state) == cell.part && part.direction(state) == cell.direction(front) : state.getValue(FusionControllerBlock.FORMED);
    }
}

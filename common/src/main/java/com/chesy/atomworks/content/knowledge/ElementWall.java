package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.element.Element;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Finds complete periodic tables made of element displays. The hydrogen tile does the work, at most once per second. The lanthanides and
 * actinides may stand directly below the table or one row further down.
 */
final class ElementWall {
    private static final int DELAY = 20;
    private static final int REACH = 48;
    private static final int[] GAPS = {0, 1};

    private ElementWall() {
    }

    /** Position of an element, seen from the hydrogen tile. */
    static BlockPos position(BlockPos hydrogen, BlockState state, Element element, int gap) {
        return shift(hydrogen, state, element, gap, 1);
    }

    private static BlockPos shift(BlockPos pos, BlockState state, Element element, int gap, int sign) {
        PeriodicTable.Cell cell = PeriodicTable.cell(element);
        int row = cell.row() + (PeriodicTable.isFBlock(element) ? gap : 0);
        Direction right = ElementDisplayBlock.right(state);
        Direction down = ElementDisplayBlock.top(state).getOpposite();
        return pos.relative(right, cell.column() * sign).relative(down, row * sign);
    }

    /** Call it when a tile changed. */
    static void requestCheck(Level level, BlockPos pos, BlockState state, @Nullable Element element) {
        if (element == null || level.isClientSide) {
            return;
        }
        for (int gap : GAPS) {
            BlockPos hydrogen = shift(pos, state, element, gap, -1);
            if (holds(level, hydrogen, state, Element.of(1))) {
                level.scheduleTick(hydrogen, state.getBlock(), DELAY);
            }
            if (!PeriodicTable.isFBlock(element)) {
                return;
            }
        }
    }

    private static boolean holds(Level level, BlockPos pos, BlockState like, Element element) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.is(like.getBlock()) && ElementDisplayBlock.sameOrientation(state, like)
            && level.getBlockEntity(pos) instanceof ElementDisplayBlockEntity display && display.element() == element;
    }

    static void check(ServerLevel level, BlockPos hydrogen, BlockState state) {
        if (!(level.getBlockEntity(hydrogen) instanceof ElementDisplayBlockEntity display) || display.element() != Element.of(1)) {
            return;
        }
        for (int gap : GAPS) {
            if (isComplete(level, hydrogen, state, gap)) {
                if (!display.wasComplete()) {
                    display.setComplete(true);
                    celebrate(level, hydrogen, state, gap);
                }
                return;
            }
        }
        display.setComplete(false);
    }

    private static boolean isComplete(Level level, BlockPos hydrogen, BlockState state, int gap) {
        for (Element element : Element.ALL) {
            if (!holds(level, position(hydrogen, state, element, gap), state, element)) {
                return false;
            }
        }
        return true;
    }

    private static void celebrate(ServerLevel level, BlockPos hydrogen, BlockState state, int gap) {
        level.blockEvent(hydrogen, state.getBlock(), 0, gap);
        BlockPos middle = position(hydrogen, state, Element.of(43), 0);
        level.playSound(null, middle, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2, 1);
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(middle, REACH)) {
                Discoveries.award(player, Discoveries.MENDELEEV);
            }
        }
    }

    /** Lights the tiles up one after the other in the order of their atomic number. */
    static void startWave(Level level, BlockPos hydrogen, BlockState state, int gap) {
        for (Element element : Element.ALL) {
            if (level.getBlockEntity(position(hydrogen, state, element, gap)) instanceof ElementDisplayBlockEntity display) {
                display.flashIn(1 + element.number * 2 / 3);
            }
        }
    }
}

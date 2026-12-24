package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.element.Element;
import org.jetbrains.annotations.Nullable;

/** Places of all elements in the table: 18 columns, 7 periods and two extra rows for the lanthanides and actinides. */
public final class PeriodicTable {
    public static final int COLUMNS = 18;
    public static final int PERIODS = 7;
    public static final int ROWS = 9;
    /** Last element of every period. */
    private static final int[] ENDS = {0, 2, 10, 18, 36, 54, 86, 118};
    private static final int F_BLOCK = 15;

    public record Cell(int column, int row) {
    }

    private static final Cell[] CELLS = new Cell[Element.ALL.size()];
    private static final Element[][] GRID = new Element[ROWS][COLUMNS];

    static {
        for (Element element : Element.ALL) {
            Cell cell = place(element.number);
            CELLS[element.number - 1] = cell;
            GRID[cell.row][cell.column] = element;
        }
    }

    private PeriodicTable() {
    }

    private static Cell place(int number) {
        int period = period(number);
        int index = number - ENDS[period - 1] - 1;
        int length = ENDS[period] - ENDS[period - 1];
        if (index < 2 && !(period == 1 && index == 1)) {
            return new Cell(index, period - 1);
        }
        if (length == 32 && index < 2 + F_BLOCK) {
            return new Cell(index, period + 1);
        }
        return new Cell(COLUMNS - length + index, period - 1);
    }

    public static int period(int number) {
        int period = 1;
        while (number > ENDS[period]) {
            period++;
        }
        return period;
    }

    public static Cell cell(Element element) {
        return CELLS[element.number - 1];
    }

    public static boolean isFBlock(Element element) {
        return cell(element).row >= PERIODS;
    }

    /** Group from 1 to 18, or 0 for lanthanides and actinides. */
    public static int group(Element element) {
        return isFBlock(element) ? 0 : cell(element).column + 1;
    }

    @Nullable
    public static Element at(int column, int row) {
        return column < 0 || column >= COLUMNS || row < 0 || row >= ROWS ? null : GRID[row][column];
    }

    /** Next element in a direction, jumps over the gaps of the table. */
    public static Element step(Element from, int columns, int rows) {
        Cell cell = cell(from);
        int column = cell.column;
        int row = cell.row;
        for (int i = 0; i < COLUMNS; i++) {
            column = Math.floorMod(column + columns, COLUMNS);
            row = Math.floorMod(row + rows, ROWS);
            Element found = at(column, row);
            if (found != null) {
                return found;
            }
        }
        return from;
    }
}

package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.content.knowledge.PeriodicTable;
import com.chesy.atomworks.element.Element;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Position and size of the window and its tiles. The tiles grow with the space, from 14 by 15 up to 40 by 38 pixels. */
public record HandbookLayout(int x, int y, int width, int height, int tileWidth, int tileHeight) {
    private static final int MARGIN = 3;
    private static final int PAD = 1;
    /** Space above the lanthanides. */
    private static final int GAP = 5;

    public static HandbookLayout of(int screenWidth, int screenHeight) {
        Sprite frame = HandbookSprites.FRAME;
        int rimX = frame.left() + frame.right() + 2 * PAD;
        int rimY = frame.top() + frame.bottom() + 2 * PAD + GAP;
        int tileWidth = Mth.clamp((screenWidth - 2 * MARGIN - rimX) / PeriodicTable.COLUMNS, 14, 40);
        int tileHeight = Mth.clamp((screenHeight - 2 * MARGIN - rimY) / PeriodicTable.ROWS, 15, 38);
        tileHeight = Math.min(tileHeight, tileWidth + 3);
        tileWidth = Math.min(tileWidth, tileHeight * 4 / 3);
        int width = tileWidth * PeriodicTable.COLUMNS + rimX;
        int height = tileHeight * PeriodicTable.ROWS + rimY;
        return new HandbookLayout((screenWidth - width) / 2, (screenHeight - height) / 2, width, height, tileWidth, tileHeight);
    }

    public int left() {
        return x + HandbookSprites.FRAME.left() + PAD;
    }

    public int top() {
        return y + HandbookSprites.FRAME.top() + PAD;
    }

    public int innerWidth() {
        return tileWidth * PeriodicTable.COLUMNS;
    }

    public int innerHeight() {
        return tileHeight * PeriodicTable.ROWS + GAP;
    }

    public int column(int column) {
        return left() + column * tileWidth;
    }

    public int row(int row) {
        return top() + row * tileHeight + (row >= PeriodicTable.PERIODS ? GAP : 0);
    }

    /** Upper edge of the controls in the head of the frame, they are 15 pixels high. */
    public int headY() {
        return y + 5;
    }

    public int footY() {
        return y + height - HandbookSprites.FRAME.bottom() + 6;
    }

    @Nullable
    public Element elementAt(double mouseX, double mouseY) {
        int column = (int) Math.floor((mouseX - left()) / tileWidth);
        double dy = mouseY - top();
        int row = (int) Math.floor(dy / tileHeight);
        if (row >= PeriodicTable.PERIODS) {
            row = (int) Math.floor((dy - GAP) / tileHeight);
            if (row < PeriodicTable.PERIODS) {
                return null;
            }
        }
        return PeriodicTable.at(column, row);
    }
}

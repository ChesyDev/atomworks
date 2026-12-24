package com.chesy.atomworks.content.knowledge.client;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Clickable areas of the last drawn frame. */
final class HitList {
    record Area(int x, int y, int width, int height, @Nullable IntConsumer click, @Nullable Supplier<List<Component>> tooltip, @Nullable Exhibit exhibit) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    private final List<Area> areas = new ArrayList<>();
    private int clipTop = Integer.MIN_VALUE;
    private int clipBottom = Integer.MAX_VALUE;
    double mouseX;
    double mouseY;

    void start(double mouseX, double mouseY) {
        areas.clear();
        this.mouseX = mouseX;
        this.mouseY = mouseY;
    }

    /** Only the part between these rows can be hit until the next call. */
    void clip(int top, int bottom) {
        clipTop = top;
        clipBottom = bottom;
    }

    void unclip() {
        clip(Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    /** Adds an area and tells whether the mouse is on it. The number for the click is the mouse button. */
    boolean add(int x, int y, int width, int height, @Nullable IntConsumer click, @Nullable Supplier<List<Component>> tooltip) {
        return add(x, y, width, height, click, tooltip, null);
    }

    boolean add(int x, int y, Exhibit exhibit) {
        return add(x, y, 18, 18, button -> exhibit.open(button == 1), exhibit::tooltip, exhibit);
    }

    private boolean add(int x, int y, int width, int height, @Nullable IntConsumer click, @Nullable Supplier<List<Component>> tooltip, @Nullable Exhibit exhibit) {
        int top = Math.max(y, clipTop);
        int bottom = Math.min(y + height, clipBottom);
        if (bottom <= top) {
            return false;
        }
        Area area = new Area(x, top, width, bottom - top, click, tooltip, exhibit);
        areas.add(area);
        return area.contains(mouseX, mouseY);
    }

    /** The area on top. */
    @Nullable
    Area at(double x, double y) {
        for (int i = areas.size() - 1; i >= 0; i--) {
            if (areas.get(i).contains(x, y)) {
                return areas.get(i);
            }
        }
        return null;
    }
}

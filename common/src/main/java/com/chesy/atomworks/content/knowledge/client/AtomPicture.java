package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.content.knowledge.ElectronShells;
import com.chesy.atomworks.element.Element;

import java.util.HashMap;
import java.util.Map;

/** Atom with its electrons on rings, the outer ones in another colour. Radioactive nuclei throw out a particle now and then. */
final class AtomPicture {
    private static final int RING = 0xFF2B4A5C;
    private static final int OUTER_RING = 0xFF5C4630;
    private static final int CORE = 6;
    private static final int CROWDED = 14;

    /** Pixels of the circles by radius, x and y in turns. */
    private final Map<Integer, int[]> circles = new HashMap<>();

    void draw(GuiCanvas canvas, Element element, int x, int y, int width, int height, float seconds) {
        int[] shells = ElectronShells.of(element.number);
        int count = ElectronShells.count(shells);
        int centerX = x + width / 2;
        int centerY = y + height / 2;
        int space = Math.min(width, height) / 2 - 4;
        float step = Math.min(15, (space - CORE - 1) / (float) count);
        int glow = Math.round((CORE + step * count) * 2);
        canvas.stretched(HandbookSprites.DISC_GLOW, centerX - glow / 2F, centerY - glow / 2F, glow, glow, Colors.alpha(Colors.of(element.category), 0.55F));
        for (int i = 0; i < count; i++) {
            circle(canvas, centerX, centerY, Math.round(CORE + step * (i + 1)), i == count - 1 ? OUTER_RING : RING);
        }
        drawNucleus(canvas, element, centerX, centerY, space, seconds);
        for (int i = 0; i < count; i++) {
            int radius = Math.round(CORE + step * (i + 1));
            float speed = 1.1F / (1 + i * 0.55F) * (i % 2 == 0 ? 1 : -1);
            boolean outer = i == count - 1;
            boolean small = shells[i] > CROWDED;
            for (int k = 0; k < shells[i]; k++) {
                double angle = Math.PI * 2 * k / shells[i] + seconds * speed - Math.PI / 2;
                float ex = centerX + (float) Math.cos(angle) * radius;
                float ey = centerY + (float) Math.sin(angle) * radius;
                if (small) {
                    canvas.fill(ex - 1, ey - 1, 2, 2, outer ? 0xFFFFC36B : 0xFF7FEBF4);
                } else {
                    canvas.sprite(outer ? HandbookSprites.VALENCE : HandbookSprites.ELECTRON, ex - 3.5F, ey - 3.5F);
                }
            }
        }
    }

    private static void drawNucleus(GuiCanvas canvas, Element element, int x, int y, int space, float seconds) {
        float shake = element.radioactivity * 0.22F;
        float dx = shake * (float) Math.sin(seconds * 41);
        float dy = shake * (float) Math.cos(seconds * 53);
        if (element.number == 1) {
            canvas.fill(x - 2, y - 2, 4, 4, 0xFFE2573E);
            canvas.fill(x - 2, y - 2, 2, 1, 0xFFFFE0C8);
        } else {
            canvas.sprite(HandbookSprites.NUCLEUS, x - 5 + dx, y - 5 + dy);
        }
        if (element.radioactivity > 0) {
            float rate = 0.25F + element.radioactivity * 0.2F;
            float phase = seconds * rate % 1;
            double angle = Math.floor(seconds * rate) * 2.4;
            float distance = phase * space;
            int color = Colors.alpha(Colors.GREEN, 1 - phase);
            canvas.fill(x + (float) Math.cos(angle) * distance - 1, y + (float) Math.sin(angle) * distance - 1, 2, 2, color);
        }
    }

    private void circle(GuiCanvas canvas, int x, int y, int radius, int color) {
        int[] points = circles.computeIfAbsent(radius, AtomPicture::points);
        for (int i = 0; i < points.length; i += 2) {
            canvas.fill(x + points[i], y + points[i + 1], 1, 1, color);
        }
    }

    private static int[] points(int radius) {
        java.util.LinkedHashSet<Long> pixels = new java.util.LinkedHashSet<>();
        int x = radius;
        int y = 0;
        int error = 1 - radius;
        while (x >= y) {
            int[][] eight = {{x, y}, {y, x}, {-x, y}, {-y, x}, {x, -y}, {y, -x}, {-x, -y}, {-y, -x}};
            for (int[] point : eight) {
                pixels.add((long) point[0] << 32 | point[1] & 0xFFFFFFFFL);
            }
            y++;
            if (error < 0) {
                error += 2 * y + 1;
            } else {
                x--;
                error += 2 * (y - x) + 1;
            }
        }
        int[] result = new int[pixels.size() * 2];
        int i = 0;
        for (long pixel : pixels) {
            result[i++] = (int) (pixel >> 32);
            result[i++] = (int) pixel;
        }
        return result;
    }
}

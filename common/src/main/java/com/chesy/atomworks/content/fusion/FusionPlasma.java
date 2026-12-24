package com.chesy.atomworks.content.fusion;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Geometry of everything that glows. All of it is added to the picture, so black is invisible and nothing has to be sorted.
 * Coordinates are blocks from the center on the ground with the controller in the north. Angles run clockwise seen from above.
 */
public final class FusionPlasma {
    private static final float PIXEL = 1 / 16f;
    private static final float TURN = (float) (Math.PI * 2);

    private static final int SEGMENTS = 48;
    private static final int SIDES = 12;
    private static final float RING = 48 * PIXEL;
    private static final float HEIGHT = 26 * PIXEL;
    private static final float[] SIN = new float[SEGMENTS + 1];
    private static final float[] COS = new float[SEGMENTS + 1];
    private static final float[] SIDE_SIN = new float[SIDES + 1];
    private static final float[] SIDE_COS = new float[SIDES + 1];

    private static final int COILS = 8;
    private static final int COIL_POINTS = 26;
    private static final float[] COIL_OUT = new float[COIL_POINTS];
    private static final float[] COIL_UP = new float[COIL_POINTS];
    /** First point of the front coil that is not covered by the console. */
    private static final int COIL_FRONT;

    /** Nested tubes from the outside in. The edge is the power of the soft rim, u and v count how often the texture repeats. */
    private record Shell(float radius, float edge, int aroundU, int twist, float speedU, float speedV, float[] pink, float[] white) {
    }

    private static final Shell[] SHELLS = {
        new Shell(10.5f, 1.6f, 3, 1, 0.010f, 0.004f, new float[]{0.30f, 0.05f, 0.55f}, new float[]{0.04f, 0.22f, 0.62f}),
        new Shell(7.4f, 1.3f, 3, 2, -0.016f, 0.007f, new float[]{0.62f, 0.10f, 0.80f}, new float[]{0.08f, 0.50f, 0.95f}),
        new Shell(4.6f, 1.1f, 4, 1, 0.027f, -0.011f, new float[]{0.95f, 0.28f, 0.75f}, new float[]{0.35f, 0.88f, 1.0f}),
        new Shell(2.2f, 0.8f, 6, 0, 0.045f, 0, new float[]{0.90f, 0.62f, 0.85f}, new float[]{1, 1, 1})
    };
    private static final float[] PINK = {0.85f, 0.25f, 0.95f};
    private static final float[] CYAN = {0.30f, 0.75f, 1.0f};
    private static final float[] BLUE = {0.30f, 0.62f, 1.0f};

    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            SIN[i] = Mth.sin(i * TURN / SEGMENTS);
            COS[i] = Mth.cos(i * TURN / SEGMENTS);
        }
        for (int i = 0; i <= SIDES; i++) {
            SIDE_SIN[i] = Mth.sin(i * TURN / SIDES);
            SIDE_COS[i] = Mth.cos(i * TURN / SIDES);
        }
        COIL_FRONT = traceCoil(FusionPattern.COIL);
    }

    /** What the plasma does right now. Time is in ticks, everything else runs from 0 to 1. */
    public record State(float time, float power, float white, float flash, float shake, float collapse) {
    }

    /** Corners of the tube that is drawn right now. Shared, because only the render thread comes here. */
    private static final float[][] X = new float[SEGMENTS + 1][SIDES + 1];
    private static final float[][] Y = new float[SEGMENTS + 1][SIDES + 1];
    private static final float[][] Z = new float[SEGMENTS + 1][SIDES + 1];
    private static final float[][] LIGHT = new float[SEGMENTS + 1][SIDES + 1];

    private final Matrix4f pose;
    private final Vector3f eye;
    private final State state;
    private final float[] tint = new float[3];

    /** The eye is the position of the camera in the same coordinates as the geometry. */
    public FusionPlasma(Matrix4f pose, Vector3f eye, State state) {
        this.pose = pose;
        this.eye = eye;
        this.state = state;
        mix(tint, PINK, CYAN, state.white);
    }

    private static void mix(float[] result, float[] from, float[] to, float amount) {
        for (int i = 0; i < 3; i++) {
            result[i] = Mth.lerp(amount, from[i], to[i]);
        }
    }

    private static float fraction(float value) {
        return value - Mth.floor(value);
    }

    /** Random but steady number from 0 to 1. */
    private static float hash(int a, int b, int c) {
        int value = a * 374761393 + b * 668265263 + c * 1274126177;
        value = (value ^ value >>> 13) * 1274126177;
        return ((value ^ value >>> 16) & 0xFFFF) / 65535f;
    }

    private void vertex(VertexConsumer out, float px, float py, float pz, float r, float g, float b, float u, float v) {
        out.addVertex(pose, px, py, pz)
            .setColor(Math.min(1, r), Math.min(1, g), Math.min(1, b), 1)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT)
            .setNormal(0, 1, 0);
    }

    // plasma

    /** The ring itself: tubes inside each other that fade out towards their rim, with bands that wind around the ring. */
    public void ring(VertexConsumer out, boolean far) {
        if (state.power <= 0.01f) {
            return;
        }
        int step = far ? 2 : 1;
        float flicker = 1 - state.shake * 0.45f * hash(Mth.floor(state.time), 7, 3);
        float gain = state.power * (1 + 1.5f * state.flash + 0.6f * (state.collapse > 0 ? 1 - state.collapse : 0)) * flicker;
        for (Shell shell : SHELLS) {
            shell(out, shell, gain, step);
        }
    }

    private void shell(VertexConsumer out, Shell shell, float gain, int step) {
        float time = state.time;
        float squeeze = state.collapse > 0 ? 0.35f + 0.65f * state.collapse : 1;
        float swing = state.shake * (state.collapse > 0 ? 1 + 3 * (1 - state.collapse) : 1) * PIXEL;
        for (int i = 0; i <= SEGMENTS; i += step) {
            float angle = i * TURN / SEGMENTS;
            float ringRadius = RING + swing * (Mth.sin(3 * angle + time * 0.9f) + 0.6f * Mth.sin(5 * angle - time * 1.7f));
            float ringHeight = HEIGHT + swing * 0.9f * Mth.cos(2 * angle - time * 1.1f);
            float radius = shell.radius * PIXEL * squeeze * (1 + 0.05f * Mth.sin(2 * angle + time * 0.11f) + 0.03f * Mth.sin(7 * angle - time * 0.23f) + 0.35f * state.flash);
            for (int j = 0; j <= SIDES; j += step) {
                float nx = SIDE_COS[j] * SIN[i];
                float ny = SIDE_SIN[j];
                float nz = -SIDE_COS[j] * COS[i];
                float px = SIN[i] * ringRadius + nx * radius;
                float py = ringHeight + ny * radius;
                float pz = -COS[i] * ringRadius + nz * radius;
                float ex = eye.x - px;
                float ey = eye.y - py;
                float ez = eye.z - pz;
                float facing = (ex * nx + ey * ny + ez * nz) / Math.max(0.001f, Mth.sqrt(ex * ex + ey * ey + ez * ez));
                X[i][j] = px;
                Y[i][j] = py;
                Z[i][j] = pz;
                LIGHT[i][j] = facing <= 0 ? 0 : (float) Math.pow(facing, shell.edge) * gain;
            }
        }
        float r = Mth.lerp(state.white, shell.pink[0], shell.white[0]);
        float g = Mth.lerp(state.white, shell.pink[1], shell.white[1]);
        float b = Mth.lerp(state.white, shell.pink[2], shell.white[2]);
        float shiftU = fraction(time * shell.speedU);
        float shiftV = fraction(time * shell.speedV);
        for (int i = 0; i < SEGMENTS; i += step) {
            for (int j = 0; j < SIDES; j += step) {
                if (LIGHT[i][j] + LIGHT[i + step][j] + LIGHT[i][j + step] + LIGHT[i + step][j + step] <= 0.01f) {
                    continue;
                }
                corner(out, shell, i + step, j, r, g, b, shiftU, shiftV);
                corner(out, shell, i, j, r, g, b, shiftU, shiftV);
                corner(out, shell, i, j + step, r, g, b, shiftU, shiftV);
                corner(out, shell, i + step, j + step, r, g, b, shiftU, shiftV);
            }
        }
    }

    private void corner(VertexConsumer out, Shell shell, int i, int j, float r, float g, float b, float shiftU, float shiftV) {
        float around = i / (float) SEGMENTS;
        float l = LIGHT[i][j];
        vertex(out, X[i][j], Y[i][j], Z[i][j], r * l, g * l, b * l, around * shell.aroundU + shiftU, j / (float) SIDES + around * shell.twist + shiftV);
    }

    // coils

    /** Follows the outer corners of the coil segments and spreads the points evenly. Returns the first point behind the console. */
    private static int traceCoil(float[][] path) {
        int top = 0;
        for (int i = 0; i < path.length; i++) {
            top = path[i][3] > path[top][3] ? i : top;
        }
        float[][] corners = new float[path.length + 3][];
        int count = 0;
        corners[count++] = new float[]{path[0][1], path[0][2]};
        for (int i = 0; i <= top; i++) {
            corners[count++] = new float[]{path[i][1], path[i][3]};
        }
        for (int i = top; i < path.length; i++) {
            corners[count++] = new float[]{path[i][0], path[i][3]};
        }
        corners[count] = new float[]{path[path.length - 1][0], path[path.length - 1][2]};
        float length = 0;
        for (int i = 1; i < corners.length; i++) {
            length += (float) Math.hypot(corners[i][0] - corners[i - 1][0], corners[i][1] - corners[i - 1][1]);
        }
        int from = 0;
        int front = COIL_POINTS - 1;
        float passed = 0;
        for (int i = 0; i < COIL_POINTS; i++) {
            float wanted = length * i / (COIL_POINTS - 1);
            float part = (float) Math.hypot(corners[from + 1][0] - corners[from][0], corners[from + 1][1] - corners[from][1]);
            while (from < corners.length - 2 && passed + part < wanted) {
                passed += part;
                from++;
                part = (float) Math.hypot(corners[from + 1][0] - corners[from][0], corners[from + 1][1] - corners[from][1]);
            }
            float t = Mth.clamp((wanted - passed) / part, 0, 1);
            float dx = (corners[from + 1][0] - corners[from][0]) / part;
            float dy = (corners[from + 1][1] - corners[from][1]) / part;
            COIL_OUT[i] = (Mth.lerp(t, corners[from][0], corners[from + 1][0]) + dy * 0.7f) * PIXEL;
            COIL_UP[i] = (Mth.lerp(t, corners[from][1], corners[from + 1][1]) - dx * 0.7f) * PIXEL;
            if (from > 4 && front == COIL_POINTS - 1) {
                front = i;
            }
        }
        return front;
    }

    private static float coilLight(int coil, int point, float time, float power) {
        float along = point / (float) (COIL_POINTS - 1);
        float distance = Math.abs(fraction(along - time * 0.02f + coil * 0.125f) - 0.5f) * 2;
        float pulse = Math.max(0, 1 - (1 - distance) * 5);
        return power * (0.22f + 0.78f * pulse * pulse);
    }

    /** The superconducting tape glows and a brighter pulse runs around every coil. */
    public void coils(VertexConsumer out) {
        if (state.power <= 0.01f) {
            return;
        }
        float strength = state.power * (0.8f + state.flash);
        float half = 2.6f * PIXEL;
        for (int coil = 0; coil < COILS; coil++) {
            float sin = Mth.sin(coil * TURN / COILS);
            float cos = Mth.cos(coil * TURN / COILS);
            for (int i = coil == 0 ? COIL_FRONT : 0; i < COIL_POINTS - 1; i++) {
                float low = coilLight(coil, i, state.time, strength);
                float high = coilLight(coil, i + 1, state.time, strength);
                strip(out, sin, cos, i, half, low, 0.5f, 1);
                strip(out, sin, cos, i, -half, low, 1, 1);
                strip(out, sin, cos, i + 1, -half, high, 1, 0);
                strip(out, sin, cos, i + 1, half, high, 0.5f, 0);
            }
        }
    }

    private void strip(VertexConsumer out, float sin, float cos, int point, float side, float strength, float u, float v) {
        float px = sin * COIL_OUT[point] + cos * side;
        float pz = -cos * COIL_OUT[point] + sin * side;
        vertex(out, px, COIL_UP[point], pz, BLUE[0] * strength, BLUE[1] * strength, BLUE[2] * strength, u, v);
    }

    /** Short lightning that crawls over the coils while the plasma heats up or gets lost. */
    public void arcs(VertexConsumer out) {
        float chance = state.power * (0.55f * (1 - state.white) + 0.12f * state.white) + 0.6f * state.shake + 0.8f * state.flash;
        if (state.power <= 0.05f && state.flash <= 0.05f) {
            return;
        }
        int window = Mth.floor(state.time / 3);
        float age = fraction(state.time / 3);
        for (int coil = 1; coil < COILS; coil++) {
            if (hash(coil, window, 11) > chance) {
                continue;
            }
            float sin = Mth.sin(coil * TURN / COILS);
            float cos = Mth.cos(coil * TURN / COILS);
            int first = 1 + (int) (hash(coil, window, 5) * (COIL_POINTS - 11));
            float bright = 1 - age * 0.7f;
            float lastX = 0;
            float lastY = 0;
            float lastZ = 0;
            for (int i = 0; i <= 8; i++) {
                float loose = i == 0 || i == 8 ? 0 : 1;
                int point = first + i;
                float outward = COIL_UP[point + 1] - COIL_UP[point - 1];
                float upward = COIL_OUT[point - 1] - COIL_OUT[point + 1];
                float lift = (0.5f + loose * hash(coil, window, 40 + i) * 2.5f) * PIXEL / Mth.sqrt(outward * outward + upward * upward);
                float side = ((hash(coil, window, 3) - 0.5f) * 5 + (hash(coil, window, 20 + i) - 0.5f) * 4) * PIXEL;
                float radius = COIL_OUT[point] + outward * lift;
                float px = sin * radius + cos * side;
                float py = COIL_UP[point] + upward * lift;
                float pz = -cos * radius + sin * side;
                if (i > 0) {
                    ribbon(out, lastX, lastY, lastZ, px, py, pz, 1.1f * PIXEL, bright);
                }
                lastX = px;
                lastY = py;
                lastZ = pz;
            }
        }
    }

    /** Beam that always turns its flat side to the camera. */
    private void ribbon(VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, float half, float strength) {
        Vector3f along = new Vector3f(x1 - x0, y1 - y0, z1 - z0);
        Vector3f side = along.cross(eye.x - x0, eye.y - y0, eye.z - z0);
        if (side.lengthSquared() < 1.0e-8f) {
            return;
        }
        side.normalize(half);
        float over = 0.12f;
        float ox = (x1 - x0) * over;
        float oy = (y1 - y0) * over;
        float oz = (z1 - z0) * over;
        x0 -= ox;
        y0 -= oy;
        z0 -= oz;
        x1 += ox;
        y1 += oy;
        z1 += oz;
        float r = Mth.lerp(0.55f, tint[0], 1) * strength;
        float g = Mth.lerp(0.55f, tint[1], 1) * strength;
        float b = strength;
        vertex(out, x0 - side.x, y0 - side.y, z0 - side.z, r, g, b, 0.5f, 1);
        vertex(out, x0 + side.x, y0 + side.y, z0 + side.z, r, g, b, 1, 1);
        vertex(out, x1 + side.x, y1 + side.y, z1 + side.z, r, g, b, 1, 0);
        vertex(out, x1 - side.x, y1 - side.y, z1 - side.z, r, g, b, 0.5f, 0);
    }

    // light around the machine

    /** Soft light in front of every window, so the ring seems to shine through the glass. */
    public void halos(VertexConsumer out) {
        float strength = state.power * 0.42f * (1 + 2 * state.flash) * (1 - state.shake * 0.4f * hash(Mth.floor(state.time), 9, 1));
        if (strength <= 0.01f) {
            return;
        }
        for (int i = 0; i < COILS; i++) {
            float angle = (i + 0.5f) * TURN / COILS;
            float sin = Mth.sin(angle);
            float cos = Mth.cos(angle);
            glow(out, sin * 66 * PIXEL, 25 * PIXEL, -cos * 66 * PIXEL, sin, 0, -cos, cos * 19 * PIXEL, 0, sin * 19 * PIXEL, 0, 15 * PIXEL, 0, strength);
            glow(out, sin * 48 * PIXEL, 38 * PIXEL, -cos * 48 * PIXEL, 0, 1, 0, cos * 17 * PIXEL, 0, sin * 17 * PIXEL, -sin * 14 * PIXEL, 0, cos * 14 * PIXEL, strength);
        }
    }

    /** Round glow on a plane. Side points to the left and up to the upper edge as seen from the front. */
    private void glow(VertexConsumer out, float cx, float cy, float cz, float nx, float ny, float nz, float sx, float sy, float sz, float ux, float uy, float uz, float strength) {
        float ex = eye.x - cx;
        float ey = eye.y - cy;
        float ez = eye.z - cz;
        float facing = (ex * nx + ey * ny + ez * nz) / Math.max(0.001f, Mth.sqrt(ex * ex + ey * ey + ez * ez));
        if (facing <= 0.02f) {
            return;
        }
        float l = strength * Mth.sqrt(facing);
        float r = tint[0] * l;
        float g = tint[1] * l;
        float b = tint[2] * l;
        vertex(out, cx + sx - ux, cy + sy - uy, cz + sz - uz, r, g, b, 0, 1);
        vertex(out, cx - sx - ux, cy - sy - uy, cz - sz - uz, r, g, b, 0.5f, 1);
        vertex(out, cx - sx + ux, cy - sy + uy, cz - sz + uz, r, g, b, 0.5f, 0);
        vertex(out, cx + sx + ux, cy + sy + uy, cz + sz + uz, r, g, b, 0, 0);
    }

    /** The middle column lights up from below in waves. */
    public void solenoid(VertexConsumer out) {
        if (state.power <= 0.01f) {
            return;
        }
        float radius = 11.7f * PIXEL;
        float half = radius * (Mth.sqrt(2) - 1);
        for (int level = 0; level < 5; level++) {
            float wave = fraction(state.time * 0.03f - level * 0.2f);
            float l = state.power * (0.15f + 0.85f * (1 - wave) * (1 - wave));
            float low = (11 + level * 6 - 1.5f) * PIXEL;
            float high = low + 4 * PIXEL;
            for (int i = 0; i < 8; i++) {
                float sin = Mth.sin(i * TURN / 8);
                float cos = Mth.cos(i * TURN / 8);
                float lx = sin * radius + cos * half;
                float lz = -cos * radius + sin * half;
                float rx = sin * radius - cos * half;
                float rz = -cos * radius - sin * half;
                vertex(out, lx, low, lz, tint[0] * l, tint[1] * l, tint[2] * l, 0.5f, 0.5f);
                vertex(out, rx, low, rz, tint[0] * l, tint[1] * l, tint[2] * l, 0.5f, 0.5f);
                vertex(out, rx, high, rz, tint[0] * l, tint[1] * l, tint[2] * l, 1, 0.5f);
                vertex(out, lx, high, lz, tint[0] * l, tint[1] * l, tint[2] * l, 1, 0.5f);
            }
        }
    }

    /** Ring of light that runs outward after the ignition and after a collapse. */
    public void shockwave(VertexConsumer out) {
        if (state.flash <= 0.03f) {
            return;
        }
        float radius = 4.6f + (1 - state.flash) * 6;
        float half = 0.35f + 0.5f * (1 - state.flash);
        float l = state.flash * state.flash * 0.9f;
        int parts = 32;
        for (int i = 0; i < parts; i++) {
            float sin = Mth.sin(i * TURN / parts);
            float cos = Mth.cos(i * TURN / parts);
            float nextSin = Mth.sin((i + 1) * TURN / parts);
            float nextCos = Mth.cos((i + 1) * TURN / parts);
            for (int side = 0; side < 2; side++) {
                float a = side == 0 ? radius - half : radius + half;
                float c = side == 0 ? radius + half : radius - half;
                wave(out, sin, cos, a, l, 0.5f, 0);
                wave(out, sin, cos, c, l, 1, 0);
                wave(out, nextSin, nextCos, c, l, 1, 1);
                wave(out, nextSin, nextCos, a, l, 0.5f, 1);
            }
        }
    }

    private void wave(VertexConsumer out, float sin, float cos, float radius, float l, float u, float v) {
        vertex(out, sin * radius, HEIGHT, -cos * radius, Mth.lerp(0.4f, tint[0], 1) * l, Mth.lerp(0.4f, tint[1], 1) * l, l, u, v);
    }
}

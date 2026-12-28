package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.client.render.GlowRenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Untextured glowing shapes with coordinates in pixels. A core is drawn with depth, a halo only adds light, so the order of halos does not matter.
 * Halos are made of triangles because the render type wants them.
 */
final class GlowShapes {
    private static final float PIXEL = 1 / 16f;
    private static final float HALF_SIDE = Mth.PI / 8;

    private GlowShapes() {
    }

    static VertexConsumer core(MultiBufferSource buffers) {
        return buffers.getBuffer(RenderType.lightning());
    }

    static VertexConsumer halo(MultiBufferSource buffers) {
        return buffers.getBuffer(GlowRenderType.GLOW);
    }

    static int color(int rgb, float alpha) {
        return Math.round(Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb;
    }

    /** Four sided beam between two points. */
    static void beam(VertexConsumer buffer, boolean halo, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1, float width, int argb) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1e-4f) {
            return;
        }
        dx /= length;
        dy /= length;
        dz /= length;
        boolean steep = Math.abs(dy) > 0.9f;
        float sideX = steep ? 0 : -dz;
        float sideY = steep ? dz : 0;
        float sideZ = steep ? -dy : dx;
        float scale = width / 2 / Mth.sqrt(sideX * sideX + sideY * sideY + sideZ * sideZ);
        sideX *= scale;
        sideY *= scale;
        sideZ *= scale;
        float upX = sideY * dz - sideZ * dy;
        float upY = sideZ * dx - sideX * dz;
        float upZ = sideX * dy - sideY * dx;
        Matrix4f matrix = pose.last().pose();
        for (int side = 0; side < 4; side++) {
            float ax = sideX + upX;
            float ay = sideY + upY;
            float az = sideZ + upZ;
            float bx = sideX - upX;
            float by = sideY - upY;
            float bz = sideZ - upZ;
            quad(buffer, halo, matrix, argb, x0 + ax, y0 + ay, z0 + az, x0 + bx, y0 + by, z0 + bz, x1 + bx, y1 + by, z1 + bz, x1 + ax, y1 + ay, z1 + az);
            float lastX = sideX;
            float lastY = sideY;
            float lastZ = sideZ;
            sideX = -upX;
            sideY = -upY;
            sideZ = -upZ;
            upX = lastX;
            upY = lastY;
            upZ = lastZ;
        }
    }

    /** Flat rectangle that looks up. */
    static void spot(VertexConsumer buffer, boolean halo, PoseStack pose, float x, float y, float z, float width, float depth, int argb) {
        float w = width / 2;
        float d = depth / 2;
        quad(buffer, halo, pose.last().pose(), argb, x - w, y, z - d, x - w, y, z + d, x + w, y, z + d, x + w, y, z - d);
    }

    /** Upright rectangle that looks north. */
    static void panel(VertexConsumer buffer, boolean halo, PoseStack pose, float x0, float y0, float x1, float y1, float z, int argb) {
        quad(buffer, halo, pose.last().pose(), argb, x1, y1, z, x1, y0, z, x0, y0, z, x0, y1, z);
    }

    /** One side of an eight sided halo around the middle of the block, side 0 looks east. Radius is the distance to the flat side. */
    static void facet(VertexConsumer buffer, PoseStack pose, int side, float radius, float y0, float y1, int argb, boolean inside) {
        float corner = radius / Mth.cos(HALF_SIDE);
        float a = HALF_SIDE * (side * 2 - 1);
        float b = HALF_SIDE * (side * 2 + 1);
        float ax = 8 + Mth.cos(a) * corner;
        float az = 8 + Mth.sin(a) * corner;
        float bx = 8 + Mth.cos(b) * corner;
        float bz = 8 + Mth.sin(b) * corner;
        Matrix4f matrix = pose.last().pose();
        if (inside) {
            quad(buffer, true, matrix, argb, ax, y1, az, ax, y0, az, bx, y0, bz, bx, y1, bz);
        } else {
            quad(buffer, true, matrix, argb, bx, y1, bz, bx, y0, bz, ax, y0, az, ax, y1, az);
        }
    }

    private static void quad(VertexConsumer buffer, boolean triangles, Matrix4f matrix, int argb, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        vertex(buffer, matrix, ax, ay, az, argb);
        vertex(buffer, matrix, bx, by, bz, argb);
        vertex(buffer, matrix, cx, cy, cz, argb);
        if (triangles) {
            vertex(buffer, matrix, ax, ay, az, argb);
            vertex(buffer, matrix, cx, cy, cz, argb);
        }
        vertex(buffer, matrix, dx, dy, dz, argb);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, float z, int argb) {
        buffer.vertex(matrix, x * PIXEL, y * PIXEL, z * PIXEL).color(argb).endVertex();
    }

    /** Cheap random number from zero to one, always the same for the same input. */
    static float noise(int a, int b) {
        int value = a * 374761393 + b * 668265263;
        value = (value ^ value >>> 13) * 1274126177;
        return ((value ^ value >>> 16) & 0xFFFF) / 65535f;
    }

    /** The same from minus one to one. */
    static float jitter(int a, int b) {
        return noise(a, b) * 2 - 1;
    }
}

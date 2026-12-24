package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.Constants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws shapes that only add light to the picture. Positions are relative to a block entity, colours are cut off above 1. */
final class Glow {
    static final RenderType TYPE = RenderType.eyes(Constants.id("textures/effect/beam.png"));
    private static final float HALF = 0.5f;
    private static final float INSET = 1 / 256f;

    enum Sprite {
        SOFT(0, 0), FLARE(HALF, 0), WIRES(0, HALF), SOLID(HALF, HALF);

        private final float u;
        private final float v;

        Sprite(float u, float v) {
            this.u = u;
            this.v = v;
        }

        private float u(float at) {
            return u + INSET + (HALF - 2 * INSET) * at;
        }

        private float v(float at) {
            return v + INSET + (HALF - 2 * INSET) * at;
        }
    }

    /** Position of the camera. */
    final Vector3f eye;
    private final Vector3f look;
    private final VertexConsumer consumer;
    private final Matrix4f matrix;

    private final Vector3f side = new Vector3f();
    private final Vector3f up = new Vector3f();
    private final Vector3f view = new Vector3f();

    Glow(BlockEntity entity, PoseStack pose, MultiBufferSource buffers) {
        consumer = buffers.getBuffer(TYPE);
        matrix = pose.last().pose();
        Minecraft minecraft = Minecraft.getInstance();
        if (entity.getLevel() == minecraft.level) {
            Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
            BlockPos pos = entity.getBlockPos();
            eye = new Vector3f((float) (camera.x - pos.getX()), (float) (camera.y - pos.getY()), (float) (camera.z - pos.getZ()));
            look = minecraft.gameRenderer.getMainCamera().getLookVector();
        } else {
            // Ponder scenes and other previews look along the z axis of the screen.
            eye = new Matrix4f(matrix).invert().transformDirection(new Vector3f(0, 0, 1)).normalize(1000);
            look = null;
        }
    }

    /** True if a point is within the range and not behind the camera. */
    boolean sees(float x, float y, float z, float range) {
        if (look == null) {
            return true;
        }
        float ex = x - eye.x;
        float ey = y - eye.y;
        float ez = z - eye.z;
        return ex * ex + ey * ey + ez * ez < range * range && ex * look.x() + ey * look.y() + ez * look.z() > -2;
    }

    float distanceSquared(float x, float y, float z) {
        return look == null ? 0 : eye.distanceSquared(x, y, z);
    }

    void vertex(float x, float y, float z, float u, float v, float red, float green, float blue) {
        consumer.addVertex(matrix, x, y, z)
            .setColor(Mth.clamp(red, 0, 1), Mth.clamp(green, 0, 1), Mth.clamp(blue, 0, 1), 1)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT)
            .setNormal(0, 1, 0);
    }

    /** Same as vertex but with places inside of a sprite from 0 to 1. */
    void vertex(float x, float y, float z, Sprite sprite, float u, float v, float red, float green, float blue) {
        vertex(x, y, z, sprite.u(u), sprite.v(v), red, green, blue);
    }

    /** Flat picture that looks at the camera, moved toward it so walls of the machine do not cut it. */
    void sprite(Sprite sprite, float x, float y, float z, float size, float toCamera, float red, float green, float blue) {
        view.set(eye.x - x, eye.y - y, eye.z - z).normalize();
        side.set(view.z, 0, -view.x);
        if (side.lengthSquared() < 1e-6f) {
            side.set(1, 0, 0);
        }
        side.normalize(size);
        view.cross(side, up);
        float cx = x + view.x * toCamera;
        float cy = y + view.y * toCamera;
        float cz = z + view.z * toCamera;
        vertex(cx - side.x + up.x, cy - side.y + up.y, cz - side.z + up.z, sprite, 0, 0, red, green, blue);
        vertex(cx - side.x - up.x, cy - side.y - up.y, cz - side.z - up.z, sprite, 0, 1, red, green, blue);
        vertex(cx + side.x - up.x, cy + side.y - up.y, cz + side.z - up.z, sprite, 1, 1, red, green, blue);
        vertex(cx + side.x + up.x, cy + side.y + up.y, cz + side.z + up.z, sprite, 1, 0, red, green, blue);
    }

    /** Soft strip between two points that turns to the camera. */
    void strip(float ax, float ay, float az, float bx, float by, float bz, float half, float red, float green, float blue) {
        side.set(bx - ax, by - ay, bz - az).cross(eye.x - (ax + bx) / 2, eye.y - (ay + by) / 2, eye.z - (az + bz) / 2);
        if (side.lengthSquared() < 1e-9f) {
            return;
        }
        side.normalize(half);
        vertex(ax + side.x, ay + side.y, az + side.z, Sprite.SOFT, HALF, 0, red, green, blue);
        vertex(bx + side.x, by + side.y, bz + side.z, Sprite.SOFT, HALF, 0, red, green, blue);
        vertex(bx - side.x, by - side.y, bz - side.z, Sprite.SOFT, HALF, 1, red, green, blue);
        vertex(ax - side.x, ay - side.y, az - side.z, Sprite.SOFT, HALF, 1, red, green, blue);
    }

    /** Ring with soft edges around a point, visible from both sides. U and v span its plane and have to be unit vectors. */
    void ring(float x, float y, float z, Vector3f u, Vector3f v, float radius, float thickness, float red, float green, float blue) {
        int parts = 40;
        float inner = Math.max(0, radius - thickness);
        float outer = radius + thickness * 0.5f;
        for (int i = 0; i < parts; i++) {
            float a = i * Mth.TWO_PI / parts;
            float b = (i + 1) * Mth.TWO_PI / parts;
            for (boolean back : new boolean[]{false, true}) {
                float from = back ? b : a;
                float to = back ? a : b;
                ringVertex(x, y, z, u, v, from, inner, 0, red, green, blue);
                ringVertex(x, y, z, u, v, from, outer, 1, red, green, blue);
                ringVertex(x, y, z, u, v, to, outer, 1, red, green, blue);
                ringVertex(x, y, z, u, v, to, inner, 0, red, green, blue);
            }
        }
    }

    private void ringVertex(float x, float y, float z, Vector3f u, Vector3f v, float angle, float radius, float across, float red, float green, float blue) {
        float cos = Mth.cos(angle) * radius;
        float sin = Mth.sin(angle) * radius;
        vertex(x + u.x * cos + v.x * sin, y + u.y * cos + v.y * sin, z + u.z * cos + v.z * sin, Sprite.SOFT, HALF, across, red, green, blue);
    }
}

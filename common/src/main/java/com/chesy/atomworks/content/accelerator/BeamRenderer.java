package com.chesy.atomworks.content.accelerator;

import net.minecraft.util.Mth;

/** Draws the light of a running ring: glowing windows, warm coils, a halo around the pipes and light on the floor. */
final class BeamRenderer {
    static final float RANGE = 72;
    private static final float DETAIL_RANGE = 22;
    private static final int STEPS = BeamTrack.STEPS;
    private static final float PIXEL = 1 / 16f;
    private static final float DIAGONAL = Mth.SQRT_OF_TWO / 2;

    private static final float HALO = 0.7f;
    private static final float HALO_POWER = 0.8f;
    private static final float BLOOM = 0.5f;
    private static final float BLOOM_POWER = 0.22f;
    private static final float FLOOR = 1.15f;
    private static final float FLOOR_POWER = 0.42f;
    private static final float COIL_POWER = 0.55f;
    private static final float FLARE_FORWARD = 0.72f;

    private final BeamTrack track;
    private final BeamLight light;
    private final Glow glow;
    private final float[] red = new float[STEPS + 1];
    private final float[] green = new float[STEPS + 1];
    private final float[] blue = new float[STEPS + 1];
    private final float[] core = new float[STEPS + 1];
    private final float[] sideX = new float[STEPS + 1];
    private final float[] sideY = new float[STEPS + 1];
    private final float[] sideZ = new float[STEPS + 1];
    private final float[] nearX = new float[STEPS + 1];
    private final float[] nearY = new float[STEPS + 1];
    private final float[] nearZ = new float[STEPS + 1];

    BeamRenderer(BeamTrack track, BeamLight light, Glow glow) {
        this.track = track;
        this.light = light;
        this.glow = glow;
    }

    void render() {
        for (int i = 0; i < track.ring.size(); i++) {
            int middle = BeamTrack.index(i, STEPS / 2);
            if (!glow.sees(track.x[middle], track.y[middle], track.z[middle], RANGE)) {
                continue;
            }
            boolean detailed = glow.distanceSquared(track.x[middle], track.y[middle], track.z[middle]) < DETAIL_RANGE * DETAIL_RANGE;
            prepare(i);
            int stride = detailed ? 1 : 2;
            if (track.floor[i]) {
                floor(i, stride);
            }
            BeamRing.Kind kind = track.ring.kind(i);
            if (kind == BeamRing.Kind.PIPE) {
                pipe(i, detailed);
            } else if (kind == BeamRing.Kind.MAGNET || kind == BeamRing.Kind.COLD_MAGNET) {
                window(i, 0, 7.65f, 1, stride);
                window(i, 2, 7.65f, 1, stride);
            }
            halo(i, stride, HALO, HALO_POWER, 0);
            halo(i, stride, BLOOM, BLOOM_POWER, kind == BeamRing.Kind.PIPE ? 0.34f : 0.46f);
        }
        for (int bunch = 0; bunch < light.bunches; bunch++) {
            head(bunch);
        }
    }

    /** Colours and directions to the camera for all points of a block. */
    private void prepare(int cell) {
        for (int j = 0; j <= STEPS; j++) {
            light.at(cell + j / (float) STEPS);
            red[j] = light.red;
            green[j] = light.green;
            blue[j] = light.blue;
            core[j] = light.core;
            int at = BeamTrack.index(cell, j);
            float vx = glow.eye.x - track.x[at];
            float vy = glow.eye.y - track.y[at];
            float vz = glow.eye.z - track.z[at];
            float length = Mth.invSqrt(vx * vx + vy * vy + vz * vz);
            nearX[j] = vx *= length;
            nearY[j] = vy *= length;
            nearZ[j] = vz *= length;
            float dx = track.dx[at];
            float dz = track.dz[at];
            float sx = -dz * vy;
            float sy = dz * vx - dx * vz;
            float sz = dx * vy;
            length = Mth.invSqrt(Math.max(1e-6f, sx * sx + sy * sy + sz * sz));
            sideX[j] = sx * length;
            sideY[j] = sy * length;
            sideZ[j] = sz * length;
        }
    }

    /** Strip that always turns to the camera. Moved forward it shines over the pipe, otherwise the pipe covers its middle. */
    private void halo(int cell, int stride, float width, float power, float forward) {
        for (int j = 0; j < STEPS; j += stride) {
            int k = j + stride;
            haloVertex(cell, j, width, 0, power, forward);
            haloVertex(cell, k, width, 0, power, forward);
            haloVertex(cell, k, -width, 1, power, forward);
            haloVertex(cell, j, -width, 1, power, forward);
        }
    }

    private void haloVertex(int cell, int j, float width, float across, float power, float forward) {
        int at = BeamTrack.index(cell, j);
        glow.vertex(track.x[at] + sideX[j] * width + nearX[j] * forward, track.y[at] + sideY[j] * width + nearY[j] * forward, track.z[at] + sideZ[j] * width + nearZ[j] * forward,
            Glow.Sprite.SOFT, 0.5f, across, red[j] * power, green[j] * power, blue[j] * power);
    }

    /** Light on the floor. In a corner the inner edge ends at the pivot, otherwise the strips would overlap there. */
    private void floor(int cell, int stride) {
        float left = track.turn[cell] > 0 ? 0.5f : FLOOR;
        float right = track.turn[cell] < 0 ? 0.5f : FLOOR;
        for (int j = 0; j < STEPS; j += stride) {
            int k = j + stride;
            floorVertex(cell, j, left);
            floorVertex(cell, k == STEPS && track.turn[cell] == 0 ? STEPS : k, left);
            floorVertex(cell, k, -right);
            floorVertex(cell, j, -right);
        }
    }

    private void floorVertex(int cell, int j, float width) {
        int at = BeamTrack.index(cell, j);
        glow.vertex(track.x[at] + track.dz[at] * width, track.y[at] - 0.485f, track.z[at] - track.dx[at] * width,
            Glow.Sprite.SOFT, 0.5f, 0.5f - 0.5f * width / FLOOR, red[j] * FLOOR_POWER, green[j] * FLOOR_POWER, blue[j] * FLOOR_POWER);
    }

    private void pipe(int cell, boolean detailed) {
        if (track.turn[cell] != 0) {
            bend(cell);
            return;
        }
        for (int face = 0; face < 3; face++) {
            window(cell, face, 2.37f, 0.95f, detailed ? 1 : 2);
        }
        if (detailed) {
            coil(cell, 1.5f, 4.5f, 0, 1);
            coil(cell, 11.5f, 14.5f, 3, 4);
        }
    }

    /** Lights up a window of a straight block between pixel 5 and 11. Face 0 is the left side, 1 the top and 2 the right side. */
    private void window(int cell, int face, float reach, float half, int stride) {
        int at = BeamTrack.index(cell, STEPS / 2);
        float dx = track.dx[at];
        float dz = track.dz[at];
        float nx = face == 1 ? 0 : face == 0 ? dz : -dz;
        float nz = face == 1 ? 0 : face == 0 ? -dx : dx;
        float ny = face == 1 ? 1 : 0;
        float wx = (ny * dz) * half * PIXEL;
        float wy = (nz * dx - nx * dz) * half * PIXEL;
        float wz = (-ny * dx) * half * PIXEL;
        float x = track.x[at] + nx * reach * PIXEL;
        float y = track.y[at] + ny * reach * PIXEL;
        float z = track.z[at] + nz * reach * PIXEL;
        for (int j = 0; j < STEPS; j += stride) {
            int k = j + stride;
            float from = (j / (float) STEPS - 0.5f) * 6 * PIXEL;
            float to = (k / (float) STEPS - 0.5f) * 6 * PIXEL;
            lit(x + dx * from - wx, y - wy, z + dz * from - wz, j);
            lit(x + dx * to - wx, y - wy, z + dz * to - wz, k);
            lit(x + dx * to + wx, y + wy, z + dz * to + wz, k);
            lit(x + dx * from + wx, y + wy, z + dz * from + wz, j);
        }
    }

    private void lit(float x, float y, float z, int j) {
        float white = core[j];
        glow.vertex(x, y, z, Glow.Sprite.SOLID, 0.5f, 0.5f, red[j] * 1.1f + white, green[j] * 1.1f + white, blue[j] * 1.1f + white);
    }

    /** The window of a corner piece is on its outer side. */
    private void bend(int cell) {
        int at = BeamTrack.index(cell, STEPS / 2);
        float dx = track.dx[at];
        float dz = track.dz[at];
        float out = -track.turn[cell];
        float x = track.x[at] + dz * out * 1.87f * PIXEL;
        float z = track.z[at] - dx * out * 1.87f * PIXEL;
        float half = 0.6f * PIXEL * out;
        for (int j = 0; j < STEPS; j++) {
            float from = (j / (float) STEPS - 0.5f) * 6.4f * PIXEL;
            float to = ((j + 1) / (float) STEPS - 0.5f) * 6.4f * PIXEL;
            lit(x + dx * from, track.y[at] + half, z + dz * from, j);
            lit(x + dx * to, track.y[at] + half, z + dz * to, j + 1);
            lit(x + dx * to, track.y[at] - half, z + dz * to, j + 1);
            lit(x + dx * from, track.y[at] - half, z + dz * from, j);
        }
    }

    /** Light on the five visible sides of a copper coil, the windings stay readable. */
    private void coil(int cell, float from, float to, int first, int second) {
        int at = BeamTrack.index(cell, STEPS / 2);
        float dx = track.dx[at];
        float dz = track.dz[at];
        float a = (from - 8) * PIXEL;
        float b = (to - 8) * PIXEL;
        float reach = 4.26f * PIXEL;
        float half = 4.2f * (Mth.SQRT_OF_TWO - 1) * PIXEL;
        float warm = 0.16f * light.level;
        for (int side = -2; side <= 2; side++) {
            float ny = side == 0 ? 1 : Math.abs(side) == 1 ? DIAGONAL : 0;
            float across = side == 0 ? 0 : (Math.abs(side) == 1 ? DIAGONAL : 1) * Math.signum(side);
            float nx = dz * across;
            float nz = -dx * across;
            float wx = ny * dz * half;
            float wy = (nz * dx - nx * dz) * half;
            float wz = -ny * dx * half;
            float x = track.x[at] + nx * reach;
            float y = track.y[at] + ny * reach;
            float z = track.z[at] + nz * reach;
            wire(x + dx * a - wx, y - wy, z + dz * a - wz, 0, first, warm);
            wire(x + dx * b - wx, y - wy, z + dz * b - wz, 1, second, warm);
            wire(x + dx * b + wx, y + wy, z + dz * b + wz, 1, second, warm);
            wire(x + dx * a + wx, y + wy, z + dz * a + wz, 0, first, warm);
        }
    }

    private void wire(float x, float y, float z, float along, int j, float warm) {
        glow.vertex(x, y, z, Glow.Sprite.WIRES, along, 0.5f, red[j] * COIL_POWER + warm, green[j] * COIL_POWER + warm * 0.3f, blue[j] * COIL_POWER + warm * 0.22f);
    }

    /** Star at the front of a bunch. */
    private void head(int bunch) {
        float place = light.position(bunch);
        int cell = Math.min(track.ring.size() - 1, (int) place);
        float step = (place - cell) * STEPS;
        int j = Math.min(STEPS - 1, (int) step);
        float t = step - j;
        int a = BeamTrack.index(cell, j);
        float x = Mth.lerp(t, track.x[a], track.x[a + 1]);
        float y = track.y[a];
        float z = Mth.lerp(t, track.z[a], track.z[a + 1]);
        if (!glow.sees(x, y, z, RANGE)) {
            return;
        }
        float[] color = BeamLight.color(bunch);
        float soft = 0.5f * (0.4f + 0.6f * light.level);
        float star = 0.3f + 0.7f * light.level;
        glow.sprite(Glow.Sprite.SOFT, x, y, z, 0.45f, FLARE_FORWARD, color[0] * soft, color[1] * soft, color[2] * soft);
        glow.sprite(Glow.Sprite.FLARE, x, y, z, 0.5f, FLARE_FORWARD, (color[0] * 0.45f + 0.55f) * star, (color[1] * 0.45f + 0.55f) * star, (color[2] * 0.45f + 0.55f) * star);
    }
}

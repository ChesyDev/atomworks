package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.content.equipment.FluidRelease;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Flammable gas that hangs in the air. It thins out within seconds outside and stays much longer in a closed space. A flame sets all of it off. */
public final class GasClouds {
    private static final int INTERVAL = 10;
    private static final float MERGE_RANGE = 3;
    private static final float LARGEST = 8000;
    /** A leaking pipe adds only a little at a time, so this has to be small. */
    private static final float SMALLEST = 10;
    /** Less gas than this only burns. */
    private static final float EXPLOSIVE = 200;
    private static final float OPEN = 0.9F;
    private static final float CLOSED = 0.985F;
    private static final int WALL_RANGE = 5;

    private static final Map<ServerLevel, List<Cloud>> CLOUDS = new HashMap<>();

    private static final class Cloud {
        private Vec3 pos;
        private float amount;
        private final Fluid fluid;
        private boolean lit;

        private Cloud(Vec3 pos, Fluid fluid) {
            this.pos = pos;
            this.fluid = fluid;
        }

        private AABB area() {
            double size = 1 + Math.cbrt(amount / 1000);
            return new AABB(pos, pos).inflate(size);
        }
    }

    private GasClouds() {
    }

    public static void clear() {
        CLOUDS.clear();
    }

    /** Gas in mB that comes out at a place without a flame. */
    public static void add(ServerLevel level, Vec3 pos, Fluid fluid, float amount) {
        List<Cloud> clouds = CLOUDS.computeIfAbsent(level, key -> new ArrayList<>());
        Cloud cloud = null;
        for (Cloud other : clouds) {
            if (other.pos.closerThan(pos, MERGE_RANGE)) {
                cloud = other;
                break;
            }
        }
        if (cloud == null) {
            cloud = new Cloud(pos, fluid);
            clouds.add(cloud);
        }
        cloud.pos = cloud.pos.lerp(pos, amount / (cloud.amount + amount));
        cloud.amount = Math.min(LARGEST, cloud.amount + amount);
    }

    public static float amountAt(ServerLevel level, Vec3 pos) {
        float amount = 0;
        for (Cloud cloud : CLOUDS.getOrDefault(level, List.of())) {
            if (cloud.area().contains(pos)) {
                amount += cloud.amount;
            }
        }
        return amount;
    }

    /** Fresh gas met a flame. The jet itself only burns, but it lights every cloud it reaches. */
    public static void light(ServerLevel level, AABB area) {
        for (Cloud cloud : CLOUDS.getOrDefault(level, List.of())) {
            cloud.lit |= cloud.area().intersects(area);
        }
    }

    public static void tick(MinecraftServer server) {
        if (CLOUDS.isEmpty() || server.getTickCount() % INTERVAL != 0) {
            return;
        }
        for (ServerLevel level : List.copyOf(CLOUDS.keySet())) {
            List<Cloud> clouds = CLOUDS.get(level);
            for (Cloud cloud : List.copyOf(clouds)) {
                if (!level.isLoaded(BlockPos.containing(cloud.pos))) {
                    clouds.remove(cloud);
                } else if (cloud.lit || FluidRelease.hasFlame(level, cloud.area())) {
                    clouds.remove(cloud);
                    ignite(level, cloud);
                } else {
                    thin(level, cloud, clouds);
                }
            }
            if (clouds.isEmpty()) {
                CLOUDS.remove(level);
            }
        }
    }

    private static void thin(ServerLevel level, Cloud cloud, List<Cloud> clouds) {
        boolean closed = isClosed(level, BlockPos.containing(cloud.pos));
        cloud.amount *= closed ? CLOSED : OPEN;
        if (cloud.amount < SMALLEST) {
            clouds.remove(cloud);
        } else if (closed && step(level) % 4 == 0) {
            FluidRelease.puff(level, cloud.pos, Vec3.ZERO, cloud.fluid, (int) Math.min(80, cloud.amount / 10));
        }
    }

    private static int step(ServerLevel level) {
        return level.getServer().getTickCount() / INTERVAL;
    }

    /** Walls on all six sides within a few blocks. */
    private static boolean isClosed(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            boolean wall = false;
            for (int i = 0; i <= WALL_RANGE && !wall; i++) {
                BlockPos at = pos.relative(side, i);
                wall = level.getBlockState(at).isFaceSturdy(level, at, side.getOpposite());
            }
            if (!wall) {
                return false;
            }
        }
        return true;
    }

    private static void ignite(ServerLevel level, Cloud cloud) {
        AABB area = cloud.area();
        FluidRelease.flash(level, area, Math.min(1, cloud.amount / 1000));
        if (cloud.amount >= EXPLOSIVE) {
            Blasts.explode(level, cloud.pos, explosion(cloud.amount));
        }
        light(level, area.inflate(1));
    }

    static float explosion(float amount) {
        return Math.min(4, 1.2F * (float) Math.cbrt(amount / 250));
    }
}

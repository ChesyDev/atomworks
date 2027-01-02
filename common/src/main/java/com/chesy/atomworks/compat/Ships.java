package com.chesy.atomworks.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Blocks of a moving ship are stored far away from the place where the player sees them. This finds the real places.
 * Without a mod for ships every place stays as it is.
 */
public class Ships {
    public static Ships instance = new Ships();

    /** Where the player sees a point of a ship. */
    public Vec3 toWorld(Level level, Vec3 pos) {
        return pos;
    }

    /** Where a visible point is from the view of the ship that holds the block. */
    public Vec3 toShip(Level level, BlockPos block, Vec3 pos) {
        return pos;
    }

    /** The point itself and the same point from the view of every ship close to it. */
    public List<Vec3> around(Level level, Vec3 pos, double range) {
        return List.of(pos);
    }

    public final BlockPos toWorld(Level level, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        Vec3 moved = toWorld(level, center);
        return moved == center ? pos : BlockPos.containing(moved);
    }

    public final AABB toWorld(Level level, AABB area) {
        Vec3 center = area.getCenter();
        Vec3 moved = toWorld(level, center);
        return moved == center ? area : area.move(moved.subtract(center));
    }
}

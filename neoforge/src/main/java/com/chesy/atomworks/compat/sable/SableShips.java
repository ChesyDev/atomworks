package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.compat.Ships;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class SableShips extends Ships {
    @Override
    public Vec3 toWorld(Level level, Vec3 pos) {
        SubLevelAccess ship = SableCompanion.INSTANCE.getContaining(level, pos);
        return ship == null ? pos : ship.logicalPose().transformPosition(pos);
    }

    @Override
    public Vec3 toShip(Level level, BlockPos block, Vec3 pos) {
        SubLevelAccess ship = SableCompanion.INSTANCE.getContaining(level, block);
        return ship == null ? pos : ship.logicalPose().transformPositionInverse(pos);
    }

    @Override
    public List<Vec3> around(Level level, Vec3 pos, double range) {
        List<Vec3> places = new ArrayList<>(List.of(pos));
        BoundingBox3d area = new BoundingBox3d(pos.x - range, pos.y - range, pos.z - range, pos.x + range, pos.y + range, pos.z + range);
        for (SubLevelAccess ship : SableCompanion.INSTANCE.getAllIntersecting(level, area)) {
            places.add(ship.logicalPose().transformPositionInverse(pos));
        }
        return places;
    }
}

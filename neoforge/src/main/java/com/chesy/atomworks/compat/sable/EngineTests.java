package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.compat.Ships;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.registry.ModFluids;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Game tests that build real ships, they only run together with Sable. */
final class EngineTests {
    private static final BlockPos BASE = new BlockPos(3, 3, 3);

    private EngineTests() {
    }

    static void init() {
        ModGameTests.add("rocket_engine_lifts", 300, EngineTests::lifts);
        ModGameTests.add("rocket_engine_dry", 100, EngineTests::dry);
    }

    private static EngineBlockEntity build(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(BASE, BASE.offset(2, 0, 2))) {
            helper.setBlock(pos, Blocks.IRON_BLOCK);
        }
        helper.setBlock(BASE.offset(1, 1, 1), Blocks.REDSTONE_BLOCK);
        helper.setBlock(BASE.offset(1, 0, 1), SableContent.ROCKET_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.DOWN));
        return helper.getBlockEntity(BASE.offset(1, 0, 1));
    }

    private static void fuel(EngineBlockEntity engine) {
        engine.tanks().get(0).set(ModFluids.get("liquid_hydrogen"), 8000);
        engine.tanks().get(1).set(ModFluids.get("liquid_oxygen"), 8000);
    }

    private static void lifts(GameTestHelper helper) {
        fuel(build(helper));
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(BASE, BASE.offset(2, 1, 2))) {
            if (!helper.getBlockState(pos).isAir()) {
                blocks.add(helper.absolutePos(pos));
            }
        }
        BlockPos anchor = helper.absolutePos(BASE);
        BlockPos end = helper.absolutePos(BASE.offset(2, 1, 2));
        ServerSubLevel ship = SubLevelAssemblyHelper.assembleBlocks(helper.getLevel(), anchor, blocks, new BoundingBox3i(
            Math.min(anchor.getX(), end.getX()), anchor.getY(), Math.min(anchor.getZ(), end.getZ()), Math.max(anchor.getX(), end.getX()), end.getY(), Math.max(anchor.getZ(), end.getZ())));
        double start = ship.logicalPose().position().y();
        helper.succeedWhen(() -> {
            double height = ship.logicalPose().position().y() - start;
            helper.assertTrue(height > 2, "The ship is only " + height + " blocks higher");
            Vec3 center = new Vec3(ship.logicalPose().position().x(), ship.logicalPose().position().y(), ship.logicalPose().position().z());
            helper.assertTrue(Ships.instance.around(helper.getLevel(), center, 3).size() > 1, "The ship was not found");
        });
    }

    private static void dry(GameTestHelper helper) {
        EngineBlockEntity engine = build(helper);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(engine.thrust() == 0 && engine.problem() != null, "Runs without fuel");
            fuel(engine);
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(engine.thrust() == RocketEngineBlockEntity.THRUST, "Thrust is " + engine.thrust());
            helper.succeed();
        });
    }
}

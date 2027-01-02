package com.chesy.atomworks.content.power;

import com.chesy.atomworks.gametest.ModGameTests;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

/** Game tests of the steam turbine. */
final class SteamTests {
    private static final BlockPos START = new BlockPos(1, 2, 4);

    private SteamTests() {
    }

    static void init() {
        ModGameTests.add("steam_turbine_row", 300, SteamTests::row);
        ModGameTests.add("steam_turbine_single", 300, SteamTests::single);
        ModGameTests.add("steam_turbine_redstone", 300, SteamTests::redstone);
        ModGameTests.add("steam_turbine_split", 300, SteamTests::split);
    }

    private static SteamTurbineBlockEntity build(GameTestHelper helper, int stages) {
        for (int i = 0; i < stages; i++) {
            helper.setBlock(START.east(i), PowerContent.STEAM_TURBINE.get().defaultBlockState().setValue(SteamTurbineBlock.HORIZONTAL_AXIS, Direction.Axis.X));
        }
        return helper.getBlockEntity(START);
    }

    private static void feed(SteamTurbineBlockEntity turbine) {
        turbine.steam().set(SteamTurbineBlockEntity.live(), turbine.steam().capacity());
    }

    private static void row(GameTestHelper helper) {
        SteamTurbineBlockEntity turbine = build(helper, 7);
        feed(turbine);
        helper.onEachTick(() -> {
            if (turbine.steam().amount() < 4000) {
                feed(turbine);
            }
            turbine.exhaust().remove(turbine.exhaust().amount(), false);
        });
        int full = SteamTurbineBlockEntity.MAX_FLOW * SteamTurbineBlockEntity.UNITS_PER_FLOW;
        helper.succeedWhen(() -> {
            helper.assertTrue(turbine.stages() == 7, "Found " + turbine.stages() + " stages");
            helper.assertTrue(turbine.output() > full * 0.9f, "Only " + turbine.output() + " of " + full);
            KineticBlockEntity end = helper.getBlockEntity(START.east(6));
            helper.assertTrue(Math.abs(end.getSpeed()) == SteamTurbineBlockEntity.RPM, "The last stage turns with " + end.getSpeed());
            float capacity = end.getOrCreateNetwork().calculateCapacity();
            helper.assertTrue(Math.abs(capacity - turbine.output()) < 2, "The network has " + capacity + " of " + turbine.output());
        });
    }

    private static void single(GameTestHelper helper) {
        SteamTurbineBlockEntity turbine = build(helper, 1);
        turbine.steam().set(SteamTurbineBlockEntity.live(), 1000);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(turbine.output() > 0, "No output"))
            .thenWaitUntil(() -> helper.assertTrue(turbine.steam().amount() < 40, "Steam is left"))
            .thenExecuteAfter(40, () -> {
                helper.assertTrue(turbine.exhaust().amount() + turbine.steam().amount() == 1000, "Lost steam, " + turbine.exhaust().amount() + " mB came out");
                helper.assertTrue(turbine.output() == 0, "Runs without steam");
            })
            .thenSucceed();
    }

    private static void redstone(GameTestHelper helper) {
        SteamTurbineBlockEntity turbine = build(helper, 3);
        helper.setBlock(START.east(2).above(), Blocks.REDSTONE_BLOCK);
        feed(turbine);
        helper.startSequence()
            .thenExecuteAfter(60, () -> {
                helper.assertTrue(turbine.output() == 0 && turbine.steam().amount() == turbine.steam().capacity(), "Runs with redstone");
                helper.setBlock(START.east(2).above(), Blocks.AIR);
            })
            .thenWaitUntil(() -> helper.assertTrue(turbine.output() > 0, "Did not start again"))
            .thenSucceed();
    }

    private static void split(GameTestHelper helper) {
        SteamTurbineBlockEntity turbine = build(helper, 4);
        feed(turbine);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(turbine.stages() == 4 && turbine.output() > 0, "Not running"))
            .thenExecute(() -> helper.setBlock(START.east(2), Blocks.AIR))
            .thenWaitUntil(() -> {
                SteamTurbineBlockEntity rest = helper.getBlockEntity(START.east(3));
                helper.assertTrue(turbine.stages() == 2 && rest.first() == rest && rest.stages() == 1, "The row was not split");
            })
            .thenSucceed();
    }
}

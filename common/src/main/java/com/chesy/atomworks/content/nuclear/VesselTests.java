package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModItems;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Game tests of the reactor vessel, spent fuel, the breeding blanket, xenon and boil off. */
final class VesselTests {
    private static final BlockPos CORNER = new BlockPos(2, 2, 2);
    private static final BlockPos CONTROLLER = CORNER.offset(2, 2, 0);
    private static final BlockPos PORT = CORNER.offset(0, 2, 2);
    private static final BlockPos CORE = CORNER.offset(2, 1, 2);
    private static final BlockPos RACK = new BlockPos(4, 2, 4);

    private VesselTests() {
    }

    static void init() {
        ModGameTests.add("vessel_steam", 400, VesselTests::steam);
        ModGameTests.add("vessel_problems", 400, VesselTests::problems);
        ModGameTests.add("vessel_scram", 400, VesselTests::scram);
        ModGameTests.add("vessel_port_items", 200, VesselTests::portItems);
        ModGameTests.add("vessel_balance", 20, VesselTests::balance);
        ModGameTests.add("spent_fuel_rack", 300, VesselTests::rack);
        ModGameTests.add("breeding_blanket", 300, VesselTests::blanket);
        ModGameTests.add("reactor_xenon", 20, VesselTests::xenon);
        ModGameTests.add("boil_off", 40, VesselTests::boilOff);
        ModGameTests.add("boil_off_caught", 40, VesselTests::boilOffCaught);
    }

    private static ReactorControllerBlockEntity build(GameTestHelper helper, int cores) {
        for (BlockPos pos : BlockPos.betweenClosed(CORNER, CORNER.offset(4, 4, 4))) {
            int x = pos.getX() - CORNER.getX(), y = pos.getY() - CORNER.getY(), z = pos.getZ() - CORNER.getZ();
            if (x == 0 || x == 4 || y == 0 || y == 4 || z == 0 || z == 4) {
                helper.setBlock(pos, NuclearContent.REACTOR_CASING.get());
            }
        }
        helper.setBlock(CONTROLLER, NuclearContent.REACTOR_CONTROLLER.get().defaultBlockState().setValue(ReactorControllerBlock.FACING, Direction.NORTH));
        helper.setBlock(PORT, NuclearContent.REACTOR_PORT.get());
        for (int i = 0; i < cores; i++) {
            helper.setBlock(CORE.above(i), NuclearContent.FISSION_CORE.get());
        }
        return helper.getBlockEntity(CONTROLLER);
    }

    private static void steam(GameTestHelper helper) {
        ReactorControllerBlockEntity controller = build(helper, 2);
        controller.water().set(Fluids.WATER, 20000);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(controller.isFormed() && controller.coreCount() == 2, "Status " + controller.status()))
            .thenExecute(() -> {
                for (int i = 0; i < 2; i++) {
                    FissionCoreBlockEntity core = helper.getBlockEntity(CORE.above(i));
                    core.inventory().setItem(FissionCoreBlockEntity.FUEL, ModItems.stack("uranium_fuel_rod").copyWithCount(4));
                    core.setTemperature(600);
                }
            })
            .thenWaitUntil(() -> helper.assertTrue(controller.steam().amount() > 1000, "Only " + controller.steam().amount() + " mB of steam"))
            .thenExecute(() -> {
                int water = 20000 - controller.water().amount();
                helper.assertTrue(water * ReactorRules.STEAM_PER_WATER == controller.steam().amount(), water + " mB of water made " + controller.steam().amount() + " mB of steam");
                BlockPos port = helper.absolutePos(PORT);
                int taken = Services.STORAGE.drainTank(helper.getLevel(), port, ModFluids.get("steam"), 500);
                helper.assertTrue(taken == 500, "The port gave " + taken + " mB of steam");
                int given = Services.STORAGE.fillTank(helper.getLevel(), port, Fluids.WATER, 500);
                helper.assertTrue(given == 500, "The port took " + given + " mB of water");
            })
            .thenSucceed();
    }

    private static void problems(GameTestHelper helper) {
        ReactorControllerBlockEntity controller = build(helper, 1);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(controller.isFormed(), "Status " + controller.status()))
            .thenExecute(() -> {
                helper.assertBlockProperty(CONTROLLER, ReactorControllerBlock.FORMED, true);
                helper.assertBlockProperty(PORT, ReactorPortBlock.CONNECTED, true);
                helper.setBlock(CORNER, Blocks.DIRT);
                controller.scan();
                helper.assertTrue(controller.status() == ReactorControllerBlockEntity.Status.WALL_MISSING && helper.absolutePos(CORNER).equals(controller.problem()), "Status " + controller.status());
                helper.setBlock(CORNER, NuclearContent.REACTOR_CONTROLLER.get());
                controller.scan();
                helper.assertTrue(controller.status() == ReactorControllerBlockEntity.Status.SECOND_CONTROLLER, "Status " + controller.status());
            })
            .thenWaitUntil(() -> helper.assertBlockProperty(PORT, ReactorPortBlock.CONNECTED, false))
            .thenExecute(() -> {
                helper.setBlock(CORNER, NuclearContent.REACTOR_CASING.get());
                helper.setBlock(CORE, Blocks.AIR);
                controller.scan();
                helper.assertTrue(controller.status() == ReactorControllerBlockEntity.Status.NO_CORES, "Status " + controller.status());
            })
            .thenSucceed();
    }

    /** A dry vessel gets hot until the rods fall, the rest of the heat must not melt it. */
    private static void scram(GameTestHelper helper) {
        ReactorControllerBlockEntity controller = build(helper, 1);
        FissionCoreBlockEntity core = helper.getBlockEntity(CORE);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(controller.isFormed(), "Status " + controller.status()))
            .thenExecute(() -> {
                core.inventory().setItem(FissionCoreBlockEntity.FUEL, ModItems.stack("uranium_fuel_rod").copyWithCount(4));
                core.setTemperature(1050);
            })
            .thenWaitUntil(() -> helper.assertTrue(controller.isScrammed(), "No emergency stop"))
            .thenWaitUntil(() -> helper.assertTrue(core.flux() == 0, "Flux is still " + core.flux()))
            .thenSucceed();
    }

    private static void portItems(GameTestHelper helper) {
        ReactorControllerBlockEntity controller = build(helper, 2);
        ReactorPortBlockEntity port = helper.getBlockEntity(PORT);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(port.controller() == controller, "Port is not connected"))
            .thenExecute(() -> {
                var items = port.getItems(null);
                helper.assertTrue(items.getContainerSize() == 8, "The port has " + items.getContainerSize() + " slots");
                items.setItem(0, ModItems.stack("uranium_fuel_rod"));
                helper.assertTrue(!items.canPlaceItem(0, ModItems.stack("uranium_fuel_rod")) && items.canPlaceItem(4, ModItems.stack("uranium_fuel_rod")), "Rods are not spread");
                items.setItem(FissionCoreBlockEntity.SPENT, ModItems.stack("hot_spent_fuel_rod"));
                helper.assertTrue(items.canTakeItemThroughFace(FissionCoreBlockEntity.SPENT, items.getItem(FissionCoreBlockEntity.SPENT), Direction.UP), "Spent rods stay inside");
                helper.assertTrue(!items.canTakeItemThroughFace(0, items.getItem(0), Direction.UP), "Fresh rods come out");
            })
            .thenSucceed();
    }

    /** With enough water even a strong core stays below the emergency stop. */
    private static void balance(GameTestHelper helper) {
        float worst = 9 * 2;
        helper.assertTrue(ReactorRules.vesselLoss(1000, 3) >= worst, "Loss is only " + ReactorRules.vesselLoss(1000, 3));
        helper.assertTrue(ReactorRules.vesselLoss(ReactorRules.VESSEL_START - 50, 6) == 0, "Cold cores make steam");
        helper.succeed();
    }

    private static void rack(GameTestHelper helper) {
        helper.setBlock(RACK, NuclearContent.SPENT_FUEL_RACK.get());
        SpentFuelRackBlockEntity rack = helper.getBlockEntity(RACK);
        rack.inventory().setItem(SpentFuelRackBlockEntity.HOT, ModItems.stack("hot_spent_fuel_rod").copyWithCount(4));
        rack.setProgress(0.999f);
        helper.startSequence()
            .thenExecuteAfter(60, () -> {
                helper.assertTrue(rack.hot() == 4, "Rods cooled without water");
                helper.setBlock(RACK, NuclearContent.SPENT_FUEL_RACK.get().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
            })
            .thenWaitUntil(() -> helper.assertTrue(rack.hot() == 3 && rack.cold() == 1, rack.hot() + " hot and " + rack.cold() + " cold rods"))
            .thenSucceed();
    }

    private static void blanket(GameTestHelper helper) {
        helper.setBlock(RACK, NuclearContent.FISSION_CORE.get());
        helper.setBlock(RACK.east(), NuclearContent.BREEDING_BLANKET.get());
        FissionCoreBlockEntity core = helper.getBlockEntity(RACK);
        BreedingBlanketBlockEntity blanket = helper.getBlockEntity(RACK.east());
        blanket.inventory().setItem(0, ModItems.stack("lithium_dust").copyWithCount(2));
        helper.startSequence()
            .thenExecuteAfter(40, () -> {
                blanket.setProgress(0.995f);
                core.inventory().setItem(FissionCoreBlockEntity.FUEL, ModItems.stack("uranium_fuel_rod").copyWithCount(4));
            })
            .thenWaitUntil(() -> helper.assertTrue(blanket.tritium().amount() == 250 && blanket.tritium().fluid() == ModFluids.get("tritium"), "Tritium " + blanket.tritium().amount()))
            .thenExecute(() -> helper.assertTrue(blanket.inventory().getItem(0).getCount() == 1, "Wrong amount of lithium is left"))
            .thenSucceed();
    }

    /** After a stop the xenon first grows and then goes away again. */
    private static void xenon(GameTestHelper helper) {
        float iodine = 0, xenon = 0;
        for (int i = 0; i < 20000; i++) {
            float next = ReactorRules.nextXenon(xenon, iodine, 1);
            iodine = ReactorRules.nextIodine(iodine, 1);
            xenon = next;
        }
        float running = xenon, peak = 0;
        for (int i = 0; i < 20000; i++) {
            float next = ReactorRules.nextXenon(xenon, iodine, 0);
            iodine = ReactorRules.nextIodine(iodine, 0);
            xenon = next;
            peak = Math.max(peak, xenon);
        }
        helper.assertTrue(peak > running * 1.5f, "Running " + running + ", peak " + peak);
        helper.assertTrue(xenon < 0.01f, "Xenon never goes away: " + xenon);
        helper.assertTrue(ReactorRules.poison(running) == 0 && ReactorRules.poison(peak) > 0.5f, "Poison is " + ReactorRules.poison(running) + ", at the peak " + ReactorRules.poison(peak));
        helper.succeed();
    }

    private static void fill(GameTestHelper helper, BlockPos pos, Fluid fluid, int amount) {
        helper.setBlock(pos, AllBlocks.FLUID_TANK.get());
        Services.STORAGE.fillTank(helper.getLevel(), helper.absolutePos(pos), fluid, amount);
    }

    private static void boilOff(GameTestHelper helper) {
        fill(helper, RACK, ModFluids.get("liquid_helium"), 8000);
        fill(helper, RACK.east(3), ModFluids.get("helium"), 8000);
        helper.runAfterDelay(5, () -> {
            DecayTicker.storage(helper.getLevel(), helper.getBlockEntity(RACK), 15 * 1200);
            DecayTicker.storage(helper.getLevel(), helper.getBlockEntity(RACK.east(3)), 15 * 1200);
            FluidAmount cold = Services.STORAGE.tankContents(helper.getLevel(), helper.absolutePos(RACK));
            FluidAmount gas = Services.STORAGE.tankContents(helper.getLevel(), helper.absolutePos(RACK.east(3)));
            helper.assertTrue(Math.abs(cold.amount() - 4000) < 300, cold.amount() + " mB are left after one half-life");
            helper.assertTrue(gas.amount() == 8000, "Gas boiled");
            helper.assertTrue(BoilOff.halfLife(ModFluids.get("liquid_helium"), 3, 8) > 3 * BoilOff.halfLife(ModFluids.get("liquid_helium"), 1, 1), "Large tanks are not better");
            helper.succeed();
        });
    }

    private static void boilOffCaught(GameTestHelper helper) {
        fill(helper, RACK, ModFluids.get("liquid_nitrogen"), 1000);
        fill(helper, RACK.east(), ModFluids.get("nitrogen"), 1);
        helper.runAfterDelay(5, () -> {
            DecayTicker.storage(helper.getLevel(), helper.getBlockEntity(RACK), 1e9);
            FluidAmount gas = Services.STORAGE.tankContents(helper.getLevel(), helper.absolutePos(RACK.east()));
            helper.assertTrue(gas.fluid() == ModFluids.get("nitrogen") && gas.amount() == 4001, "Caught " + gas.amount());
            helper.succeed();
        });
    }
}

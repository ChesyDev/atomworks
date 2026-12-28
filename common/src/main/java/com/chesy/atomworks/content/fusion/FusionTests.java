package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.content.chemistry.CentrifugeBlockEntity;
import com.chesy.atomworks.content.chemistry.ChemistryContent;
import com.chesy.atomworks.content.fusion.FusionControllerBlockEntity.Phase;
import com.chesy.atomworks.content.fusion.FusionPattern.Cell;
import com.chesy.atomworks.content.fusion.FusionPattern.Kind;
import com.chesy.atomworks.content.fusion.FusionPattern.Mismatch;
import com.chesy.atomworks.content.fusion.FusionPattern.Problem;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.registry.ModFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

final class FusionTests {
    /** Empty 13 by 8 by 13 room with a stone floor at y 0. */
    private static final String ROOM = "atomworks:fusion_room";
    private static final BlockPos CENTER = new BlockPos(6, 1, 6);
    private static final BlockPos CONTROLLER = FusionPattern.controller(CENTER, Direction.NORTH);
    private static final BlockPos COLUMN = CENTER.above(2);
    private static final int ENERGY = 1048576;

    private FusionTests() {
    }

    static void init() {
        ModGameTests.add("fusion_pattern", 40, ROOM, FusionTests::pattern);
        ModGameTests.add("fusion_directions", 40, ROOM, FusionTests::directions);
        ModGameTests.add("fusion_break", 40, ROOM, FusionTests::breakApart);
        ModGameTests.add("fusion_ignition", 600, ROOM, FusionTests::ignition);
        ModGameTests.add("fusion_slow_shaft", 200, ROOM, FusionTests::slowShaft);
        ModGameTests.add("fusion_collapse", 900, ROOM, FusionTests::collapse);
        ModGameTests.add("fusion_pump", 600, ROOM, FusionTests::pump);
    }

    private static void place(GameTestHelper helper, Direction front) {
        FusionPattern.blocks(front, false).forEach((offset, state) -> helper.setBlock(CENTER.offset(offset), state));
    }

    private static List<Mismatch> check(GameTestHelper helper, Direction front) {
        return FusionPattern.check(helper.getLevel(), helper.absolutePos(CENTER), front);
    }

    private static FusionControllerBlockEntity assemble(GameTestHelper helper) {
        place(helper, Direction.NORTH);
        FusionControllerBlockEntity controller = MachineTests.entity(helper, CONTROLLER);
        helper.assertTrue(controller.assemble(), "The complete ring was not accepted");
        return controller;
    }

    private static void supply(FusionControllerBlockEntity controller, int fuel, int coolant) {
        controller.tanks().get(0).set(ModFluids.get("deuterium"), fuel);
        controller.tanks().get(1).set(ModFluids.get("tritium"), fuel);
        controller.coolant().set(ModFluids.get("liquid_helium"), coolant);
    }

    private static float speed(GameTestHelper helper, BlockPos pos) {
        return MachineTests.entity(helper, pos) instanceof KineticBlockEntity entity ? Math.abs(entity.getSpeed()) : 0;
    }

    /** The complete ring passes. Every block that is taken away, replaced or put into the ring gets named with its place. */
    private static void pattern(GameTestHelper helper) {
        Direction front = Direction.NORTH;
        place(helper, front);
        helper.assertTrue(check(helper, front).isEmpty(), "The complete ring has " + check(helper, front).size() + " problems");
        for (Cell cell : FusionPattern.CELLS) {
            BlockPos pos = CENTER.offset(cell.offset(front));
            BlockState before = helper.getBlockState(pos);
            if (cell.kind() == Kind.EMPTY) {
                expect(helper, cell, pos, Blocks.STONE, Problem.BLOCKED);
            } else {
                expect(helper, cell, pos, Blocks.AIR, Problem.MISSING);
                expect(helper, cell, pos, Blocks.STONE, Problem.WRONG);
            }
            helper.setBlock(pos, before);
        }
        helper.assertTrue(check(helper, front).isEmpty(), "The ring is not complete again");
        helper.succeed();
    }

    private static void expect(GameTestHelper helper, Cell cell, BlockPos pos, Block block, Problem problem) {
        helper.setBlock(pos, block);
        List<Mismatch> found = check(helper, Direction.NORTH);
        helper.assertTrue(found.size() == 1 && found.get(0).cell() == cell && found.get(0).problem() == problem && found.get(0).pos().equals(helper.absolutePos(pos)),
            "Expected " + problem + " at " + cell + " but got " + found);
    }

    /** The ring can look in every direction and does not care how the controller was placed. All parts find their controller. */
    private static void directions(GameTestHelper helper) {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            FusionPattern.blocks(front.getCounterClockWise(), false).keySet().forEach(offset -> helper.setBlock(CENTER.offset(offset), Blocks.AIR));
            place(helper, front);
            BlockPos pos = FusionPattern.controller(CENTER, front);
            helper.setBlock(pos, helper.getBlockState(pos).setValue(FusionControllerBlock.HORIZONTAL_FACING, front.getClockWise()));
            FusionControllerBlockEntity controller = MachineTests.entity(helper, pos);
            helper.assertTrue(controller.assemble(), "Not accepted while looking " + front);
            helper.assertTrue(controller.isFormed() && controller.front() == front, "The controller looks " + controller.front() + " and not " + front);
            helper.assertTrue(FusionPattern.isIntact(helper.getLevel(), helper.absolutePos(CENTER), front), "Wrong parts while looking " + front);
            FusionPattern.blocks(front, true).forEach((offset, state) -> {
                BlockPos part = helper.absolutePos(CENTER.offset(offset));
                BlockPos found = FusionPart.controllerPos(helper.getLevel(), part, helper.getLevel().getBlockState(part));
                helper.assertTrue(helper.absolutePos(pos).equals(found), state + " finds its controller at " + found);
            });
            controller.breakUp();
            assertLoose(helper, front);
        }
        helper.succeed();
    }

    private static void assertLoose(GameTestHelper helper, Direction front) {
        FusionPattern.blocks(front, false).keySet().forEach(offset -> {
            BlockPos pos = CENTER.offset(offset);
            BlockState state = helper.getBlockState(pos);
            helper.assertTrue(!FusionPart.isFormed(state), state + " is still part of a ring");
            helper.assertTrue(state.getBlock() instanceof FusionControllerBlock || helper.getLevel().getBlockEntity(helper.absolutePos(pos)) == null, state + " kept its block entity");
        });
    }

    /** Pipes see tanks in every vessel block of the finished ring. When one block breaks, everything is loose again and nothing else is lost. */
    private static void breakApart(GameTestHelper helper) {
        BlockPos vessel = CENTER.west(4);
        place(helper, Direction.NORTH);
        helper.assertTrue(!FluidPropagator.hasFluidCapability(helper.getLevel(), helper.absolutePos(vessel), Direction.WEST), "Loose vessel blocks have no tanks");
        FusionControllerBlockEntity controller = assemble(helper);
        for (Cell cell : FusionPattern.CELLS) {
            if (cell.kind() == Kind.VESSEL) {
                BlockPos pos = helper.absolutePos(CENTER.offset(cell.offset(Direction.NORTH)));
                helper.assertTrue(FluidPropagator.hasFluidCapability(helper.getLevel(), pos, Direction.WEST), "No tanks at " + cell);
            }
        }
        BlockPos glass = CENTER.offset(4, 1, 1);
        helper.assertTrue(helper.getBlockState(glass).getBlock() instanceof FusionGlassBlock, "No glass there");
        helper.getLevel().destroyBlock(helper.absolutePos(glass), false);
        helper.assertTrue(!controller.isFormed(), "The reactor still stands");
        assertLoose(helper, Direction.NORTH);
        List<Mismatch> found = check(helper, Direction.NORTH);
        helper.assertTrue(found.size() == 1 && found.get(0).cell().kind() == Kind.GLASS && found.get(0).problem() == Problem.MISSING, "Lost more than the glass: " + found);
        helper.assertTrue(!FluidPropagator.hasFluidCapability(helper.getLevel(), helper.absolutePos(vessel), Direction.WEST), "The loose vessel kept its tanks");
        helper.succeed();
    }

    /** Fuel, coolant and a fast shaft light the plasma. Then it runs without help, gives the energy of the recipe and makes helium. */
    private static void ignition(GameTestHelper helper) {
        FusionControllerBlockEntity controller = assemble(helper);
        helper.setBlock(COLUMN.above(), AllBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        MachineTests.motor(helper, CONTROLLER.north(), Direction.SOUTH, 256);
        supply(controller, 4000, 1000);
        controller.boost(20);
        BlockPos glass = CENTER.offset(4, 1, 1);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(controller.phase() == Phase.HEATING, "Does not heat, phase " + controller.phase()))
            .thenExecute(() -> {
                helper.assertTrue(controller.calculateStressApplied() > 0, "Heating costs nothing");
                helper.assertTrue(speed(helper, COLUMN) == 0, "Gives rotation before the ignition");
            })
            .thenWaitUntil(() -> helper.assertTrue(controller.phase() == Phase.BURNING, "No ignition, heat " + controller.heat()))
            .thenExecute(() -> helper.setBlock(CONTROLLER.north(), Blocks.AIR))
            .thenIdle(80)
            .thenExecute(() -> {
                helper.assertTrue(controller.phase() == Phase.BURNING, "The plasma went out without the motor");
                helper.assertTrue(speed(helper, COLUMN) == 256 && speed(helper, COLUMN.above()) == 256, "The shaft turns with " + speed(helper, COLUMN.above()));
                float capacity = controller.output().getOrCreateNetwork().calculateCapacity();
                helper.assertTrue(capacity == ENERGY, "Capacity is " + capacity);
                helper.assertTrue(helper.getBlockState(glass).getLightEmission() == 15, "The windows are dark");
            })
            .thenWaitUntil(() -> helper.assertTrue(controller.exhaust().fluid() == ModFluids.get("helium"), "No helium"))
            .thenExecute(() -> helper.assertTrue(controller.tanks().get(0).amount() < 4000, "Burns no fuel"))
            .thenSucceed();
    }

    /** Less than 128 RPM never heats the plasma. */
    private static void slowShaft(GameTestHelper helper) {
        FusionControllerBlockEntity controller = assemble(helper);
        MachineTests.motor(helper, CONTROLLER.north(), Direction.SOUTH, 64);
        supply(controller, 4000, 1000);
        controller.boost(20);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(speed(helper, CONTROLLER) == 64, "The shaft is not connected");
            helper.assertTrue(controller.phase() == Phase.COLD && controller.heat() == 0, "Heats with a slow shaft");
            helper.succeed();
        });
    }

    /** Without coolant the plasma collapses, the shaft stops, no block is lost and after a while the reactor is ready again. */
    private static void collapse(GameTestHelper helper) {
        FusionControllerBlockEntity controller = assemble(helper);
        helper.setBlock(COLUMN.above(), AllBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        MachineTests.motor(helper, CONTROLLER.north(), Direction.SOUTH, 256);
        supply(controller, 8000, 5);
        controller.boost(40);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(controller.phase() == Phase.BURNING, "No ignition, heat " + controller.heat()))
            .thenWaitUntil(() -> helper.assertTrue(controller.isUnstable(), "The empty coolant tank does nothing"))
            .thenExecute(() -> helper.assertTrue(speed(helper, COLUMN.above()) == 256, "Stops too early"))
            .thenWaitUntil(() -> helper.assertTrue(controller.phase() == Phase.COOLDOWN, "No collapse"))
            .thenIdle(10)
            .thenExecute(() -> {
                helper.assertTrue(speed(helper, COLUMN.above()) == 0, "The shaft still turns");
                helper.assertTrue(FusionPattern.isIntact(helper.getLevel(), helper.absolutePos(CENTER), Direction.NORTH), "The collapse broke something");
            })
            .thenWaitUntil(() -> helper.assertTrue(controller.phase() == Phase.COLD, "Never cools down"))
            .thenSucceed();
    }

    /** A real pump next to a vessel block fills the reactor, also when it was there before the ring was finished. */
    private static void pump(GameTestHelper helper) {
        BlockPos pump = CENTER.west(5);
        BlockPos source = CENTER.west(6);
        helper.setBlock(source, ChemistryContent.CENTRIFUGE.get());
        helper.setBlock(pump, AllBlocks.MECHANICAL_PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
        helper.setBlock(pump.above(), AllBlocks.COGWHEEL.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        MachineTests.motor(helper, source.above(), Direction.EAST, 128);
        CentrifugeBlockEntity machine = MachineTests.entity(helper, source);
        machine.tanks().get(1).set(ModFluids.get("deuterium"), 2000);
        helper.runAfterDelay(20, () -> {
            FusionControllerBlockEntity controller = assemble(helper);
            helper.succeedWhen(() -> helper.assertTrue(controller.tanks().get(0).fluid() == ModFluids.get("deuterium") && controller.tanks().get(0).amount() >= 200, "Only "
                + controller.tanks().get(0).amount() + " mB arrived"));
        });
    }
}

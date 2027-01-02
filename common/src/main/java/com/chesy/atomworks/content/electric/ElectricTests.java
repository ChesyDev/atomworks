package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.content.gas.CryogenicTankBlockEntity;
import com.chesy.atomworks.content.gas.GasContent;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.platform.Services;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

final class ElectricTests {
    private static final BlockPos START = new BlockPos(1, 2, 4);

    private ElectricTests() {
    }

    static void init() {
        ModGameTests.add("electric_generator", 200, ElectricTests::generator);
        ModGameTests.add("electric_motor", 300, ElectricTests::motor);
        ModGameTests.add("electric_motor_redstone", 300, ElectricTests::redstone);
        ModGameTests.add("electric_loop_loses", 600, ElectricTests::loop);
        ModGameTests.add("cable_limit", 200, ElectricTests::limit);
        ModGameTests.add("cable_split", 200, ElectricTests::split);
        ModGameTests.add("cable_shares", 200, ElectricTests::shares);
        ModGameTests.add("cable_superconducting", 300, ElectricTests::superconducting);
        ModGameTests.add("battery_item", 100, ElectricTests::item);
    }

    private static BatteryBlockEntity battery(GameTestHelper helper, BlockPos pos, Direction front, int charge) {
        helper.setBlock(pos, ElectricContent.BATTERY.get().defaultBlockState().setValue(BatteryBlock.FACING, front));
        BatteryBlockEntity battery = helper.getBlockEntity(pos);
        battery.buffer().set(charge);
        return battery;
    }

    private static void cables(GameTestHelper helper, CableBlock cable, BlockPos from, int count) {
        for (int i = 0; i < count; i++) {
            helper.setBlock(from.east(i), cable);
        }
    }

    private static <T extends BlockEntity> T electric(GameTestHelper helper, BlockPos pos, ElectricBlock<?> block, Direction facing) {
        helper.setBlock(pos, block.defaultBlockState().setValue(ElectricBlock.FACING, facing));
        return helper.getBlockEntity(pos);
    }

    private static void drive(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState().setValue(CreativeMotorBlock.FACING, facing));
    }

    private static void generator(GameTestHelper helper) {
        drive(helper, START, Direction.EAST);
        GeneratorBlockEntity generator = electric(helper, START.east(), ElectricContent.GENERATOR.get(), Direction.WEST);
        cables(helper, ElectricContent.COPPER_CABLE.get(), START.east(2), 3);
        BatteryBlockEntity battery = battery(helper, START.east(5), Direction.EAST, 0);
        float expected = Electricity.fromUnits(Math.abs(generator.getTheoreticalSpeed()) * Electricity.LOAD);
        helper.startSequence()
            .thenExecuteAfter(40, () -> battery.buffer().set(0))
            .thenExecuteAfter(40, () -> {
                float rate = battery.buffer().stored() / 40f;
                float wanted = Electricity.fromUnits(Math.abs(generator.getSpeed()) * Electricity.LOAD);
                helper.assertTrue(rate > 0 && Math.abs(rate - wanted) < 2, "Made " + rate + " and not " + wanted + " FE/t, planned " + expected);
                battery.buffer().set(BatteryBlockEntity.CAPACITY);
                generator.buffer().set(generator.buffer().capacity());
            })
            .thenExecuteAfter(40, () -> helper.assertTrue(generator.output() == 0 && generator.calculateStressApplied() == 0, "Works for nobody"))
            .thenSucceed();
    }

    private static void motor(GameTestHelper helper) {
        BatteryBlockEntity battery = battery(helper, START, Direction.EAST, 200_000);
        cables(helper, ElectricContent.ALUMINUM_CABLE.get(), START.east(), 2);
        MotorBlockEntity motor = electric(helper, START.east(3), ElectricContent.MOTOR.get(), Direction.EAST);
        motor.setTargetSpeed(128);
        helper.setBlock(START.east(4), AllBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.startSequence()
            .thenWaitUntil(() -> {
                KineticBlockEntity shaft = helper.getBlockEntity(START.east(4));
                helper.assertTrue(Math.abs(shaft.getSpeed()) == 128, "Shaft turns with " + shaft.getSpeed());
                helper.assertTrue(shaft.getOrCreateNetwork().calculateCapacity() == 128 * Electricity.LOAD, "Wrong capacity");
            })
            .thenExecuteAfter(20, () -> {
                float idle = Electricity.forUnits(128 * Electricity.LOAD) * 0.05f;
                helper.assertTrue(motor.use() > 0 && motor.use() < idle + 1, "Uses " + motor.use() + " without work");
                helper.setBlock(START, Blocks.AIR);
                motor.buffer().set(50);
            })
            .thenWaitUntil(() -> helper.assertTrue(motor.getSpeed() == 0 && motor.buffer().stored() == 0, "Runs without energy"))
            .thenSucceed();
    }

    private static void redstone(GameTestHelper helper) {
        BatteryBlockEntity battery = battery(helper, START, Direction.EAST, 200_000);
        MotorBlockEntity motor = electric(helper, START.east(), ElectricContent.MOTOR.get(), Direction.EAST);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(motor.getSpeed() != 0, "Does not run"))
            .thenExecute(() -> helper.setBlock(START.east().above(), Blocks.REDSTONE_BLOCK))
            .thenWaitUntil(() -> helper.assertTrue(motor.getSpeed() == 0 && motor.use() == 0, "Runs with redstone"))
            .thenExecute(() -> {
                helper.setBlock(START.east().above(), Blocks.AIR);
                helper.setBlock(START.above(), Blocks.REDSTONE_BLOCK);
                motor.buffer().set(0);
            })
            .thenExecuteAfter(20, () -> helper.assertTrue(motor.buffer().stored() == 0 && battery.buffer().stored() > 0, "The battery ignores redstone"))
            .thenSucceed();
    }

    /** A motor that drives its own generator has to run down. */
    private static void loop(GameTestHelper helper) {
        BatteryBlockEntity battery = battery(helper, START, Direction.EAST, 300_000);
        MotorBlockEntity motor = electric(helper, START.east(), ElectricContent.MOTOR.get(), Direction.EAST);
        motor.setTargetSpeed(256);
        GeneratorBlockEntity generator = electric(helper, START.east(2), ElectricContent.GENERATOR.get(), Direction.WEST);
        cables(helper, ElectricContent.ALUMINUM_CABLE.get(), START.north(), 3);
        int[] energy = {0};
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(generator.output() > 0, "Does not run"))
            .thenExecuteAfter(40, () -> energy[0] = battery.buffer().stored() + motor.buffer().stored() + generator.buffer().stored())
            .thenExecuteAfter(200, () -> {
                int now = battery.buffer().stored() + motor.buffer().stored() + generator.buffer().stored();
                float lost = (energy[0] - now) / 200f;
                float expected = Electricity.forUnits(256 * Electricity.LOAD) - Electricity.fromUnits(256 * Electricity.LOAD);
                helper.assertTrue(Math.abs(lost - expected) < expected * 0.1f, "Loses " + lost + " and not " + expected + " FE/t");
            })
            .thenSucceed();
    }

    private static void limit(GameTestHelper helper) {
        battery(helper, START, Direction.EAST, 1_000_000);
        cables(helper, ElectricContent.COPPER_CABLE.get(), START.east(), 1);
        cables(helper, ElectricContent.ALUMINUM_CABLE.get(), START.east(2), 2);
        BatteryBlockEntity target = battery(helper, START.east(4), Direction.EAST, 0);
        int[] before = {0};
        helper.startSequence()
            .thenExecuteAfter(20, () -> before[0] = target.buffer().stored())
            .thenExecuteAfter(20, () -> {
                int moved = (target.buffer().stored() - before[0]) / 20;
                helper.assertTrue(moved == ElectricContent.COPPER_LIMIT, "Moved " + moved + " FE/t");
                helper.setBlock(START.east(), ElectricContent.ALUMINUM_CABLE.get());
            })
            .thenExecuteAfter(20, () -> before[0] = target.buffer().stored())
            .thenExecuteAfter(20, () -> {
                int moved = (target.buffer().stored() - before[0]) / 20;
                helper.assertTrue(moved == BatteryBlockEntity.RATE, "Moved " + moved + " FE/t with aluminum");
            })
            .thenSucceed();
    }

    private static void split(GameTestHelper helper) {
        battery(helper, START, Direction.EAST, 1_000_000);
        cables(helper, ElectricContent.COPPER_CABLE.get(), START.east(), 3);
        BatteryBlockEntity target = battery(helper, START.east(4), Direction.EAST, 0);
        helper.startSequence()
            .thenExecuteAfter(20, () -> {
                helper.assertTrue(target.buffer().stored() > 0, "Nothing arrived");
                BlockState state = helper.getBlockState(START.east());
                helper.assertTrue(state.getValue(CableBlock.SIDES.get(Direction.WEST)) == CableBlock.Connection.PLUG && state.getValue(CableBlock.SIDES.get(Direction.EAST)) == CableBlock.Connection.CABLE,
                    "Wrong shape " + state);
                helper.setBlock(START.east(2), Blocks.AIR);
                target.buffer().set(0);
            })
            .thenExecuteAfter(20, () -> {
                helper.assertTrue(target.buffer().stored() == 0, "Energy jumps over the gap");
                helper.setBlock(START.east(2), ElectricContent.COPPER_CABLE.get());
            })
            .thenExecuteAfter(5, () -> helper.assertTrue(target.buffer().stored() > 0, "Does not join again"))
            .thenSucceed();
    }

    private static void shares(GameTestHelper helper) {
        battery(helper, START, Direction.EAST, 1_000_000);
        cables(helper, ElectricContent.COPPER_CABLE.get(), START.east(), 3);
        List<BatteryBlockEntity> targets = List.of(battery(helper, START.east(4), Direction.EAST, 0), battery(helper, START.east(2).south(), Direction.SOUTH, 0),
            battery(helper, START.east(2).north(), Direction.NORTH, 0));
        helper.startSequence()
            .thenExecuteAfter(40, () -> {
                int first = targets.get(0).buffer().stored();
                helper.assertTrue(first > 0, "Nothing arrived");
                for (BatteryBlockEntity target : targets) {
                    helper.assertTrue(Math.abs(target.buffer().stored() - first) < 100, "Got " + target.buffer().stored() + " and " + first);
                }
            })
            .thenSucceed();
    }

    private static void superconducting(GameTestHelper helper) {
        battery(helper, START, Direction.EAST, 1_000_000);
        cables(helper, ElectricContent.SUPERCONDUCTING_CABLE.get(), START.east(), 3);
        BatteryBlockEntity target = battery(helper, START.east(4), Direction.EAST, 0);
        helper.setBlock(START.east(2).above(), GasContent.CRYOGENIC_TANK.get());
        CryogenicTankBlockEntity tank = helper.getBlockEntity(START.east(2).above());
        int[] before = {0};
        helper.startSequence()
            .thenExecuteAfter(20, () -> before[0] = target.buffer().stored())
            .thenExecuteAfter(20, () -> {
                int moved = (target.buffer().stored() - before[0]) / 20;
                helper.assertTrue(moved == ElectricContent.COPPER_LIMIT, "A warm line moved " + moved + " FE/t");
                tank.tank().set(ModFluids.get("liquid_nitrogen"), 1000);
            })
            .thenExecuteAfter(40, () -> {
                before[0] = target.buffer().stored();
                helper.assertBlockProperty(START.east(3), CableBlock.COLD, true);
            })
            .thenExecuteAfter(20, () -> {
                int moved = (target.buffer().stored() - before[0]) / 20;
                helper.assertTrue(moved == BatteryBlockEntity.RATE, "A cold line moved " + moved + " FE/t");
                tank.tank().remove(1000, false);
            })
            .thenExecuteAfter(40, () -> helper.assertBlockProperty(START.east(3), CableBlock.COLD, false))
            .thenSucceed();
    }

    private static void item(GameTestHelper helper) {
        battery(helper, START, Direction.EAST, 123_456);
        BlockPos pos = helper.absolutePos(START);
        List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(helper.getBlockState(START), helper.getLevel(), pos, helper.getLevel().getBlockEntity(pos), null,
            new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
        helper.assertTrue(drops.size() == 1 && drops.get(0).getOrDefault(ElectricContent.STORED_ENERGY.get(), 0) == 123_456, "The charge is gone: " + drops);
        EnergyPort front = Services.STORAGE.energy(helper.getLevel(), pos, Direction.EAST);
        EnergyPort back = Services.STORAGE.energy(helper.getLevel(), pos, Direction.WEST);
        helper.assertTrue(front.canExtract() && !front.canInsert() && back.canInsert() && !back.canExtract(), "Wrong sides");
        helper.succeed();
    }
}

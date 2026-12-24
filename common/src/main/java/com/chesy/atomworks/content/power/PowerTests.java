package com.chesy.atomworks.content.power;

import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Comparator;
import java.util.function.Predicate;

final class PowerTests {
    /** A drive line along z in the middle of the room. */
    private static final BlockPos LINE = new BlockPos(4, 2, 1);

    private PowerTests() {
    }

    static void init() {
        ModGameTests.add("gas_turbine_burns", 300, PowerTests::turbineBurns);
        ModGameTests.add("gas_turbine_redstone", 300, PowerTests::turbineRedstone);
        ModGameTests.add("gas_turbine_vents", 300, PowerTests::turbineVents);
        ModGameTests.add("gas_turbine_pair", 300, PowerTests::turbinePair);
        ModGameTests.add("accumulator_cycle", 400, PowerTests::accumulatorCycle);
        ModGameTests.add("accumulator_flicker", 600, PowerTests::accumulatorFlicker);
        ModGameTests.add("accumulator_gearshift", 600, PowerTests::accumulatorGearshift);
        ModGameTests.add("accumulator_limits", 400, PowerTests::accumulatorLimits);
        ModGameTests.add("accumulator_item", 200, PowerTests::accumulatorItem);
        ModGameTests.add("radioisotope_generator_decays", 700, PowerTests::generatorDecays);
        ModGameTests.add("radioisotope_generator_funnel", 700, PowerTests::generatorFunnel);
        ModGameTests.add("radioisotope_generator_reload", 300, PowerTests::generatorReload);
        ModGameTests.add("radioisotope_generator_burns", 300, PowerTests::generatorBurns);
        ModGameTests.add("solar_array_day", 700, PowerTests::solarDay);
    }

    private static BlockPos line(int index) {
        return LINE.south(index);
    }

    private static void shaft(GameTestHelper helper, BlockPos pos, Axis axis) {
        helper.setBlock(pos, AllBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, axis));
    }

    private static float speed(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos) instanceof KineticBlockEntity kinetic ? kinetic.getTheoreticalSpeed() : Float.NaN;
    }

    private static void assertSpeed(GameTestHelper helper, BlockPos pos, float expected) {
        helper.assertTrue(speed(helper, pos) == expected, "Speed is " + speed(helper, pos) + " and not " + expected);
    }

    private static void assertAbsoluteSpeed(GameTestHelper helper, BlockPos pos, float expected) {
        helper.assertTrue(Math.abs(speed(helper, pos)) == expected, "Speed is " + speed(helper, pos) + " and not " + expected);
    }

    private static void assertCapacity(GameTestHelper helper, BlockPos pos, float expected) {
        KineticBlockEntity kinetic = helper.getBlockEntity(pos);
        float capacity = kinetic.hasNetwork() ? kinetic.getOrCreateNetwork().calculateCapacity() : 0;
        helper.assertTrue(Math.abs(capacity - expected) < 0.5f, "Capacity is " + capacity + " and not " + expected);
    }

    private static void assertStress(GameTestHelper helper, BlockPos pos, float expected) {
        KineticBlockEntity kinetic = helper.getBlockEntity(pos);
        float stress = kinetic.hasNetwork() ? kinetic.getOrCreateNetwork().calculateStress() : 0;
        helper.assertTrue(Math.abs(stress - expected) < 0.5f, "Stress is " + stress + " and not " + expected);
    }

    private static MachineRecipe recipe(GameTestHelper helper, MachineRecipeType type, Predicate<MachineRecipe> filter) {
        return type.all(helper.getLevel()).stream().map(RecipeHolder::value).filter(filter).min(Comparator.comparingInt(MachineRecipe::duration))
            .orElseThrow(() -> new IllegalStateException("No recipe of type " + type.id()));
    }

    private static GasTurbineBlockEntity turbine(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, PowerContent.GAS_TURBINE.get().defaultBlockState().setValue(GasTurbineBlock.HORIZONTAL_FACING, facing));
        return helper.getBlockEntity(pos);
    }

    private static void fuel(GasTurbineBlockEntity turbine, MachineRecipe recipe, int portions) {
        turbine.tanks().get(0).set(recipe.fluids().get(0).options().get(0), recipe.fluids().get(0).amount() * portions);
    }

    private static void turbineBurns(GameTestHelper helper) {
        MachineRecipe recipe = recipe(helper, MachineRecipeType.TURBINE_FUEL, r -> !r.fluidResults().isEmpty());
        GasTurbineBlockEntity turbine = turbine(helper, line(0), Direction.NORTH);
        shaft(helper, line(1), Axis.Z);
        shaft(helper, line(2), Axis.Z);
        fuel(turbine, recipe, 3);
        helper.startSequence()
            .thenWaitUntil(() -> assertAbsoluteSpeed(helper, line(2), recipe.speed()))
            .thenExecute(() -> {
                assertCapacity(helper, line(2), recipe.energy());
                helper.assertBlockProperty(line(0), GasTurbineBlock.LIT, true);
            })
            .thenWaitUntil(() -> assertAbsoluteSpeed(helper, line(2), 0))
            .thenExecute(() -> {
                helper.assertTrue(turbine.tanks().get(0).isEmpty(), "Fuel is left");
                helper.assertTrue(turbine.tanks().get(1).amount() == recipe.fluidResults().get(0).amount() * 3, "Wrong amount of exhaust gas");
                helper.assertBlockProperty(line(0), GasTurbineBlock.LIT, false);
            })
            .thenSucceed();
    }

    private static void turbineRedstone(GameTestHelper helper) {
        MachineRecipe recipe = recipe(helper, MachineRecipeType.TURBINE_FUEL, r -> true);
        helper.setBlock(line(0).above(), Blocks.REDSTONE_BLOCK);
        GasTurbineBlockEntity turbine = turbine(helper, line(0), Direction.NORTH);
        shaft(helper, line(1), Axis.Z);
        fuel(turbine, recipe, 20);
        int full = turbine.tanks().get(0).amount();
        helper.startSequence()
            .thenExecuteAfter(30, () -> {
                assertAbsoluteSpeed(helper, line(1), 0);
                helper.assertTrue(turbine.tanks().get(0).amount() == full, "A stopped turbine used fuel");
                helper.setBlock(line(0).above(), Blocks.AIR);
            })
            .thenWaitUntil(() -> assertAbsoluteSpeed(helper, line(1), recipe.speed()))
            .thenExecute(() -> helper.setBlock(line(0).above(), Blocks.REDSTONE_BLOCK))
            .thenWaitUntil(() -> assertAbsoluteSpeed(helper, line(1), 0))
            .thenExecute(() -> helper.assertTrue(!turbine.tanks().get(0).isEmpty(), "No fuel left"))
            .thenSucceed();
    }

    private static void turbineVents(GameTestHelper helper) {
        MachineRecipe recipe = recipe(helper, MachineRecipeType.TURBINE_FUEL, r -> !r.fluidResults().isEmpty());
        GasTurbineBlockEntity turbine = turbine(helper, line(0), Direction.NORTH);
        shaft(helper, line(1), Axis.Z);
        turbine.tanks().get(1).set(recipe.fluidResults().get(0).fluid(), turbine.tanks().get(1).capacity());
        fuel(turbine, recipe, 2);
        helper.startSequence()
            .thenWaitUntil(() -> assertAbsoluteSpeed(helper, line(1), recipe.speed()))
            .thenWaitUntil(() -> helper.assertTrue(turbine.tanks().get(0).isEmpty(), "Fuel is left"))
            .thenSucceed();
    }

    /** Both ends push the same line. The second one has to turn the way the first one started. */
    private static void turbinePair(GameTestHelper helper) {
        MachineRecipe recipe = recipe(helper, MachineRecipeType.TURBINE_FUEL, r -> true);
        GasTurbineBlockEntity first = turbine(helper, line(0), Direction.NORTH);
        GasTurbineBlockEntity second = turbine(helper, line(4), Direction.SOUTH);
        for (int i = 1; i < 4; i++) {
            shaft(helper, line(i), Axis.Z);
        }
        fuel(first, recipe, 6);
        fuel(second, recipe, 10);
        helper.startSequence()
            .thenWaitUntil(() -> assertCapacity(helper, line(2), recipe.energy() * 2))
            .thenWaitUntil(() -> assertCapacity(helper, line(2), recipe.energy()))
            .thenExecute(() -> assertAbsoluteSpeed(helper, line(2), recipe.speed()))
            .thenWaitUntil(() -> assertAbsoluteSpeed(helper, line(2), 0))
            .thenExecute(() -> {
                helper.assertBlockPresent(PowerContent.GAS_TURBINE.get(), line(0));
                helper.assertBlockPresent(PowerContent.GAS_TURBINE.get(), line(4));
            })
            .thenSucceed();
    }

    private static AccumulatorBlockEntity accumulator(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, PowerContent.ACCUMULATOR.get().defaultBlockState().setValue(AccumulatorBlock.AXIS, Axis.Z));
        return helper.getBlockEntity(pos);
    }

    private static void assertMode(GameTestHelper helper, AccumulatorBlockEntity accumulator, AccumulatorBlockEntity.Mode mode) {
        helper.assertTrue(accumulator.mode() == mode, "Mode is " + accumulator.mode() + " and not " + mode);
    }

    private static void accumulatorCycle(GameTestHelper helper) {
        AccumulatorBlockEntity accumulator = accumulator(helper, line(1));
        shaft(helper, line(2), Axis.Z);
        MachineTests.motor(helper, line(0), Direction.SOUTH, -128);
        BlockPos signal = line(1).east();
        helper.startSequence()
            .thenWaitUntil(() -> assertSpeed(helper, line(2), -128))
            .thenWaitUntil(() -> assertStress(helper, line(2), 128 * AccumulatorBlockEntity.LOAD))
            .thenIdle(40)
            .thenExecute(() -> {
                helper.assertTrue(accumulator.charge() >= 40 * 128 * AccumulatorBlockEntity.LOAD, "Charge is only " + accumulator.charge());
                helper.setBlock(signal, Blocks.REDSTONE_BLOCK);
            })
            .thenWaitUntil(() -> assertMode(helper, accumulator, AccumulatorBlockEntity.Mode.DISCHARGING))
            .thenExecute(() -> {
                assertSpeed(helper, line(2), -128);
                helper.setBlock(line(0), Blocks.AIR);
            })
            .thenWaitUntil(() -> assertSpeed(helper, line(2), -AccumulatorBlockEntity.SPEED))
            .thenExecute(() -> assertCapacity(helper, line(2), AccumulatorBlockEntity.LOAD * AccumulatorBlockEntity.SPEED))
            .thenIdle(20)
            .thenExecute(() -> {
                assertSpeed(helper, line(2), -AccumulatorBlockEntity.SPEED);
                helper.setBlock(signal, Blocks.AIR);
            })
            .thenWaitUntil(() -> assertSpeed(helper, line(2), 0))
            .thenWaitUntil(() -> assertMode(helper, accumulator, AccumulatorBlockEntity.Mode.CHARGING))
            .thenSucceed();
    }

    /** A redstone clock inside a line that is slower than the accumulator. The accumulator takes the line over and gives it back every time. */
    private static void accumulatorFlicker(GameTestHelper helper) {
        AccumulatorBlockEntity accumulator = accumulator(helper, line(2));
        shaft(helper, line(1), Axis.Z);
        shaft(helper, line(3), Axis.Z);
        MachineTests.motor(helper, line(0), Direction.SOUTH, 32);
        BlockPos signal = line(2).east();
        GameTestSequence sequence = helper.startSequence()
            .thenWaitUntil(() -> assertSpeed(helper, line(3), 32))
            .thenExecute(() -> accumulator.setCharge(AccumulatorBlockEntity.CAPACITY / 2));
        for (int i = 0; i < 60; i++) {
            Block block = i % 2 == 0 ? Blocks.REDSTONE_BLOCK : Blocks.AIR;
            sequence.thenExecuteAfter(3, () -> helper.setBlock(signal, block));
        }
        sequence.thenExecuteAfter(40, () -> {
            assertMode(helper, accumulator, AccumulatorBlockEntity.Mode.CHARGING);
            assertSpeed(helper, line(3), 32);
            assertStress(helper, line(3), 32 * AccumulatorBlockEntity.LOAD);
            helper.setBlock(signal, Blocks.REDSTONE_BLOCK);
        });
        sequence.thenExecuteAfter(40, () -> {
            assertMode(helper, accumulator, AccumulatorBlockEntity.Mode.DISCHARGING);
            assertSpeed(helper, line(3), AccumulatorBlockEntity.SPEED);
            assertStress(helper, line(3), 0);
            helper.assertBlockPresent(AllBlocks.CREATIVE_MOTOR.get(), line(0));
            helper.assertBlockPresent(AllBlocks.SHAFT.get(), line(1));
        });
        sequence.thenSucceed();
    }

    /** A gearshift turns the line around while the accumulator helps to drive it. */
    private static void accumulatorGearshift(GameTestHelper helper) {
        AccumulatorBlockEntity accumulator = accumulator(helper, line(3));
        helper.setBlock(line(1), AllBlocks.GEARSHIFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Axis.Z));
        shaft(helper, line(2), Axis.Z);
        shaft(helper, line(4), Axis.Z);
        MachineTests.motor(helper, line(0), Direction.SOUTH, 128);
        helper.setBlock(line(3).east(), Blocks.REDSTONE_BLOCK);
        accumulator.setCharge(AccumulatorBlockEntity.CAPACITY);
        BlockPos lever = line(1).west();
        GameTestSequence sequence = helper.startSequence()
            .thenWaitUntil(() -> assertSpeed(helper, line(4), 128))
            .thenWaitUntil(() -> assertMode(helper, accumulator, AccumulatorBlockEntity.Mode.DISCHARGING));
        for (int i = 0; i < 6; i++) {
            float expected = i % 2 == 0 ? -128 : 128;
            Block block = i % 2 == 0 ? Blocks.REDSTONE_BLOCK : Blocks.AIR;
            sequence.thenExecuteAfter(30, () -> helper.setBlock(lever, block));
            sequence.thenExecuteAfter(30, () -> assertSpeed(helper, line(4), expected));
        }
        sequence.thenExecute(() -> {
            helper.assertBlockPresent(AllBlocks.GEARSHIFT.get(), line(1));
            helper.assertBlockPresent(PowerContent.ACCUMULATOR.get(), line(3));
        }).thenSucceed();
    }

    private static void accumulatorLimits(GameTestHelper helper) {
        AccumulatorBlockEntity accumulator = accumulator(helper, line(1));
        shaft(helper, line(2), Axis.Z);
        MachineTests.motor(helper, line(0), Direction.SOUTH, 64);
        BlockState state = helper.getBlockState(line(1));
        helper.startSequence()
            .thenWaitUntil(() -> assertStress(helper, line(2), 64 * AccumulatorBlockEntity.LOAD))
            .thenExecute(() -> {
                accumulator.setCharge(AccumulatorBlockEntity.CAPACITY - 2000);
                helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(line(1))) == 14, "Wrong comparator signal");
            })
            .thenWaitUntil(() -> assertMode(helper, accumulator, AccumulatorBlockEntity.Mode.IDLE))
            .thenExecute(() -> {
                helper.assertTrue(accumulator.charge() == AccumulatorBlockEntity.CAPACITY, "Not full");
                helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(line(1))) == 15, "Wrong comparator signal");
                assertStress(helper, line(2), 0);
                accumulator.setCharge(200);
                helper.setBlock(line(0), Blocks.AIR);
                helper.setBlock(line(1).east(), Blocks.REDSTONE_BLOCK);
            })
            .thenWaitUntil(() -> assertSpeed(helper, line(2), AccumulatorBlockEntity.SPEED))
            .thenWaitUntil(() -> assertSpeed(helper, line(2), 0))
            .thenExecute(() -> {
                helper.assertTrue(accumulator.charge() == 0, "Not empty");
                assertMode(helper, accumulator, AccumulatorBlockEntity.Mode.IDLE);
            })
            .thenSucceed();
    }

    private static void accumulatorItem(GameTestHelper helper) {
        int charge = AccumulatorBlockEntity.CAPACITY / 3;
        accumulator(helper, line(1)).setCharge(charge);
        helper.getLevel().destroyBlock(helper.absolutePos(line(1)), true);
        ItemStack drop = helper.getEntities(EntityType.ITEM, line(1), 3).stream().map(item -> item.getItem()).filter(stack -> stack.is(PowerContent.ACCUMULATOR.get().asItem()))
            .findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(drop.getOrDefault(PowerContent.STORED_ROTATION.get(), 0) == charge, "The dropped item has no charge: " + drop);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, drop.copy());
        helper.placeAt(player, player.getMainHandItem(), line(1).below(), Direction.UP);
        AccumulatorBlockEntity placed = helper.getBlockEntity(line(1));
        helper.assertTrue(placed.charge() == charge, "The placed accumulator has no charge");
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    private static RadioisotopeGeneratorBlockEntity generator(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, PowerContent.RADIOISOTOPE_GENERATOR.get());
        shaft(helper, pos.above(), Axis.Y);
        shaft(helper, pos.below(), Axis.Y);
        return helper.getBlockEntity(pos);
    }

    private static void generatorDecays(GameTestHelper helper) {
        MachineRecipe recipe = recipe(helper, MachineRecipeType.DECAY, r -> true);
        BlockPos pos = MachineTests.MACHINE;
        RadioisotopeGeneratorBlockEntity generator = generator(helper, pos);
        MachineTests.fill(generator, recipe);
        int speed = recipe.speed() > 0 ? recipe.speed() : 16;
        helper.startSequence()
            .thenWaitUntil(() -> assertAbsoluteSpeed(helper, pos.above(), speed))
            .thenExecute(() -> {
                assertAbsoluteSpeed(helper, pos.below(), speed);
                assertCapacity(helper, pos.above(), recipe.energy());
                helper.assertTrue(helper.getBlockState(pos).getValue(RadioisotopeGeneratorBlock.HEAT) > 0, "The generator is cold");
            })
            .thenWaitUntil(() -> helper.assertTrue(generator.inventory().getItem(1).is(recipe.results().get(0).stack().getItem()), "No daughter product"))
            .thenWaitUntil(() -> assertAbsoluteSpeed(helper, pos.above(), 0))
            .thenExecute(() -> helper.assertTrue(generator.inventory().getItem(0).isEmpty(), "The isotope is still there"))
            .thenSucceed();
    }

    /** Isotope in with a hopper on one side, daughter product out with a funnel on the other. */
    private static void generatorFunnel(GameTestHelper helper) {
        MachineRecipe recipe = recipe(helper, MachineRecipeType.DECAY, r -> true);
        BlockPos pos = MachineTests.MACHINE;
        helper.setBlock(pos, PowerContent.RADIOISOTOPE_GENERATOR.get());
        helper.setBlock(pos.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        helper.setBlock(pos.east(), AllBlocks.ANDESITE_FUNNEL.get().defaultBlockState().setValue(FunnelBlock.FACING, Direction.EAST).setValue(FunnelBlock.EXTRACTING, true));
        HopperBlockEntity hopper = helper.getBlockEntity(pos.west());
        hopper.setItem(0, recipe.items().get(0).displayStacks().get(0).copy());
        hopper.setItem(1, new ItemStack(Items.COBBLESTONE));
        helper.succeedWhen(() -> {
            helper.assertItemEntityPresent(recipe.results().get(0).stack().getItem(), pos.east(), 2);
            helper.assertTrue(hopper.getItem(1).is(Items.COBBLESTONE), "The generator took cobblestone");
        });
    }

    /** A decay takes hours, so its progress has to survive when the chunk is loaded again. */
    private static void generatorReload(GameTestHelper helper) {
        MachineRecipe recipe = recipe(helper, MachineRecipeType.DECAY, r -> r.duration() > 10000);
        BlockPos pos = MachineTests.MACHINE;
        MachineTests.fill(generator(helper, pos), recipe);
        helper.startSequence()
            .thenIdle(60)
            .thenExecute(() -> {
                BlockEntity old = helper.getBlockEntity(pos);
                CompoundTag saved = old.saveWithFullMetadata(helper.getLevel().registryAccess());
                helper.assertTrue(saved.getFloat("Progress") > 40, "No progress before the reload");
                BlockPos absolute = helper.absolutePos(pos);
                helper.getLevel().removeBlockEntity(absolute);
                helper.getLevel().setBlockEntity(BlockEntity.loadStatic(absolute, helper.getBlockState(pos), saved, helper.getLevel().registryAccess()));
            })
            .thenIdle(20)
            .thenExecute(() -> {
                float progress = helper.<BlockEntity>getBlockEntity(pos).saveWithFullMetadata(helper.getLevel().registryAccess()).getFloat("Progress");
                helper.assertTrue(progress > 60, "Progress was lost: " + progress);
                assertAbsoluteSpeed(helper, pos.above(), recipe.speed() > 0 ? recipe.speed() : 16);
            })
            .thenSucceed();
    }

    private static void generatorBurns(GameTestHelper helper) {
        BlockPos pos = MachineTests.MACHINE;
        RadioisotopeGeneratorBlockEntity generator = generator(helper, pos);
        helper.setBlock(pos.above(), Blocks.AIR);
        MachineTests.fill(generator, recipe(helper, MachineRecipeType.DECAY, r -> r.duration() > 1000));
        Husk[] husks = new Husk[2];
        helper.startSequence()
            .thenExecuteAfter(5, () -> {
                husks[0] = helper.spawnWithNoFreeWill(EntityType.HUSK, pos.above());
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    husks[0].setItemSlot(slot, ItemStack.EMPTY);
                }
            })
            .thenWaitUntil(() -> helper.assertTrue(husks[0].getHealth() < husks[0].getMaxHealth(), "Bare feet are not hurt"))
            .thenExecute(() -> {
                husks[0].discard();
                husks[1] = helper.spawnWithNoFreeWill(EntityType.HUSK, pos.above());
                husks[1].setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            })
            .thenIdle(40)
            .thenExecute(() -> {
                helper.assertTrue(husks[1].getHealth() == husks[1].getMaxHealth(), "Shoes do not protect");
                husks[1].discard();
            })
            .thenSucceed();
    }

    private static void solarDay(GameTestHelper helper) {
        BlockPos pos = MachineTests.MACHINE;
        helper.setBlock(pos, PowerContent.SOLAR_ARRAY.get());
        shaft(helper, pos.below(), Axis.Y);
        helper.setDayTime(6000);
        helper.startSequence()
            .thenWaitUntil(() -> assertCapacity(helper, pos.below(), SolarArrayBlockEntity.STEPS * SolarArrayBlockEntity.STEP_OUTPUT))
            .thenExecute(() -> {
                assertAbsoluteSpeed(helper, pos.below(), SolarArrayBlockEntity.SPEED);
                helper.setDayTime(1000);
            })
            .thenWaitUntil(() -> assertCapacity(helper, pos.below(), 2 * SolarArrayBlockEntity.STEP_OUTPUT))
            .thenExecute(() -> helper.setDayTime(18000))
            .thenWaitUntil(() -> assertAbsoluteSpeed(helper, pos.below(), 0))
            .thenExecute(() -> {
                helper.setDayTime(6000);
                helper.setBlock(pos.above(2), Blocks.STONE);
            })
            .thenIdle(90)
            .thenExecute(() -> assertAbsoluteSpeed(helper, pos.below(), 0))
            .thenSucceed();
    }
}

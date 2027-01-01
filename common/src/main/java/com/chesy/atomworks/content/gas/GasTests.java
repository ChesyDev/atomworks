package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.content.reaction.GasClouds;
import net.minecraft.world.phys.Vec3;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

final class GasTests {
    private static final BlockPos INTAKE = MachineTests.MACHINE;
    private static final BlockPos FRONT = INTAKE.north();
    private static final BlockPos BASE = new BlockPos(4, 1, 4);
    private static final BlockPos PIG = new BlockPos(4, 1, 4);

    private GasTests() {
    }

    static void init() {
        intake("air", helper -> { }, () -> ModFluids.get("air"));
        intake("natural_gas", helper -> helper.setBlock(FRONT.north(2), GasContent.NATURAL_GAS_VENT.get()), () -> ModFluids.get("natural_gas"));
        intake("vent_in_the_ground", helper -> helper.setBlock(FRONT.north().below(), GasContent.BRIMSTONE_VENT.get()), () -> ModFluids.get("sulfur_dioxide"));
        intake("vent_behind_a_wall", helper -> {
            helper.setBlock(FRONT.north(), Blocks.STONE);
            helper.setBlock(FRONT.north(2), GasContent.NATURAL_GAS_VENT.get());
        }, () -> ModFluids.get("air"));
        intake("water", helper -> {
            for (BlockPos wall : new BlockPos[]{FRONT.below(), FRONT.north(), FRONT.east(), FRONT.west()}) {
                helper.setBlock(wall, Blocks.GLASS);
            }
            helper.setBlock(FRONT, Blocks.WATER);
        }, () -> Fluids.WATER);
        ModGameTests.add("intake_blocked", 100, helper -> {
            helper.setBlock(FRONT, Blocks.STONE);
            AtmosphericIntakeBlockEntity intake = placeIntake(helper);
            helper.runAfterDelay(60, () -> {
                helper.assertTrue(intake.tank().isEmpty(), "Works although the front is blocked");
                helper.succeed();
            });
        });
        ModGameTests.add("intake_pushes", 300, helper -> {
            FluidTankBlockEntity tank = pipeline(helper, 3);
            helper.succeedWhen(() -> helper.assertTrue(tank.getTankInventory().getFluidAmount() > 500, "Only " + tank.getTankInventory().getFluidAmount() + " mB arrived"));
        });
        ModGameTests.add("intake_too_far", 200, helper -> {
            FluidTankBlockEntity tank = pipeline(helper, 4);
            helper.runAfterDelay(150, () -> {
                helper.assertTrue(tank.getTankInventory().isEmpty(), "A slow fan pushes too far");
                helper.succeed();
            });
        });
        ModGameTests.add("intake_stops", 300, helper -> {
            FluidTankBlockEntity tank = pipeline(helper, 3);
            helper.runAfterDelay(120, () -> helper.setBlock(INTAKE.south(), Blocks.AIR));
            helper.runAfterDelay(140, () -> {
                long amount = tank.getTankInventory().getFluidAmount();
                helper.assertTrue(amount > 0, "Nothing arrived before the stop");
                helper.runAfterDelay(60, () -> {
                    helper.assertTrue(tank.getTankInventory().getFluidAmount() == amount, "It pushes without rotation");
                    helper.succeed();
                });
            });
        });
        ModGameTests.add("intake_rate", 160, helper -> {
            AtmosphericIntakeBlockEntity intake = placeIntake(helper);
            helper.runAfterDelay(20, () -> {
                int before = intake.tank().amount();
                helper.runAfterDelay(100, () -> {
                    int made = intake.tank().amount() - before;
                    helper.assertTrue(Math.abs(made - 1000) <= 50, "Expected about 1000 mB in 100 ticks at 64 RPM, got " + made);
                    helper.succeed();
                });
            });
        });

        for (String fluid : new String[]{"natural_gas", "liquid_air", "noble_gas_mix", "brine"}) {
            ModGameTests.add("column_" + fluid, 600, helper -> runColumn(helper, ModFluids.get(fluid)));
        }
        ModGameTests.add("column_too_short", 160, GasTests::shortColumn);
        ModGameTests.add("column_numbers", 60, GasTests::numbers);
        ModGameTests.add("column_keeps_contents", 60, GasTests::keepsContents);

        openPipe("poison", "chlorine", pig -> pig.hasEffect(MobEffects.POISON));
        openPipe("cold", "liquid_nitrogen", pig -> pig.getTicksFrozen() > 0 && pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN));
        openPipe("helium", "helium", pig -> pig.hasEffect(MobEffects.SLOW_FALLING));
        openPipe("choke", "argon", pig -> pig.getAirSupply() < pig.getMaxAirSupply());
        ModGameTests.add("pipe_blast", 300, helper -> {
            Pig pig = vent(helper, "hydrogen");
            Vec3 above = helper.absoluteVec(Vec3.atCenterOf(PIG).add(0, 1, 0));
            // The pig bumps into the wall of the pit when it spawns.
            helper.runAfterDelay(20, () -> pig.setHealth(pig.getMaxHealth()));
            helper.runAfterDelay(140, () -> {
                float amount = GasClouds.amountAt(helper.getLevel(), above);
                helper.assertTrue(amount > 200, "Only " + amount + " mB of the leak stayed in the air");
                helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "Hydrogen hurts without a flame");
                helper.setBlock(PIG.east(), Blocks.CAMPFIRE);
                helper.succeedWhen(() -> helper.assertTrue(pig.getHealth() < pig.getMaxHealth() - 3, "The leak did not explode"));
            });
        });
        ModGameTests.add("pipe_fire", 200, helper -> {
            Pig pig = vent(helper, "methane");
            helper.runAfterDelay(80, () -> {
                helper.assertFalse(pig.isOnFire(), "Methane burns without a flame");
                helper.setBlock(PIG.east(), Blocks.CAMPFIRE);
                helper.succeedWhen(() -> helper.assertTrue(pig.isOnFire(), "Methane does not burn next to a fire"));
            });
        });
    }

    private static void intake(String name, Consumer<GameTestHelper> scene, Supplier<Fluid> expected) {
        ModGameTests.add("intake_" + name, 200, helper -> {
            scene.accept(helper);
            AtmosphericIntakeBlockEntity intake = placeIntake(helper);
            helper.succeedWhen(() -> assertTank(helper, intake.tank(), expected.get(), 200));
        });
    }

    /** Pipes straight up from a slow intake with a tank at the end. */
    private static FluidTankBlockEntity pipeline(GameTestHelper helper, int pipes) {
        helper.setBlock(INTAKE, facingNorth(GasContent.ATMOSPHERIC_INTAKE.get()));
        MachineTests.motor(helper, INTAKE.south(), Direction.NORTH, 16);
        for (int i = 1; i <= pipes; i++) {
            helper.setBlock(INTAKE.above(i), AllBlocks.GLASS_FLUID_PIPE.getDefaultState().setValue(GlassFluidPipeBlock.AXIS, Direction.Axis.Y));
        }
        helper.setBlock(INTAKE.above(pipes + 1), AllBlocks.FLUID_TANK.get());
        return MachineTests.entity(helper, INTAKE.above(pipes + 1));
    }

    private static AtmosphericIntakeBlockEntity placeIntake(GameTestHelper helper) {
        helper.setBlock(INTAKE, facingNorth(GasContent.ATMOSPHERIC_INTAKE.get()));
        MachineTests.motor(helper, INTAKE.south(), Direction.NORTH, 64);
        return MachineTests.entity(helper, INTAKE);
    }

    private static BlockState facingNorth(Block block) {
        return block.defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH);
    }

    private static void assertTank(GameTestHelper helper, MachineTank tank, Fluid fluid, int amount) {
        helper.assertTrue(tank.fluid() == fluid && tank.amount() >= amount,
            "Expected " + amount + " mB of " + BuiltInRegistries.FLUID.getKey(fluid) + ", got " + tank.amount() + " mB of " + BuiltInRegistries.FLUID.getKey(tank.fluid()));
    }

    private static DistillationBaseBlockEntity placeColumn(GameTestHelper helper, int trays) {
        helper.setBlock(BASE, facingNorth(GasContent.DISTILLATION_BASE.get()));
        for (int i = 1; i <= trays; i++) {
            helper.setBlock(BASE.above(i), GasContent.DISTILLATION_TRAY.get());
        }
        MachineTests.motor(helper, BASE.south(), Direction.NORTH, 256);
        return MachineTests.entity(helper, BASE);
    }

    private static DistillationTrayBlockEntity tray(GameTestHelper helper, int number) {
        return MachineTests.entity(helper, BASE.above(number));
    }

    /** Every output has to be in the tray with its number and nowhere else. */
    private static void runColumn(GameTestHelper helper, Fluid fluid) {
        MachineRecipe recipe = DistillationBaseBlockEntity.recipeFor(helper.getLevel(), fluid);
        if (recipe == null) {
            helper.fail("No distillation recipe for " + BuiltInRegistries.FLUID.getKey(fluid));
            return;
        }
        DistillationBaseBlockEntity base = placeColumn(helper, recipe.fluidResults().size());
        base.tanks().get(0).set(fluid, recipe.fluids().get(0).amount());
        helper.succeedWhen(() -> {
            for (int i = 0; i < recipe.fluidResults().size(); i++) {
                FluidAmount result = recipe.fluidResults().get(i);
                assertTank(helper, tray(helper, i + 1).tank(), result.fluid(), result.amount());
            }
            helper.assertTrue(recipe.results().stream().noneMatch(result -> result.chance() >= 1) || !base.inventory().getItem(0).isEmpty(), "The solid product is missing in the base");
            helper.assertTrue(base.tanks().get(0).isEmpty(), "Input was not used up");
        });
    }

    private static void shortColumn(GameTestHelper helper) {
        DistillationBaseBlockEntity base = placeColumn(helper, 2);
        base.tanks().get(0).set(ModFluids.get("natural_gas"), 1000);
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(base.tanks().get(0).amount() == 1000 && tray(helper, 1).tank().isEmpty(), "Two trays are not enough for three outputs");
            helper.assertTrue(base.waitReasons().equals(List.of(GoggleText.reason("column_missing", 1))), "Goggles show " + base.waitReasons());
            helper.setBlock(BASE.above(3), GasContent.DISTILLATION_TRAY.get());
            helper.succeedWhen(() -> assertTank(helper, tray(helper, 3).tank(), ModFluids.get("helium"), 1));
        });
    }

    private static void numbers(GameTestHelper helper) {
        placeColumn(helper, 4);
        assertTray(helper, 1, 1, false);
        assertTray(helper, 4, 4, true);
        helper.setBlock(BASE.above(3), Blocks.AIR);
        assertTray(helper, 2, 2, true);
        assertTray(helper, 4, 0, true);
        helper.setBlock(BASE.above(3), GasContent.DISTILLATION_TRAY.get());
        assertTray(helper, 3, 3, false);
        assertTray(helper, 4, 4, true);
        helper.succeed();
    }

    private static void assertTray(GameTestHelper helper, int height, int number, boolean cap) {
        BlockState state = helper.getBlockState(BASE.above(height));
        helper.assertTrue(state.getValue(DistillationTrayBlock.LEVEL) == number && state.getValue(DistillationTrayBlock.CAP) == cap, "Tray at height " + height + " is " + state);
    }

    private static void keepsContents(GameTestHelper helper) {
        placeColumn(helper, 2);
        tray(helper, 1).tank().set(ModFluids.get("argon"), 500);
        tray(helper, 2).tank().set(ModFluids.get("neon"), 700);
        helper.destroyBlock(BASE);
        helper.destroyBlock(BASE.above(1));
        helper.runAfterDelay(5, () -> {
            assertTank(helper, tray(helper, 2).tank(), ModFluids.get("neon"), 700);
            helper.succeed();
        });
    }

    private static void openPipe(String name, String fluid, Predicate<Pig> effect) {
        ModGameTests.add("pipe_" + name, 200, helper -> {
            Pig pig = vent(helper, fluid);
            helper.succeedWhen(() -> helper.assertTrue(effect.test(pig), "No effect from " + fluid));
        });
    }

    /** A pump empties a tray through an open pipe end above a pig in a narrow pit. */
    private static Pig vent(GameTestHelper helper, String fluid) {
        BlockPos source = new BlockPos(1, 2, 4);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(PIG.relative(side), Blocks.GLASS);
        }
        helper.setBlock(source, GasContent.DISTILLATION_TRAY.get());
        helper.setBlock(source.east(), AllBlocks.MECHANICAL_PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
        helper.setBlock(source.east(2), AllBlocks.GLASS_FLUID_PIPE.get().defaultBlockState().setValue(GlassFluidPipeBlock.AXIS, Direction.Axis.X));
        helper.setBlock(source.east().above(), AllBlocks.COGWHEEL.get().defaultBlockState().setValue(CogWheelBlock.AXIS, Direction.Axis.X));
        MachineTests.motor(helper, source.east(2).above(), Direction.WEST, 128);
        DistillationTrayBlockEntity tray = MachineTests.entity(helper, source);
        helper.onEachTick(() -> tray.tank().set(ModFluids.get(fluid), 4000));
        return helper.spawnWithNoFreeWill(EntityType.PIG, PIG);
    }
}

package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.content.chemistry.ElectrolyzerBlockEntity.Port;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.machine.TallMachineBlock;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.fluid.ItemFluid;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModItems;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class ChemistryTests {
    private static final BlockPos POS = MachineTests.MACHINE;

    private ChemistryTests() {
    }

    static void init() {
        MachineTests.addRecipeTests(ChemistryContent.ELECTROLYZER, Direction.SOUTH);
        MachineTests.addRecipeTests(ChemistryContent.CHEMICAL_REACTOR, Direction.SOUTH);
        MachineTests.addRecipeTests(ChemistryContent.CENTRIFUGE, Direction.DOWN);
        ModGameTests.add("electrolyzer_ports", 40, ChemistryTests::ports);
        ModGameTests.add("electrolyzer_port_rule", 40, ChemistryTests::portRule);
        ModGameTests.add("electrolyzer_two_gases", 400, helper -> products(helper, "electrolysis/water", "hydrogen", "oxygen"));
        ModGameTests.add("electrolyzer_one_gas", 400, helper -> products(helper, "electrolysis/bittern", null, "chlorine"));
        ModGameTests.add("electrolyzer_light", 400, ChemistryTests::light);
        ModGameTests.add("electrolyzer_pump", 800, ChemistryTests::pump);
        ModGameTests.add("chemical_reactor_catalyst", 400, ChemistryTests::catalyst);
        ModGameTests.add("chemical_reactor_upper_half", 40, ChemistryTests::upperHalf);
        ModGameTests.add("chemical_reactor_waits", 200, ChemistryTests::reactorWaits);
        ModGameTests.add("centrifuge_waits", 200, ChemistryTests::centrifugeWaits);
    }

    /** A player with an empty canister gets each product only on its own side, for every direction the machine can look. */
    private static void ports(GameTestHelper helper) {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            helper.setBlock(POS, ChemistryContent.ELECTROLYZER.get().defaultBlockState().setValue(ElectrolyzerBlock.HORIZONTAL_FACING, front));
            ElectrolyzerBlockEntity machine = MachineTests.entity(helper, POS);
            machine.tanks().get(0).set(ModFluids.get("brine"), 1000);
            machine.tanks().get(1).set(ModFluids.get("hydrogen"), 1000);
            machine.tanks().get(2).set(ModFluids.get("chlorine"), 1000);
            for (Direction side : Direction.values()) {
                Fluid expected = side == front.getClockWise() ? ModFluids.get("hydrogen") : side == front.getCounterClockWise() ? ModFluids.get("chlorine") : Fluids.EMPTY;
                Fluid found = drain(helper, side);
                helper.assertTrue(found == expected, "Facing " + front + " gives " + found + " on side " + side);
            }
            helper.assertTrue(machine.tanks().get(0).amount() == 1000, "The input was drained");
            for (Direction side : new Direction[]{front, front.getOpposite(), Direction.UP, Direction.DOWN}) {
                machine.tanks().get(0).set(Fluids.EMPTY, 0);
                pour(helper, side, "brine");
                helper.assertTrue(machine.tanks().get(0).amount() == 1000, "No input through side " + side + " while facing " + front);
            }
            machine.tanks().get(0).set(Fluids.EMPTY, 0);
            pour(helper, front.getClockWise(), "brine");
            pour(helper, front.getCounterClockWise(), "brine");
            helper.assertTrue(machine.tanks().get(0).isEmpty(), "A product port took the input");
        }
        helper.succeed();
    }

    private static Fluid drain(GameTestHelper helper, Direction side) {
        Player player = MachineTests.mockPlayer(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.stack("canister"));
        click(helper, POS, player, side);
        FluidAmount contents = FluidAmount.EMPTY;
        for (ItemStack stack : player.getInventory().items) {
            contents = ItemFluid.get(stack).isEmpty() ? contents : ItemFluid.get(stack);
        }
        return contents.fluid();
    }

    private static void pour(GameTestHelper helper, Direction side, String fluid) {
        Player player = MachineTests.mockPlayer(helper, GameType.SURVIVAL);
        ItemStack canister = ModItems.stack("canister");
        ItemFluid.set(canister, new FluidAmount(ModFluids.get(fluid), 1000));
        player.setItemInHand(InteractionHand.MAIN_HAND, canister);
        click(helper, POS, player, side);
    }

    private static void click(GameTestHelper helper, BlockPos pos, Player player, Direction side) {
        BlockPos absolute = helper.absolutePos(pos);
        helper.useBlock(pos, player, new BlockHitResult(Vec3.atCenterOf(absolute).relative(side, 0.5), side, absolute, false));
    }

    private static void portRule(GameTestHelper helper) {
        helper.assertTrue(ElectrolyzerBlockEntity.portOf(recipe(helper, "electrolysis/water"), 0) == Port.CATHODE, "Hydrogen belongs to the cathode");
        helper.assertTrue(ElectrolyzerBlockEntity.portOf(recipe(helper, "electrolysis/water"), 1) == Port.ANODE, "Oxygen belongs to the anode");
        helper.assertTrue(ElectrolyzerBlockEntity.portOf(recipe(helper, "electrolysis/bittern"), 0) == Port.ANODE, "Chlorine next to a metal belongs to the anode");
        helper.succeed();
    }

    /** Runs a recipe and looks at what each side offers after it. */
    private static void products(GameTestHelper helper, String recipe, String cathode, String anode) {
        ElectrolyzerBlockEntity machine = electrolyzer(helper);
        MachineTests.fill(machine, recipe(helper, recipe));
        helper.succeedWhen(() -> {
            offers(helper, machine, Direction.EAST, cathode);
            offers(helper, machine, Direction.WEST, anode);
            for (Direction side : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.UP, Direction.DOWN}) {
                helper.assertTrue(machine.getTanks(side).stream().noneMatch(MachineTank::isOutput), "Side " + side + " offers a product");
            }
        });
    }

    private static void offers(GameTestHelper helper, ElectrolyzerBlockEntity machine, Direction side, String fluid) {
        Fluid expected = fluid == null ? Fluids.EMPTY : ModFluids.get(fluid);
        helper.assertTrue(machine.getTanks(side).size() == 1 && machine.getTanks(side).get(0).fluid() == expected, "Side " + side + " does not offer " + fluid);
    }

    private static ElectrolyzerBlockEntity electrolyzer(GameTestHelper helper) {
        helper.setBlock(POS, ChemistryContent.ELECTROLYZER.get().defaultBlockState().setValue(ElectrolyzerBlock.HORIZONTAL_FACING, Direction.NORTH));
        MachineTests.motor(helper, POS.south(), Direction.NORTH, 256);
        return MachineTests.entity(helper, POS);
    }

    /** The light goes on with the work and off after it, without cutting the machine from its shaft. */
    private static void light(GameTestHelper helper) {
        ElectrolyzerBlockEntity machine = electrolyzer(helper);
        MachineTests.fill(machine, recipe(helper, "electrolysis/water"));
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertBlockProperty(POS, ElectrolyzerBlock.LIT, true))
            .thenWaitUntil(() -> helper.assertBlockProperty(POS, ElectrolyzerBlock.LIT, false))
            .thenExecute(() -> helper.assertTrue(Math.abs(machine.getSpeed()) == 256, "Lost the rotation"))
            .thenSucceed();
    }

    /** A Create pump on the left side gets hydrogen. After the machine was turned around it sits on the other port and gets chlorine. */
    private static void pump(GameTestHelper helper) {
        BlockPos pump = POS.east();
        BlockPos target = pump.east();
        BlockState north = ChemistryContent.ELECTROLYZER.get().defaultBlockState().setValue(ElectrolyzerBlock.HORIZONTAL_FACING, Direction.NORTH);
        helper.setBlock(POS, north);
        helper.setBlock(target, AllBlocks.FLUID_TANK.get());
        helper.setBlock(pump, AllBlocks.MECHANICAL_PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
        helper.setBlock(pump.above(), AllBlocks.COGWHEEL.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        MachineTests.motor(helper, POS.above(), Direction.EAST, 64);
        ElectrolyzerBlockEntity machine = MachineTests.entity(helper, POS);
        var tank = ((FluidTankBlockEntity) MachineTests.entity(helper, target)).getTankInventory();
        var nothing = tank.getFluid();
        Runnable fill = () -> {
            machine.tanks().get(1).set(ModFluids.get("hydrogen"), 1000);
            machine.tanks().get(2).set(ModFluids.get("chlorine"), 1000);
        };
        fill.run();
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(tank.getFluid().getFluid() == ModFluids.get("hydrogen"), "No hydrogen on the left side"))
            .thenExecute(() -> {
                KineticBlockEntity.switchToBlockState(helper.getLevel(), helper.absolutePos(POS), north.setValue(ElectrolyzerBlock.HORIZONTAL_FACING, Direction.SOUTH));
                machine.tanks().get(1).set(Fluids.EMPTY, 0);
                tank.setFluid(nothing);
            })
            .thenIdle(20)
            .thenExecute(fill)
            .thenWaitUntil(() -> helper.assertTrue(!tank.getFluid().isEmpty(), "Nothing flows after turning"))
            .thenExecute(() -> helper.assertTrue(tank.getFluid().getFluid() == ModFluids.get("chlorine"), "The pump still draws from the old port"))
            .thenSucceed();
    }

    private static ChemicalReactorBlockEntity reactor(GameTestHelper helper, int speed) {
        BlockState lower = ChemistryContent.CHEMICAL_REACTOR.get().defaultBlockState().setValue(ChemicalReactorBlock.HORIZONTAL_FACING, Direction.NORTH);
        helper.setBlock(POS, lower);
        helper.setBlock(POS.above(), lower.setValue(TallMachineBlock.HALF, DoubleBlockHalf.UPPER));
        MachineTests.motor(helper, POS.south(), Direction.NORTH, speed);
        return MachineTests.entity(helper, POS);
    }

    /** The catalyst survives the reaction and only comes back while sneaking. */
    private static void catalyst(GameTestHelper helper) {
        ChemicalReactorBlockEntity machine = reactor(helper, 256);
        MachineTests.fill(machine, recipe(helper, "reacting/hydrogen_recombiner"));
        ItemStack palladium = ModItems.stack("palladium_dust");
        int slot = machine.inventory().slots(MachineInventory.Role.CATALYST)[0];
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(machine.tanks().get(3).fluid() == Fluids.WATER, "No water yet"))
            .thenExecute(() -> {
                helper.assertTrue(ItemStack.isSameItem(machine.inventory().getItem(slot), palladium), "The catalyst was used up");
                Player player = MachineTests.mockPlayer(helper, GameType.SURVIVAL);
                click(helper, POS, player, Direction.NORTH);
                helper.assertTrue(!machine.inventory().getItem(slot).isEmpty(), "The catalyst came back without sneaking");
                player.setShiftKeyDown(true);
                click(helper, POS.above(), player, Direction.NORTH);
                helper.assertTrue(machine.inventory().getItem(slot).isEmpty() && player.getInventory().contains(palladium), "Sneaking did not give the catalyst back");
            })
            .thenSucceed();
    }

    private static void upperHalf(GameTestHelper helper) {
        ChemicalReactorBlockEntity machine = reactor(helper, 0);
        Player player = MachineTests.mockPlayer(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.stack("sulfur_dust").copyWithCount(5));
        click(helper, POS.above(), player, Direction.EAST);
        helper.assertTrue(machine.inventory().getItem(0).getCount() == 5, "The upper half did not take the item");
        ItemStack canister = ModItems.stack("canister");
        ItemFluid.set(canister, new FluidAmount(ModFluids.get("oxygen"), 1000));
        player.setItemInHand(InteractionHand.MAIN_HAND, canister);
        click(helper, POS.above(), player, Direction.EAST);
        helper.assertTrue(machine.tanks().get(0).fluid() == ModFluids.get("oxygen"), "The upper half did not take the gas");
        helper.succeed();
    }

    private static void reactorWaits(GameTestHelper helper) {
        ChemicalReactorBlockEntity machine = reactor(helper, 64);
        MachineRecipe ammonia = recipe(helper, "reacting/ammonia");
        MachineTests.fill(machine, ammonia);
        int slot = machine.inventory().slots(MachineInventory.Role.CATALYST)[0];
        ItemStack iron = machine.inventory().removeItemNoUpdate(slot);
        machine.inventory().setChanged();
        helper.startSequence()
            .thenWaitUntil(() -> waitsFor(helper, machine, "missing_catalyst"))
            .thenExecute(() -> machine.inventory().setItem(slot, iron))
            .thenWaitUntil(() -> waitsFor(helper, machine, "needs_heat"))
            .thenExecute(() -> {
                MachineTests.fill(machine, recipe(helper, "reacting/hydrogen_recombiner"));
                machine.tanks().get(3).set(Fluids.WATER, 4000);
            })
            .thenWaitUntil(() -> waitsFor(helper, machine, "output_full"))
            .thenExecute(() -> machine.tanks().get(3).set(Fluids.EMPTY, 0))
            .thenWaitUntil(() -> helper.assertTrue(machine.isRunning() && machine.waitReasons().isEmpty(), "Still waits"))
            .thenSucceed();
    }

    private static void centrifugeWaits(GameTestHelper helper) {
        helper.setBlock(POS, ChemistryContent.CENTRIFUGE.get());
        MachineTests.motor(helper, POS.below(), Direction.UP, 32);
        CentrifugeBlockEntity machine = MachineTests.entity(helper, POS);
        MachineTests.fill(machine, recipe(helper, "centrifuging/uranium_hexafluoride"));
        helper.succeedWhen(() -> waitsFor(helper, machine, "needs_speed"));
    }

    private static void waitsFor(GameTestHelper helper, MachineBlockEntity machine, String reason) {
        helper.assertTrue(machine.waitReasons().stream().anyMatch(text -> text.getContents() instanceof TranslatableContents contents
            && contents.getKey().equals("goggles.atomworks." + reason)), "Does not wait for " + reason + " but " + machine.waitReasons());
    }

    private static MachineRecipe recipe(GameTestHelper helper, String id) {
        Recipe<?> holder = helper.getLevel().getRecipeManager().byKey(Constants.id(id)).orElse(null);
        if (holder == null || !(holder instanceof MachineRecipe recipe)) {
            throw new GameTestAssertException("No recipe " + id);
        }
        return recipe;
    }
}

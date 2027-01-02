package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.content.gas.CryogenicTankBlock;
import com.chesy.atomworks.content.nuclear.ReactorControllerBlock;
import com.chesy.atomworks.content.nuclear.ReactorControllerBlockEntity;
import com.chesy.atomworks.content.nuclear.SpentFuelRackBlock;
import com.chesy.atomworks.content.power.SteamTurbineBlock;
import com.chesy.atomworks.ponder.MachineSceneBuilder;
import com.chesy.atomworks.registry.ModFluids;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import static com.chesy.atomworks.ponder.MachineSceneBuilder.item;
import static com.chesy.atomworks.ponder.scenes.NuclearScenes.react;

public final class ReactorScenes {
    private ReactorScenes() {
    }

    public static void vessel(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("reactor_vessel", "Building a Reactor Vessel");
        scene.scaleSceneView(0.8f);
        BlockPos low = util.grid().at(3, 1, 3);
        BlockPos high = util.grid().at(6, 4, 6);
        BlockPos core = util.grid().at(4, 2, 4);
        BlockPos second = util.grid().at(5, 2, 5);
        BlockPos controller = util.grid().at(5, 3, 3);
        BlockPos waterPort = util.grid().at(3, 2, 5);
        BlockPos steamPort = util.grid().at(3, 3, 4);
        BlockPos steamTank = util.grid().at(1, 1, 4);
        Selection inside = util.select().fromTo(4, 2, 4, 5, 2, 5);
        Selection front = util.select().fromTo(3, 2, 3, 6, 4, 3).add(util.select().fromTo(3, 2, 4, 3, 4, 6));
        Selection roof = util.select().fromTo(4, 4, 4, 6, 4, 6);
        scene.slot(core, 0, item("uranium_fuel_rod", 4));
        scene.slot(second, 0, item("uranium_fuel_rod", 4));
        scene.plate(6);
        scene.show(util.select().fromTo(low, util.grid().at(6, 1, 6)), Direction.DOWN, 10);
        scene.show(util.select().fromTo(4, 2, 6, 6, 3, 6).add(util.select().fromTo(6, 2, 4, 6, 3, 5)), Direction.DOWN, 15);
        scene.step(70, util.vector().topOf(3, 1, 4))
            .text("For a big reactor, build a closed box of Reactor Casing. It can be up to 7 blocks long on every side");
        scene.idle(80);

        scene.show(inside, Direction.DOWN, 15);
        scene.step(80, util.vector().topOf(core)).colored(PonderPalette.GREEN)
            .text("Put Fission Cores and Graphite Moderators inside. Leave free space next to the Cores, water has to reach them");
        scene.idle(90);

        scene.show(front, Direction.SOUTH, 15);
        scene.show(roof, Direction.DOWN, 15);
        scene.hand(40, scene.surface(controller, Direction.NORTH), Pointing.RIGHT, ItemStack.EMPTY);
        scene.idle(7);
        scene.world().modifyBlock(controller, state -> state.setValue(ReactorControllerBlock.FORMED, true), false);
        scene.sync(controller, tag -> {
            tag.putInt("Status", 6);
            tag.putInt("Cores", 2);
            tag.put("Min", NbtUtils.writeBlockPos(low));
            tag.put("Max", NbtUtils.writeBlockPos(high));
        });
        scene.effects().indicateSuccess(controller);
        scene.step(80, scene.surface(controller, Direction.NORTH))
            .text("One Reactor Controller in the wall checks the box. Lead Glass works as a window. Click it to see what is missing");
        scene.idle(90);

        scene.show(util.select().fromTo(1, 1, 4, 2, 3, 7), Direction.EAST, 15);
        scene.openPump(util.grid().at(2, 2, 5));
        scene.step(70, scene.surface(waterPort, Direction.WEST)).colored(PonderPalette.INPUT)
            .text("Reactor Ports connect it with the outside. Pump Water into one of them");
        fillVessel(scene, controller, 72);
        scene.idle(8);

        react(scene, core, 60, 1.2f, 430);
        react(scene, second, 60, 1.2f, 430);
        scene.world().modifyBlockEntity(controller, ReactorControllerBlockEntity.class, entity -> entity.steam().set(ModFluids.get("steam"), 20000));
        scene.ramp(controller, 60, (tag, value) -> tag.putFloat("Hottest", 20 + 410 * value));
        scene.idle(20);
        scene.openPump(util.grid().at(2, 3, 4));
        scene.fill(steamTank, "steam", 20000);
        scene.step(80, scene.surface(steamPort, Direction.WEST)).colored(PonderPalette.OUTPUT)
            .text("The hot Cores boil the water. Another Port gives you Steam for a Steam Turbine");
        scene.idle(90);

        scene.hand(60, scene.surface(waterPort, Direction.UP), Pointing.DOWN, item("uranium_fuel_rod"));
        scene.step(70, scene.surface(waterPort, Direction.WEST))
            .text("Ports also take Fuel Rods and give back the used ones, so belts and funnels can do the work");
        scene.idle(80);
        scene.step(80, scene.surface(controller, Direction.NORTH)).colored(PonderPalette.RED)
            .text("A Redstone signal on the Controller slows all Cores down. At 1000 degrees it stops them on its own");
        scene.idle(90);
    }

    private static void fillVessel(MachineSceneBuilder scene, BlockPos controller, int ticks) {
        for (int i = 1; i <= 12; i++) {
            int amount = ReactorControllerBlockEntity.WATER * i / 13;
            scene.world().modifyBlockEntity(controller, ReactorControllerBlockEntity.class, entity -> entity.water().set(Fluids.WATER, amount));
            scene.idle(ticks / 12);
        }
    }

    public static void turbine(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("steam_turbine", "Turning Steam into Rotation");
        scene.scaleSceneView(0.85f);
        BlockPos first = util.grid().at(2, 1, 2);
        BlockPos last = util.grid().at(4, 1, 2);
        BlockPos gauge = util.grid().at(1, 1, 2);
        BlockPos tower = util.grid().at(3, 1, 4);
        BlockPos water = util.grid().at(2, 1, 6);
        Selection shaft = util.select().fromTo(gauge, last);
        scene.halt(shaft);
        scene.world().modifyBlock(last, state -> state.setValue(SteamTurbineBlock.FIRST, true), false);
        scene.plate(6);
        scene.show(util.select().position(last), Direction.DOWN, 15);
        scene.step(60, scene.surface(last, Direction.NORTH))
            .text("A Steam Turbine turns Steam from a Reactor Vessel into a lot of Rotational Force");
        scene.idle(70);

        scene.world().modifyBlock(last, state -> state.setValue(SteamTurbineBlock.FIRST, false), false);
        scene.show(util.select().fromTo(2, 1, 2, 3, 1, 2), Direction.EAST, 15);
        scene.step(80, util.vector().topOf(3, 1, 2)).colored(PonderPalette.GREEN)
            .text("Put up to 7 in a row. Every stage gets more out of the same Steam, and seven stages waste nothing");
        scene.idle(90);

        scene.show(util.select().position(gauge), Direction.EAST, 5);
        scene.show(util.select().fromTo(5, 1, 3, 5, 1, 7).add(util.select().position(4, 0, 7)), Direction.DOWN, 5);
        scene.show(util.select().fromTo(4, 2, 2, 5, 3, 4), Direction.DOWN, 15);
        scene.openPump(util.grid().at(5, 2, 3));
        scene.idle(15);
        scene.tank(first, 0, "steam", 4000);
        scene.sync(first, tag -> {
            tag.putFloat("Flow", 2400);
            tag.putFloat("Output", 480000);
        });
        scene.spin(shaft);
        scene.gauges(util.select().position(gauge), 0.5f);
        scene.effects().indicateSuccess(gauge);
        scene.step(70, util.vector().centerOf(4, 2, 2)).colored(PonderPalette.INPUT)
            .text("Pipes fit on every side without a shaft. It always turns with 256 RPM, more Steam gives more Stress Units");
        scene.idle(80);

        scene.show(util.select().fromTo(4, 1, 3, 4, 1, 4).add(util.select().fromTo(3, 1, 4, 3, 1, 7)), Direction.DOWN, 15);
        scene.openPump(util.grid().at(4, 1, 3));
        scene.tank(tower, 0, "exhaust_steam", 4000);
        scene.work(tower, 190).recipe(60);
        scene.step(70, util.vector().topOf(tower))
            .text("Used Steam comes out again. Pump it into a Cooling Tower");
        scene.idle(80);

        scene.show(util.select().fromTo(2, 1, 4, 2, 2, 6), Direction.DOWN, 15);
        scene.tank(tower, 1, "minecraft:water", 2000);
        scene.openPump(util.grid().at(2, 1, 5));
        scene.fill(water, "minecraft:water", 9000);
        scene.step(80, util.vector().topOf(2, 2, 6)).colored(PonderPalette.OUTPUT)
            .text("There it becomes Water again for the reactor. Only a small part gets lost");
        scene.idle(90);
    }

    public static void spentFuel(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("spent_fuel", "Cooling Spent Fuel");
        BlockPos rack = util.grid().at(3, 1, 3);
        BlockPos second = util.grid().at(2, 1, 3);
        Selection racks = util.select().fromTo(second, rack);
        scene.plate(5);
        scene.show(racks, Direction.DOWN, 15);
        scene.hand(50, util.vector().topOf(rack), Pointing.DOWN, item("hot_spent_fuel_rod"));
        scene.idle(7);
        glow(scene, rack, true);
        scene.slot(rack, 0, item("hot_spent_fuel_rod", 4));
        scene.slot(second, 0, item("hot_spent_fuel_rod", 4));
        glow(scene, second, true);
        scene.step(70, util.vector().topOf(rack)).colored(PonderPalette.RED)
            .text("Used Fuel Rods are still hot and radiate a lot. Store them in Spent Fuel Racks");
        scene.idle(80);

        scene.show(util.select().fromTo(1, 1, 1, 5, 1, 2).add(util.select().fromTo(1, 1, 4, 5, 1, 5)).add(util.select().position(1, 1, 3)).add(util.select().fromTo(4, 1, 3, 5, 1, 3)), Direction.DOWN, 5);
        scene.world().modifyBlocks(racks, state -> state.setValue(BlockStateProperties.WATERLOGGED, true), false);
        scene.idle(15);
        scene.step(70, util.vector().topOf(rack)).colored(PonderPalette.INPUT)
            .text("They only cool down under Water. The Water also stops most of the radiation");
        scene.idle(80);

        glow(scene, rack, false);
        scene.slot(rack, 0, ItemStack.EMPTY);
        scene.slot(rack, 1, item("spent_fuel_rod", 4));
        scene.overlay().showControls(util.vector().topOf(rack), Pointing.DOWN, 60).rightClick().withItem(item("spent_fuel_rod"));
        scene.idle(7);
        scene.step(70, util.vector().topOf(rack)).colored(PonderPalette.OUTPUT)
            .text("After ten minutes they are cold. Now a Centrifuge can take them apart");
        scene.idle(80);
    }

    private static void glow(MachineSceneBuilder scene, BlockPos rack, boolean on) {
        scene.world().modifyBlock(rack, state -> state.setValue(SpentFuelRackBlock.GLOWING, on), false);
    }

    public static void blanket(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("breeding_blanket", "Breeding Tritium");
        BlockPos core = util.grid().at(4, 1, 3);
        BlockPos blanket = util.grid().at(3, 1, 3);
        scene.slot(core, 0, item("uranium_fuel_rod", 4));
        react(scene, core, 1, 1, 400);
        scene.plate(5);
        scene.show(util.select().fromTo(4, 1, 3, 5, 1, 3), Direction.DOWN, 10);
        scene.show(util.select().position(blanket), Direction.EAST, 15);
        scene.step(60, util.vector().topOf(blanket))
            .text("A Breeding Blanket catches the neutrons of every Fission Core that touches it");
        scene.idle(70);

        scene.hand(50, util.vector().topOf(blanket), Pointing.DOWN, item("lithium_dust"));
        scene.idle(7);
        scene.slot(blanket, 0, item("lithium_dust", 16));
        scene.sync(blanket, tag -> tag.putFloat("Flux", 1));
        scene.step(60, scene.surface(blanket, Direction.NORTH)).colored(PonderPalette.INPUT)
            .text("Fill it with Lithium Dust by hand or with a Funnel");
        scene.idle(70);

        scene.tank(blanket, 0, "tritium", 3000);
        scene.tank(blanket, 1, "helium", 3000);
        scene.show(util.select().fromTo(3, 1, 4, 4, 2, 6).add(util.select().position(5, 0, 6)), Direction.DOWN, 15);
        scene.openPump(util.grid().at(3, 1, 4));
        scene.fill(util.grid().at(3, 1, 5), "tritium", 9000);
        scene.step(70, util.vector().topOf(3, 2, 5)).colored(PonderPalette.OUTPUT)
            .text("It gives Tritium for Fusion Reactors and some Helium");
        scene.idle(80);
        scene.step(70, util.vector().topOf(blanket)).colored(PonderPalette.GREEN)
            .text("It also counts as a wall of a Reactor Vessel");
        scene.idle(80);
    }

    public static void cryogenicTank(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("cryogenic_tank", "Storing Liquid Gases");
        BlockPos warm = util.grid().at(2, 1, 3);
        BlockPos gas = warm.south();
        BlockPos cold = util.grid().at(4, 1, 3);
        scene.world().modifyBlock(cold, state -> state.setValue(CryogenicTankBlock.TOP, true), false);
        scene.plate(5);
        scene.show(util.select().fromTo(warm, warm.above()), Direction.DOWN, 15);
        scene.fill(warm, "liquid_nitrogen", 8000);
        scene.cloud(util.vector().topOf(warm.above()), "nitrogen", new Vec3(0, 0.05, 0), 0.5f, 70);
        scene.step(70, util.vector().topOf(warm.above())).colored(PonderPalette.RED)
            .text("Liquid gases slowly boil away in normal Fluid Tanks. Bigger tanks keep them cold for longer");
        scene.idle(80);

        scene.show(util.select().fromTo(gas, gas.above()), Direction.DOWN, 15);
        scene.fill(gas, "nitrogen", 12000);
        scene.fill(warm, "liquid_nitrogen", 5000);
        scene.step(60, util.vector().topOf(gas.above()))
            .text("A tank next to it catches the gas");
        scene.idle(70);

        scene.show(util.select().position(cold), Direction.DOWN, 10);
        scene.tank(cold, 0, "liquid_nitrogen", 32000);
        scene.step(60, scene.surface(cold, Direction.WEST)).colored(PonderPalette.GREEN)
            .text("In a Cryogenic Tank nothing boils away");
        scene.idle(70);
        scene.world().modifyBlock(cold, state -> state.setValue(CryogenicTankBlock.TOP, false), false);
        scene.show(util.select().position(cold.above()), Direction.DOWN, 10);
        scene.tank(cold.above(), 0, "liquid_nitrogen", 16000);
        scene.step(60, util.vector().topOf(cold.above()))
            .text("Stack them to store more. The liquid flows down on its own");
        scene.idle(70);
    }
}

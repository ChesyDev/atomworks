package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.content.gas.GasContent;
import com.chesy.atomworks.ponder.MachineSceneBuilder;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

public final class GasScenes {
    private GasScenes() {
    }

    public static void atmosphericIntake(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("atmospheric_intake", "Collecting Air with the Atmospheric Intake");
        scene.plate(5);
        BlockPos intake = util.grid().at(3, 1, 2);
        BlockPos pump = util.grid().at(2, 1, 3);
        Selection machine = util.select().position(intake);
        scene.halt(machine);
        scene.show(machine, Direction.DOWN, 15);
        scene.step(60, scene.surface(intake, Direction.NORTH))
            .text("The Atmospheric Intake sucks in the air in front of its fan");
        scene.idle(70);

        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 1, 3, 3, 1, 6), Direction.NORTH, 10);
        scene.spin(machine);
        scene.effects().indicateSuccess(intake);
        scene.work(intake, 420).tag("Product", "atomworks:air").makes(0, "air", 200);
        scene.idle(20);
        scene.step(70, util.vector().centerOf(intake.south()))
            .text("It takes Rotational Force from behind");
        scene.idle(80);

        scene.step(80, scene.surface(intake, Direction.UP))
            .text("In the Overworld it collects Air. The Nether and the End have their own mixtures");
        scene.idle(90);

        scene.show(util.select().fromTo(2, 1, 2, 2, 2, 5), Direction.EAST, 15);
        scene.openPump(pump);
        scene.side(PonderPalette.OUTPUT, intake, Direction.WEST, 70);
        scene.step(70, scene.surface(intake, Direction.WEST)).colored(PonderPalette.OUTPUT)
            .text("It pushes the gas into pipes at the sides, the top and the bottom. Long pipes need a pump");
        scene.idle(90);

        scene.world().multiplyKineticSpeed(util.select().everywhere(), 2);
        scene.openPump(pump);
        scene.effects().rotationSpeedIndicator(intake.south(3));
        scene.idle(10);
        scene.step(60, util.vector().topOf(2, 2, 5)).colored(PonderPalette.GREEN)
            .text("More speed means more air");
        scene.idle(70);
    }

    public static void intakeSources(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("intake_sources", "Gas Vents and Seawater");
        BlockPos intake = util.grid().at(3, 1, 3);
        BlockPos vent = util.grid().at(3, 0, 2);
        BlockPos pump = util.grid().at(2, 1, 4);
        BlockPos tank = util.grid().at(2, 1, 5);
        scene.world().setBlock(vent, Blocks.SNOW_BLOCK.defaultBlockState(), false);
        scene.plate(5);
        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 1, 3, 3, 1, 6), Direction.DOWN, 5);
        scene.show(util.select().fromTo(2, 1, 3, 2, 2, 5), Direction.EAST, 20);

        scene.world().restoreBlocks(util.select().position(vent));
        scene.work(intake, 130).tag("Product", "atomworks:natural_gas").makes(0, "natural_gas", 200);
        scene.openPump(pump);
        scene.cloud(util.vector().topOf(vent), "natural_gas", util.vector().of(0, 0.03, 0.03), 0.3f, 120);
        scene.idle(10);
        scene.step(80, util.vector().topOf(vent))
            .text("In front of a Natural Gas Vent it collects Natural Gas. Vents never run dry");
        scene.idle(110);

        empty(scene, intake, tank);
        scene.world().setBlock(vent, GasContent.BRIMSTONE_VENT.get().defaultBlockState(), true);
        scene.work(intake, 130).tag("Product", "atomworks:sulfur_dioxide").makes(0, "sulfur_dioxide", 200);
        scene.openPump(pump);
        scene.cloud(util.vector().topOf(vent), "sulfur_dioxide", util.vector().of(0, 0.03, 0.03), 0.3f, 120);
        scene.idle(10);
        scene.step(80, util.vector().topOf(vent))
            .text("Brimstone Vents in the Nether give Sulfur Dioxide");
        scene.idle(110);

        empty(scene, intake, tank);
        scene.world().setBlock(vent, Blocks.SAND.defaultBlockState(), true);
        scene.idle(10);
        scene.show(util.select().fromTo(2, 1, 1, 4, 2, 2), Direction.DOWN, 15);
        scene.work(intake, 150).tag("Product", "atomworks:seawater").makes(0, "seawater", 200);
        scene.openPump(pump);
        scene.idle(10);
        scene.step(80, util.vector().topOf(vent.above()))
            .text("In oceans and at beaches it takes in Seawater, a source of salt and magnesium");
        scene.idle(110);
    }

    private static void empty(MachineSceneBuilder scene, BlockPos intake, BlockPos tank) {
        scene.tank(intake, 0, "minecraft:empty", 0);
        scene.fill(tank, "minecraft:empty", 0);
    }

    public static void cryocooler(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("cryocooler", "Making Cold Liquids with the Cryocooler");
        scene.plate(5);
        BlockPos cooler = util.grid().at(3, 1, 2);
        Selection machine = util.select().position(cooler);
        scene.halt(machine);
        scene.show(machine, Direction.DOWN, 15);
        scene.step(60, scene.surface(cooler, Direction.UP))
            .text("The Cryocooler turns gases into very cold liquids");
        scene.idle(70);

        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 1, 3, 3, 1, 6), Direction.NORTH, 10);
        scene.spin(machine);
        scene.effects().indicateSuccess(cooler);
        scene.idle(10);

        scene.show(util.select().fromTo(4, 1, 2, 4, 2, 5), Direction.WEST, 15);
        scene.openPump(util.grid().at(4, 1, 3));
        scene.side(PonderPalette.INPUT, cooler, Direction.EAST, 60);
        scene.step(60, util.vector().topOf(4, 1, 4)).colored(PonderPalette.INPUT)
            .text("Pump a gas such as Air into it...");
        scene.idle(40);
        scene.work(cooler, 400).recipe(100).uses(0, 200).makes(1, "liquid_air", 50);
        scene.idle(40);

        scene.show(util.select().fromTo(2, 1, 2, 2, 2, 5), Direction.EAST, 15);
        scene.openPump(util.grid().at(2, 1, 3));
        scene.side(PonderPalette.OUTPUT, cooler, Direction.WEST, 70);
        scene.step(70, util.vector().topOf(2, 1, 4)).colored(PonderPalette.OUTPUT)
            .text("...and get one bucket of liquid for four buckets of gas");
        scene.idle(90);

        scene.effects().rotationSpeedIndicator(cooler.south(3));
        scene.step(80, util.vector().centerOf(cooler.south(3))).colored(PonderPalette.MEDIUM)
            .text("Every gas needs a minimum speed. Helium only gets cold enough at 128 RPM");
        scene.idle(90);
    }

    public static void distillationColumn(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("distillation_column", "Splitting Fluids in a Distillation Column");
        scene.setSceneOffsetY(-1.5f);
        scene.plate(5);
        BlockPos base = util.grid().at(3, 1, 2);
        Selection machine = util.select().position(base);
        scene.halt(machine);
        scene.show(machine, Direction.DOWN, 15);
        scene.step(60, scene.surface(base, Direction.WEST))
            .text("The Distillation Base boils a mixture of fluids");
        scene.idle(70);

        scene.addKeyframe();
        for (int i = 1; i <= 4; i++) {
            scene.show(util.select().position(base.above(i)), Direction.DOWN, 6);
        }
        scene.idle(10);
        scene.note(70, scene.surface(base.above(3), Direction.WEST))
            .text("Up to six Distillation Trays fit on top of it. Each one collects one product");
        scene.idle(80);

        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 1, 3, 3, 1, 6), Direction.NORTH, 10);
        scene.spin(machine);
        scene.show(util.select().fromTo(4, 1, 2, 4, 2, 5), Direction.WEST, 15);
        scene.openPump(util.grid().at(4, 1, 3));
        scene.step(60, util.vector().topOf(4, 1, 4)).colored(PonderPalette.INPUT)
            .text("Liquid Air from a Cryocooler is a good start");
        scene.idle(40);
        scene.work(base, 460).recipe(200).uses(0, 50);
        String[] products = {"oxygen", "argon", "nitrogen", "noble_gas_mix"};
        int[] amounts = {150, 60, 260, 45};
        for (int i = 0; i < 4; i++) {
            scene.work(base.above(i + 1), 460).makes(0, products[i], amounts[i]);
        }
        scene.idle(50);

        scene.addKeyframe();
        scene.note(100, scene.surface(base.above(1), Direction.WEST)).colored(PonderPalette.BLUE)
            .text("Oxygen");
        scene.idle(10);
        scene.note(90, scene.surface(base.above(2), Direction.WEST)).colored(PonderPalette.FAST)
            .text("Argon");
        scene.idle(10);
        scene.note(80, scene.surface(base.above(3), Direction.WEST)).colored(PonderPalette.INPUT)
            .text("Nitrogen");
        scene.idle(10);
        scene.note(70, scene.surface(base.above(4), Direction.WEST)).colored(PonderPalette.OUTPUT)
            .text("Noble Gas Mix, split it again to get Helium and Neon");
        scene.idle(90);

        scene.show(util.select().fromTo(3, 2, 3, 3, 3, 5), Direction.DOWN, 15);
        scene.openPump(util.grid().at(3, 2, 3));
        scene.step(80, util.vector().topOf(3, 2, 4)).colored(PonderPalette.OUTPUT)
            .text("Take every product from its own tray. The column stops when one of them is full");
        scene.idle(100);

        scene.step(70, scene.surface(base.above(4), Direction.UP)).colored(PonderPalette.RED)
            .text("It also waits when a mixture needs more trays than there are");
        scene.idle(80);
    }
}

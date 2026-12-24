package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.ponder.MachineSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import static com.chesy.atomworks.ponder.MachineSceneBuilder.item;

public final class HeatScenes {
    private HeatScenes() {
    }

    public static void arcFurnace(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("arc_furnace", "Melting Metals in the Arc Furnace");
        scene.plate(5);
        BlockPos furnace = util.grid().at(3, 1, 2);
        Vec3 opening = util.vector().centerOf(furnace.above());
        Selection machine = util.select().fromTo(furnace, furnace.above());
        scene.halt(machine);
        scene.show(machine, Direction.DOWN, 15);
        scene.step(60, scene.surface(furnace.above(), Direction.WEST))
            .text("The Arc Furnace melts metals that are too tough for every other furnace");
        scene.idle(70);

        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 1, 3, 3, 1, 6), Direction.NORTH, 10);
        scene.spin(machine);
        scene.effects().indicateSuccess(furnace);
        scene.idle(10);
        scene.step(60, util.vector().topOf(furnace.south()))
            .text("Its electric arcs need a lot of Stress");
        scene.idle(70);

        scene.addKeyframe();
        scene.note(70, opening).colored(PonderPalette.INPUT)
            .text("Throw up to four ingredients in from above, for example Steel, Chromium and Nickel");
        scene.drop(furnace, opening, 0, item("steel_ingot", 6));
        scene.drop(furnace, opening, 1, item("chromium_dust", 2));
        scene.drop(furnace, opening, 2, item("nickel_dust"));
        scene.idle(40);

        scene.show(util.select().fromTo(3, 2, 3, 3, 3, 5), Direction.DOWN, 15);
        scene.openPump(util.grid().at(3, 2, 3));
        scene.step(70, util.vector().topOf(3, 2, 4)).colored(PonderPalette.INPUT)
            .text("Many metals burn in air. Argon keeps the air away");
        scene.idle(50);
        scene.work(furnace, 170).recipe(170).uses(0, 20);
        scene.idle(30);
        scene.step(60, scene.surface(furnace, Direction.WEST)).colored(PonderPalette.OUTPUT)
            .text("The electrodes come down and the melt begins to glow");
        scene.idle(140);

        for (int slot = 0; slot < 3; slot++) {
            scene.slot(furnace, slot, item("minecraft:air"));
        }
        scene.slot(furnace, 4, item("stainless_steel_ingot", 9));
        scene.overlay().showControls(scene.surface(furnace, Direction.NORTH), Pointing.RIGHT, 50).rightClick().withItem(item("stainless_steel_ingot"));
        scene.idle(7);
        scene.step(60, scene.surface(furnace, Direction.WEST)).colored(PonderPalette.GREEN)
            .text("Take the Stainless Steel out by hand or with a Funnel");
        scene.idle(60);
        scene.slot(furnace, 4, item("minecraft:air"));

        scene.show(util.select().fromTo(1, 1, 2, 2, 1, 3), Direction.EAST, 10);
        scene.step(60, util.vector().topOf(1, 1, 2))
            .text("Belts can feed it from the sides");
        for (int i = 0; i < 3; i++) {
            scene.world().createItemOnBelt(util.grid().at(1, 1, 2), Direction.WEST, item(i == 0 ? "steel_ingot" : i == 1 ? "chromium_dust" : "nickel_dust"));
            scene.idle(20);
        }
        scene.idle(30);
    }

    public static void crystalPuller(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("crystal_puller", "Growing Crystals in the Crystal Puller");
        scene.plate(5);
        BlockPos puller = util.grid().at(3, 1, 2);
        BlockPos saw = util.grid().at(1, 1, 2);
        Vec3 opening = util.vector().centerOf(puller.above());
        Selection machine = util.select().fromTo(puller, puller.above());
        scene.halt(machine);
        scene.show(machine, Direction.DOWN, 15);
        scene.step(60, scene.surface(puller.above(), Direction.WEST))
            .text("The Crystal Puller grows one large crystal out of a melt");
        scene.idle(70);

        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 1, 3, 3, 1, 6), Direction.NORTH, 10);
        scene.spin(machine);
        scene.effects().indicateSuccess(puller);
        scene.idle(10);
        scene.addKeyframe();
        scene.note(60, opening).colored(PonderPalette.INPUT)
            .text("Silicon and a bit of Boron Dust make a Silicon Boule");
        scene.drop(puller, opening, 0, item("silicon", 8));
        scene.drop(puller, opening, 1, item("boron_dust"));
        scene.idle(40);

        scene.show(util.select().fromTo(3, 2, 3, 3, 3, 5), Direction.DOWN, 15);
        scene.openPump(util.grid().at(3, 2, 3));
        scene.step(60, util.vector().topOf(3, 2, 4)).colored(PonderPalette.INPUT)
            .text("Fill it with Argon to keep the melt clean");
        scene.idle(60);

        scene.work(puller, 200).recipe(200).tag("Crystal", "atomworks:silicon_boule").uses(0, 20);
        scene.idle(30);
        scene.step(80, scene.surface(puller.above(), Direction.WEST)).colored(PonderPalette.OUTPUT)
            .text("It lifts the crystal very slowly. More speed helps");
        scene.idle(170);
        scene.slot(puller, 0, item("minecraft:air"));
        scene.slot(puller, 1, item("minecraft:air"));
        scene.slot(puller, 3, item("silicon_boule"));
        scene.idle(10);
        scene.overlay().showControls(scene.surface(puller.above(), Direction.NORTH), Pointing.RIGHT, 40).rightClick().withItem(item("silicon_boule"));
        scene.idle(45);
        scene.slot(puller, 3, item("minecraft:air"));

        scene.show(util.select().fromTo(1, 1, 2, 2, 1, 3), Direction.EAST, 15);
        scene.step(70, util.vector().topOf(saw)).colored(PonderPalette.GREEN)
            .text("A Mechanical Saw cuts the boule into wafers for circuits");
        ElementLink<EntityElement> boule = scene.world().createItemEntity(util.vector().topOf(saw.above()), util.vector().of(0, 0.1, 0), item("silicon_boule"));
        scene.idle(14);
        scene.world().modifyEntity(boule, Entity::discard);
        for (int i = 0; i < 4; i++) {
            scene.idle(8);
            scene.world().createItemEntity(util.vector().topOf(saw).add(0, 0.1, 0), util.vector().of(-0.04, 0.2, 0.03 * i - 0.05), item("silicon_wafer"));
        }
        scene.idle(50);
    }

    public static void laserEtcher(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("laser_etcher", "Making Circuits with the Laser Etcher");
        scene.plate(5);
        BlockPos etcher = util.grid().at(3, 3, 3);
        BlockPos depot = util.grid().at(3, 1, 1);
        BlockPos start = util.grid().at(5, 1, 3);
        Selection machine = util.select().position(etcher);
        scene.halt(machine);
        ElementLink<WorldSectionElement> stand = scene.world().showIndependentSection(util.select().position(depot), Direction.DOWN);
        scene.world().moveSection(stand, util.vector().of(0, 0, 2), 0);
        scene.idle(10);
        scene.show(machine, Direction.DOWN, 10);
        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 1, 4, 3, 1, 6), Direction.NORTH, 3);
        scene.show(util.select().position(3, 2, 4), Direction.DOWN, 3);
        scene.show(util.select().position(3, 3, 4), Direction.DOWN, 5);
        scene.spin(machine);
        scene.effects().indicateSuccess(etcher);
        scene.idle(10);
        scene.step(60, scene.surface(etcher, Direction.WEST))
            .text("The Laser Etcher works on items two blocks below it, like a Mechanical Press");
        scene.idle(70);

        scene.hand(50, scene.surface(etcher, Direction.NORTH), Pointing.RIGHT, item("ruby_lens"));
        scene.idle(7);
        scene.slot(etcher, 0, item("ruby_lens"));
        scene.step(60, scene.surface(etcher, Direction.WEST)).colored(PonderPalette.RED)
            .text("First it needs a lens. The lens decides what it makes");
        scene.idle(70);

        Vec3 table = util.vector().centerOf(depot.south(2));
        scene.world().createItemOnBeltLike(depot, Direction.NORTH, item("silicon_wafer"));
        scene.overlay().showControls(table, Pointing.UP, 30).withItem(item("silicon_wafer"));
        scene.idle(20);
        scene.work(etcher, 60).recipe(60);
        scene.idle(60);
        scene.world().removeItemsFromBelt(depot);
        scene.world().createItemOnBeltLike(depot, Direction.UP, item("basic_circuit", 2));
        scene.overlay().showControls(table, Pointing.UP, 40).withItem(item("basic_circuit"));
        scene.idle(7);
        scene.step(50, table).colored(PonderPalette.GREEN)
            .text("With a Ruby Lens, Silicon Wafers become Basic Circuits");
        scene.idle(60);

        scene.world().hideIndependentSection(stand, Direction.NORTH);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(5, 1, 4, 5, 1, 6), Direction.NORTH);
        scene.show(util.select().fromTo(1, 1, 3, 5, 1, 3), Direction.SOUTH, 15);
        scene.addKeyframe();
        scene.world().createItemOnBelt(start, Direction.EAST, item("silicon_wafer"));
        scene.idle(12);
        scene.world().createItemOnBelt(start, Direction.EAST, item("silicon_wafer"));
        hurry(scene, etcher, 130);
        scene.idle(10);
        scene.note(70, scene.surface(etcher, Direction.WEST))
            .text("It stops items on a belt until they are done");
        scene.idle(36);
        finish(scene, etcher, item("basic_circuit", 2));
        scene.idle(50);
        finish(scene, etcher, item("basic_circuit", 2));
        scene.idle(25);

        scene.hand(50, scene.surface(etcher, Direction.NORTH), Pointing.RIGHT, item("garnet_lens"));
        scene.idle(7);
        scene.slot(etcher, 0, item("garnet_lens"));
        scene.step(80, scene.surface(etcher, Direction.WEST)).colored(PonderPalette.GREEN)
            .text("A Garnet Lens makes Solar Cells, an Excimer Cell makes the traps for single atoms");
        scene.idle(20);
        hurry(scene, etcher, 60);
        scene.world().createItemOnBelt(start, Direction.EAST, item("silicon_wafer"));
        scene.idle(58);
        finish(scene, etcher, item("solar_cell"));
        scene.idle(40);
    }

    /** The recipes take longer than anybody wants to watch. */
    private static void hurry(MachineSceneBuilder scene, BlockPos etcher, int ticks) {
        scene.ramp(etcher, ticks, (tag, value) -> tag.putInt("Duration", Math.min(40, tag.getInt("Duration"))));
    }

    /** Belts in Ponder never let go of an item that a machine holds, so the scene has to exchange it. */
    private static void finish(MachineSceneBuilder scene, BlockPos etcher, ItemStack result) {
        scene.stop(etcher);
        scene.world().removeItemsFromBelt(etcher.below(2));
        scene.world().createItemOnBelt(etcher.below(2), Direction.UP, result);
    }
}

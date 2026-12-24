package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.ponder.MachineSceneBuilder;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import static com.chesy.atomworks.ponder.MachineSceneBuilder.item;

public final class ChemistryScenes {
    private ChemistryScenes() {
    }

    public static void electrolyzer(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("electrolyzer", "Splitting Fluids in the Electrolyzer");
        scene.plate(5);
        BlockPos cell = util.grid().at(3, 1, 2);
        Selection machine = util.select().position(cell);
        scene.halt(machine);
        scene.show(machine, Direction.DOWN, 15);
        scene.step(60, scene.surface(cell, Direction.UP))
            .text("The Electrolyzer splits fluids with electricity");
        scene.idle(70);

        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 1, 3, 3, 1, 6), Direction.NORTH, 10);
        scene.spin(machine);
        scene.effects().indicateSuccess(cell);
        scene.idle(10);
        scene.step(60, util.vector().centerOf(cell.south()))
            .text("It has its own dynamo, so all it needs is Rotational Force");
        scene.idle(70);

        scene.show(util.select().fromTo(3, 2, 2, 3, 3, 5), Direction.DOWN, 15);
        scene.openPump(util.grid().at(3, 2, 3));
        scene.step(60, util.vector().topOf(3, 2, 4)).colored(PonderPalette.INPUT)
            .text("Water can go in through the top, the front and the bottom");
        scene.idle(40);
        scene.work(cell, 560).recipe(200).tag("CATHODE", "atomworks:hydrogen").tag("ANODE", "atomworks:oxygen").uses(0, 160).makes(1, "hydrogen", 200).makes(2, "oxygen", 100);
        scene.idle(40);

        scene.show(util.select().fromTo(4, 1, 2, 4, 2, 5), Direction.WEST, 15);
        scene.openPump(util.grid().at(4, 1, 3));
        scene.side(PonderPalette.MEDIUM, cell, Direction.EAST, 80);
        scene.step(70, util.vector().topOf(4, 1, 4)).colored(PonderPalette.MEDIUM)
            .text("The left side is the cathode, Hydrogen comes out here");
        scene.idle(90);

        scene.show(util.select().fromTo(2, 1, 2, 2, 2, 5), Direction.EAST, 15);
        scene.openPump(util.grid().at(2, 1, 3));
        scene.side(PonderPalette.RED, cell, Direction.WEST, 80);
        scene.step(70, util.vector().topOf(2, 1, 4)).colored(PonderPalette.RED)
            .text("The right side is the anode, it gives Oxygen");
        scene.idle(100);

        scene.hand(50, scene.surface(cell, Direction.NORTH), Pointing.RIGHT, item("alumina"));
        scene.idle(10);
        scene.step(80, scene.surface(cell, Direction.WEST)).colored(PonderPalette.GREEN)
            .text("With a molten salt inside it also turns dusts into pure metals like Aluminum");
        scene.idle(50);
        scene.overlay().showControls(scene.surface(cell, Direction.NORTH), Pointing.RIGHT, 40).withItem(item("aluminum_ingot"));
        scene.idle(50);
    }

    public static void centrifuge(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("centrifuge", "Splitting Materials in the Centrifuge");
        scene.plate(5);
        BlockPos centrifuge = util.grid().at(3, 2, 3);
        BlockPos belt = util.grid().at(2, 1, 3);
        Selection machine = util.select().position(centrifuge);
        scene.halt(machine);
        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 1, 3, 3, 1, 6), Direction.DOWN, 10);
        scene.show(machine, Direction.DOWN, 10);
        scene.spin(machine);
        scene.effects().indicateSuccess(centrifuge);
        scene.idle(5);
        scene.step(60, scene.surface(centrifuge, Direction.UP))
            .text("The Centrifuge spins materials and splits them by weight");
        scene.idle(70);
        scene.side(PonderPalette.WHITE, centrifuge, Direction.DOWN, 50);
        scene.note(50, util.vector().topOf(centrifuge.below()))
            .text("Its shaft is at the bottom");
        scene.idle(60);

        scene.show(util.select().fromTo(3, 2, 4, 5, 2, 5).add(util.select().position(5, 1, 5)), Direction.DOWN, 15);
        scene.openPump(util.grid().at(3, 2, 4));
        scene.step(60, util.vector().topOf(4, 2, 5)).colored(PonderPalette.INPUT)
            .text("Pump in a slurry from the Chemical Reactor...");
        scene.idle(40);
        scene.work(centrifuge, 400).recipe(120).uses(0, 160);
        scene.idle(30);

        scene.world().showSection(util.select().fromTo(0, 0, 4, 1, 1, 5), Direction.EAST);
        scene.show(util.select().fromTo(2, 1, 1, 2, 1, 5), Direction.EAST, 5);
        scene.show(util.select().position(2, 2, 3), Direction.DOWN, 10);
        scene.step(70, scene.surface(belt.above(), Direction.WEST)).colored(PonderPalette.OUTPUT)
            .text("...and a Funnel takes out up to six different results");
        String[] results = {"alumina", "iron_dust", "alumina", "gallium_dust", "caustic_soda"};
        for (String result : results) {
            scene.world().createItemOnBelt(belt, Direction.EAST, item(result));
            scene.idle(20);
        }

        scene.hand(50, scene.surface(centrifuge, Direction.NORTH), Pointing.RIGHT, item("create:crushed_raw_gold"));
        scene.idle(10);
        scene.step(80, scene.surface(centrifuge, Direction.WEST))
            .text("Crushed ores and mixed dusts go in as items, together with a bit of acid or mercury");
        scene.idle(100);
    }

    public static void chemicalReactor(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("chemical_reactor", "Reactions in the Chemical Reactor");
        scene.setSceneOffsetY(-0.5f);
        scene.plate(5);
        BlockPos reactor = util.grid().at(3, 2, 2);
        BlockPos burner = reactor.below();
        Selection machine = util.select().fromTo(reactor, reactor.above());
        scene.halt(machine);
        scene.show(util.select().position(burner), Direction.DOWN, 5);
        scene.show(machine, Direction.DOWN, 15);
        scene.step(60, scene.surface(reactor.above(), Direction.WEST))
            .text("The Chemical Reactor mixes up to three items and three fluids");
        scene.idle(70);

        scene.world().showSection(util.select().position(4, 1, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 2, 3, 3, 2, 6), Direction.NORTH, 10);
        scene.spin(machine);
        scene.show(util.select().fromTo(4, 1, 2, 4, 2, 5), Direction.WEST, 5);
        scene.show(util.select().fromTo(2, 1, 2, 2, 2, 5), Direction.EAST, 15);
        scene.openPump(util.grid().at(4, 2, 3));
        scene.openPump(util.grid().at(2, 2, 3));
        scene.step(70, util.vector().topOf(2, 2, 4)).colored(PonderPalette.INPUT)
            .text("Nitrogen and Hydrogen can become Ammonia, but not on their own");
        scene.idle(80);

        scene.world().setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED), true);
        scene.idle(15);
        scene.step(70, scene.surface(burner, Direction.WEST)).colored(PonderPalette.OUTPUT)
            .text("Many reactions need a Blaze Burner below, some even a Super-Heated one");
        scene.idle(80);

        scene.hand(50, scene.surface(reactor, Direction.NORTH), Pointing.RIGHT, item("iron_dust"));
        scene.idle(7);
        scene.slot(reactor, 3, item("iron_dust"));
        scene.step(60, scene.surface(reactor, Direction.WEST)).colored(PonderPalette.GREEN)
            .text("Some need a catalyst too. It is never used up");
        scene.idle(30);
        scene.work(reactor, 400).recipe(150).uses(0, 60).uses(1, 180).makes(3, "ammonia", 120);
        scene.idle(40);

        scene.show(util.select().fromTo(3, 3, 3, 3, 4, 5), Direction.DOWN, 15);
        scene.openPump(util.grid().at(3, 3, 3));
        scene.step(70, util.vector().topOf(3, 3, 4)).colored(PonderPalette.OUTPUT)
            .text("Pipes, belts and funnels fit on both halves");
        scene.idle(100);

        scene.overlay().showControls(scene.surface(reactor, Direction.NORTH), Pointing.RIGHT, 50).rightClick().whileSneaking();
        scene.idle(7);
        scene.step(70, scene.surface(reactor, Direction.WEST))
            .text("Sneak and right-click with an empty hand to get the catalyst back");
        scene.idle(90);
    }
}

package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.content.nuclear.FissionCoreBlock;
import com.chesy.atomworks.ponder.MachineSceneBuilder;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.ParrotElement;
import net.createmod.ponder.api.element.ParrotPose;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

import static com.chesy.atomworks.ponder.MachineSceneBuilder.item;

public final class NuclearScenes {
    private NuclearScenes() {
    }

    /** Moves flux and temperature of a core smoothly to new values. The block shines like in the real reactor. */
    static void react(MachineSceneBuilder scene, BlockPos core, int ticks, float flux, float temperature) {
        float[] start = new float[2];
        scene.sync(core, tag -> {
            start[0] = tag.getFloat("Flux");
            start[1] = tag.getFloat("Temperature");
        });
        scene.ramp(core, ticks, (tag, value) -> {
            tag.putFloat("Flux", Mth.lerp(value, start[0], flux));
            tag.putFloat("Temperature", Mth.lerp(value, start[1], temperature));
        });
        int glow = flux < 0.05f ? 0 : flux < 0.4f ? 1 : flux < 0.8f ? 2 : 3;
        scene.world().modifyBlock(core, state -> state.setValue(FissionCoreBlock.GLOW, glow), false);
    }

    private static void heatBoiler(MachineSceneBuilder scene, BlockPos tank, int levels) {
        scene.sync(tank, tag -> {
            CompoundTag boiler = tag.getCompound("Boiler");
            boiler.putInt("ActiveHeat", levels);
            tag.put("Boiler", boiler);
        });
    }

    private static void pull(MachineSceneBuilder scene, SceneBuildingUtil util, BlockPos lever, int signal) {
        scene.world().modifyBlockEntityNBT(util.select().position(lever), AnalogLeverBlockEntity.class, tag -> tag.putInt("State", signal));
        scene.idle(1);
    }

    private static void show(MachineSceneBuilder scene, SceneBuildingUtil util, BlockPos nixie, int strength) {
        scene.world().modifyBlockEntityNBT(util.select().position(nixie), NixieTubeBlockEntity.class, tag -> tag.putInt("RedstoneStrength", strength));
    }

    public static void reactor(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("fission_reactor", "Building a Fission Reactor");
        scene.scaleSceneView(0.9f);
        BlockPos core = util.grid().at(4, 1, 3);
        BlockPos second = core.east();
        BlockPos boiler = core.above();
        BlockPos engine = util.grid().at(3, 3, 3);
        Selection rotation = util.select().fromTo(1, 3, 3, 1, 3, 4);
        scene.halt(rotation);
        scene.plate(5);
        scene.show(util.select().position(core), Direction.DOWN, 15);
        scene.hand(50, scene.surface(core, Direction.UP), Pointing.DOWN, item("uranium_fuel_rod"));
        scene.idle(7);
        scene.slot(core, 0, item("uranium_fuel_rod", 4));
        react(scene, core, 40, 0.25f, 180);
        scene.step(70, scene.surface(core, Direction.WEST))
            .text("Put up to four Fuel Rods into a Fission Core and it starts to react");
        scene.idle(80);

        scene.show(util.select().position(4, 1, 4), Direction.DOWN, 15);
        react(scene, core, 40, 0.45f, 320);
        scene.step(70, util.vector().topOf(4, 1, 4)).colored(PonderPalette.GREEN)
            .text("Graphite Moderators that touch the Core make the reaction stronger");
        scene.idle(80);

        scene.slot(second, 0, item("uranium_fuel_rod", 4));
        scene.show(util.select().fromTo(5, 1, 3, 5, 1, 4), Direction.DOWN, 15);
        react(scene, core, 40, 0.7f, 420);
        react(scene, second, 40, 0.7f, 420);
        scene.step(60, util.vector().topOf(second))
            .text("So do other running Cores");
        scene.idle(70);

        scene.show(util.select().fromTo(4, 2, 3, 5, 3, 4), Direction.DOWN, 15);
        heatBoiler(scene, boiler, 2);
        scene.step(70, scene.surface(boiler, Direction.NORTH)).colored(PonderPalette.OUTPUT)
            .text("A Fluid Tank on top becomes a boiler. One Core heats it like several Blaze Burners");
        scene.idle(80);

        scene.show(util.select().position(engine), Direction.EAST, 5);
        scene.show(rotation, Direction.DOWN, 15);
        scene.spin(rotation);
        scene.effects().indicateSuccess(util.grid().at(1, 3, 3));
        scene.step(70, scene.surface(engine, Direction.WEST))
            .text("With enough Water, Steam Engines turn the heat into Rotational Force");
        scene.idle(80);

        scene.slot(core, 0, item("uranium_fuel_rod", 2));
        scene.slot(core, 2, item("hot_spent_fuel_rod", 2));
        scene.overlay().showControls(scene.surface(core, Direction.NORTH), Pointing.RIGHT, 60).rightClick().withItem(item("hot_spent_fuel_rod"));
        scene.idle(7);
        scene.step(80, scene.surface(core, Direction.WEST)).colored(PonderPalette.MEDIUM)
            .text("Take Spent Fuel Rods out with an empty hand or a Funnel. They stay hot for a while and need a Spent Fuel Rack");
        scene.idle(90);
    }

    public static void control(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("fission_control", "Controlling a Fission Reactor");
        BlockPos core = util.grid().at(3, 1, 3);
        BlockPos drive = core.west();
        BlockPos lever = drive.west();
        BlockPos nixie = util.grid().at(3, 1, 1);
        scene.slot(core, 0, item("uranium_fuel_rod", 4));
        react(scene, core, 1, 0.9f, 500);
        scene.plate(5);
        scene.show(util.select().fromTo(3, 1, 3, 4, 1, 4), Direction.DOWN, 15);
        react(scene, core, 60, 1.3f, 900);
        scene.step(60, scene.surface(core, Direction.WEST)).colored(PonderPalette.RED)
            .text("A strong reaction makes a Core very hot");
        scene.idle(80);

        scene.show(util.select().position(drive), Direction.EAST, 15);
        scene.step(60, util.vector().topOf(drive))
            .text("A Control Rod Drive next to it can slow the reaction down");
        scene.idle(70);
        scene.show(util.select().position(lever), Direction.EAST, 15);
        for (int signal = 1; signal <= 10; signal++) {
            pull(scene, util, lever, signal);
        }
        scene.effects().indicateRedstone(lever);
        scene.sync(drive, tag -> tag.putInt("Signal", 10));
        react(scene, core, 60, 0.45f, 560);
        scene.step(70, util.vector().centerOf(lever)).colored(PonderPalette.RED)
            .text("The stronger the Redstone signal, the deeper goes the rod");
        scene.idle(80);

        scene.show(util.select().fromTo(3, 2, 3, 4, 2, 6).add(util.select().fromTo(3, 1, 5, 3, 1, 5)).add(util.select().position(5, 1, 6)), Direction.DOWN, 15);
        scene.openPump(util.grid().at(3, 2, 4));
        scene.ramp(core, 80, (tag, value) -> tag.putBoolean("Boiling", value < 1));
        scene.step(70, util.vector().centerOf(3, 2, 3)).colored(PonderPalette.INPUT)
            .text("Water or Molten Salt cools the Core when it gets too hot. Cores that touch share it");
        scene.idle(90);

        scene.show(util.select().fromTo(3, 1, 1, 3, 1, 2), Direction.SOUTH, 10);
        scene.world().toggleRedstonePower(util.select().position(3, 1, 2));
        show(scene, util, nixie, 7);
        scene.step(70, util.vector().centerOf(nixie))
            .text("A Comparator reads the temperature");
        scene.idle(80);

        for (int signal = 9; signal >= 0; signal--) {
            pull(scene, util, lever, signal);
        }
        scene.sync(drive, tag -> tag.putInt("Signal", 0));
        react(scene, core, 100, 1.4f, 1190);
        for (int strength = 8; strength <= 14; strength++) {
            show(scene, util, nixie, strength);
            scene.idle(12);
            if (strength == 8) {
                scene.step(100, scene.surface(core, Direction.UP)).colored(PonderPalette.RED)
                    .text("Never let the signal reach 15. At 1200 degrees the Core melts down");
            }
        }
        scene.idle(30);
    }

    public static void radiation(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("radiation", "Staying Safe near Radiation");
        BlockPos core = util.grid().at(4, 1, 3);
        BlockPos shield = util.grid().at(2, 1, 3);
        scene.slot(core, 0, item("uranium_fuel_rod", 4));
        react(scene, core, 1, 0.9f, 500);
        scene.plate(5);
        scene.show(util.select().fromTo(4, 1, 3, 5, 1, 4), Direction.DOWN, 15);
        scene.special().movePointOfInterest(core);
        ElementLink<ParrotElement> bird = scene.special().createBirb(util.vector().topOf(3, 0, 3), ParrotPose.FacePointOfInterestPose::new);
        scene.idle(15);
        scene.step(70, scene.surface(core, Direction.NORTH)).colored(PonderPalette.RED)
            .text("Running Cores give off radiation. Radioactive metals, fuel and waste do it all the time");
        scene.idle(80);

        scene.special().moveParrot(bird, util.vector().of(-2, 0, 0), 20);
        scene.idle(10);
        scene.step(60, util.vector().topOf(1, 1, 3))
            .text("It gets weaker with every step you take back");
        scene.idle(70);

        scene.show(util.select().fromTo(2, 1, 2, 2, 2, 4), Direction.DOWN, 15);
        scene.step(70, scene.surface(shield, Direction.WEST)).colored(PonderPalette.GREEN)
            .text("Lead Blocks and Lead Glass between you and the source stop most of it");
        scene.idle(80);

        scene.addKeyframe();
        for (String piece : new String[]{"hazmat_helmet", "hazmat_chestplate", "hazmat_leggings", "hazmat_boots"}) {
            scene.overlay().showControls(util.vector().topOf(1, 1, 3), Pointing.DOWN, 22).withItem(item(piece));
            scene.idle(24);
            if (piece.equals("hazmat_helmet")) {
                scene.note(90, util.vector().centerOf(1, 1, 3))
                    .text("Every piece of the Hazmat Suit stops a quarter. The full suit stops everything");
            }
        }
        scene.idle(10);

        scene.overlay().showControls(util.vector().topOf(1, 1, 3), Pointing.DOWN, 60).withItem(item("geiger_counter"));
        scene.idle(7);
        scene.step(60, util.vector().centerOf(1, 1, 3))
            .text("A Geiger Counter clicks faster where the radiation is strong");
        scene.idle(70);
        scene.overlay().showControls(util.vector().topOf(1, 1, 3), Pointing.DOWN, 60).withItem(item("iodine_tablets"));
        scene.idle(7);
        scene.step(60, util.vector().centerOf(1, 1, 3)).colored(PonderPalette.OUTPUT)
            .text("Did you get too much? Iodine Tablets cure Radiation Sickness");
        scene.idle(70);
    }
}

package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.ponder.MachineSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import static com.chesy.atomworks.ponder.MachineSceneBuilder.item;

public final class PowerScenes {
    private static final int FULL_CHARGE = 12_288_000;

    private PowerScenes() {
    }

    public static void gasTurbine(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("gas_turbine", "Generating Rotational Force with the Gas Turbine");
        BlockPos turbine = util.grid().at(3, 1, 2);
        BlockPos lever = turbine.above();
        Selection line = util.select().fromTo(3, 1, 2, 3, 1, 6).add(util.select().position(4, 0, 6));
        Selection pumps = util.select().position(4, 1, 3).add(util.select().position(2, 1, 3));
        scene.halt(line);
        scene.halt(pumps);
        scene.plate(5);
        scene.show(util.select().position(turbine), Direction.DOWN, 15);
        scene.step(60, scene.surface(turbine, Direction.NORTH))
            .text("The Gas Turbine burns gas and turns a shaft at its back");
        scene.idle(70);

        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().fromTo(3, 1, 3, 3, 1, 6), Direction.NORTH, 5);
        scene.show(util.select().fromTo(4, 1, 2, 4, 2, 5), Direction.WEST, 15);
        scene.side(PonderPalette.INPUT, turbine, Direction.EAST, 60);
        scene.step(60, util.vector().topOf(4, 1, 4)).colored(PonderPalette.INPUT)
            .text("Hydrogen, Methane, Ammonia and Natural Gas are good fuels");
        scene.tank(turbine, 0, "hydrogen", 2000);
        scene.idle(50);
        scene.spin(line);
        scene.spin(pumps);
        scene.openPump(util.grid().at(4, 1, 3));
        scene.gauges(util.select().fromTo(3, 1, 4, 3, 1, 5), 0.62f);
        scene.effects().indicateSuccess(turbine);
        scene.work(turbine, 290).recipe(20).uses(0, 160).makes(1, "minecraft:water", 160);
        scene.idle(20);
        scene.effects().rotationSpeedIndicator(turbine.south(4));
        scene.step(60, util.vector().topOf(turbine.south(2))).colored(PonderPalette.MEDIUM)
            .text("The fuel decides how fast and how strong it is");
        scene.idle(70);

        scene.show(util.select().fromTo(2, 1, 2, 2, 2, 5), Direction.EAST, 15);
        scene.openPump(util.grid().at(2, 1, 3));
        scene.side(PonderPalette.OUTPUT, turbine, Direction.WEST, 70);
        scene.step(70, util.vector().topOf(2, 1, 4)).colored(PonderPalette.OUTPUT)
            .text("Collect the exhaust if you like. Hydrogen burns to clean Water");
        scene.idle(90);

        scene.show(util.select().position(lever), Direction.DOWN, 15);
        scene.idle(80);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.effects().indicateRedstone(lever);
        scene.halt(line);
        scene.halt(pumps);
        scene.gauges(util.select().fromTo(3, 1, 4, 3, 1, 5), 0);
        scene.idle(10);
        scene.step(60, scene.surface(turbine, Direction.UP)).colored(PonderPalette.RED)
            .text("A Redstone signal stops it and saves fuel");
        scene.idle(70);
    }

    public static void accumulator(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("accumulator", "Storing Rotational Force in the Accumulator");
        scene.plate(5);
        BlockPos accumulator = util.grid().at(3, 1, 3);
        BlockPos fan = util.grid().at(1, 1, 3);
        BlockPos lever = accumulator.above();
        BlockPos lamp = util.grid().at(3, 1, 1);
        Selection source = util.select().fromTo(4, 1, 3, 6, 1, 3).add(util.select().position(6, 0, 4));
        Selection load = util.select().fromTo(1, 1, 3, 3, 1, 3);
        scene.world().showSection(util.select().position(6, 0, 4), Direction.UP);
        scene.show(util.select().fromTo(4, 1, 3, 6, 1, 3), Direction.WEST, 5);
        scene.show(util.select().position(accumulator), Direction.DOWN, 5);
        scene.show(util.select().fromTo(1, 1, 3, 2, 1, 3), Direction.EAST, 10);
        scene.sync(accumulator, tag -> tag.putString("Mode", "CHARGING"));
        scene.ramp(accumulator, 200, (tag, value) -> tag.putInt("Charge", (int) (FULL_CHARGE * value)));
        scene.step(70, scene.surface(accumulator, Direction.NORTH))
            .text("The Accumulator charges while its shaft turns");
        scene.idle(80);
        scene.effects().rotationSpeedIndicator(accumulator.east(2));
        scene.step(60, util.vector().topOf(accumulator.east()))
            .text("It charges faster with more speed, but also needs more Stress");
        scene.idle(80);

        scene.show(util.select().fromTo(3, 1, 1, 3, 1, 2), Direction.SOUTH, 15);
        scene.world().toggleRedstonePower(util.select().fromTo(3, 1, 1, 3, 1, 2));
        scene.effects().indicateRedstone(accumulator.north());
        scene.step(60, util.vector().topOf(lamp)).colored(PonderPalette.RED)
            .text("Comparators can read how full it is");
        scene.idle(70);

        scene.halt(source);
        scene.halt(load);
        scene.sync(accumulator, tag -> tag.putString("Mode", "IDLE"));
        scene.idle(5);
        scene.step(50, util.vector().topOf(accumulator.east(2)))
            .text("When the other generators stop...");
        scene.idle(60);
        scene.show(util.select().position(lever), Direction.DOWN, 15);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.effects().indicateRedstone(lever);
        scene.spin(source);
        scene.spin(load);
        scene.sync(accumulator, tag -> tag.putString("Mode", "DISCHARGING"));
        scene.ramp(accumulator, 170, (tag, value) -> tag.putInt("Charge", (int) (FULL_CHARGE * (1 - 0.6f * value))));
        scene.step(70, scene.surface(accumulator, Direction.WEST)).colored(PonderPalette.GREEN)
            .text("...a Redstone signal makes it give the stored rotation back at 64 RPM");
        scene.idle(80);
        scene.note(60, scene.surface(fan, Direction.WEST))
            .text("Full power lasts for ten minutes");
        scene.idle(80);
    }

    public static void solarArray(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("solar_array", "Free Rotation from the Solar Array");
        BlockPos array = util.grid().at(4, 2, 3);
        Selection all = util.select().fromTo(1, 1, 3, 4, 2, 3);
        scene.halt(all);
        for (BlockPos pos : new BlockPos[]{array, array.west(2)}) {
            scene.sync(pos, tag -> tag.putFloat("Sun", -50));
        }
        scene.plate(5);
        scene.show(util.select().fromTo(1, 1, 3, 4, 1, 3), Direction.DOWN, 10);
        scene.show(util.select().position(array), Direction.DOWN, 5);
        scene.show(util.select().position(array.west(2)), Direction.DOWN, 15);
        scene.spin(all);
        scene.step(60, scene.surface(array, Direction.UP))
            .text("Solar Arrays turn sunlight into a little Rotational Force");
        for (BlockPos pos : new BlockPos[]{array, array.west(2)}) {
            scene.ramp(pos, 330, (tag, value) -> {
                tag.putFloat("Sun", -50 + 100 * value);
                tag.putInt("Step", Math.round(4 * (1 - Math.abs(2 * value - 1))));
            });
        }
        scene.idle(70);
        scene.side(PonderPalette.WHITE, array, Direction.DOWN, 50);
        scene.step(60, util.vector().topOf(array.below()))
            .text("Their shaft is at the bottom");
        scene.idle(70);
        scene.step(70, scene.surface(array.west(2), Direction.UP)).colored(PonderPalette.OUTPUT)
            .text("They follow the sun and are strongest at noon");
        scene.idle(80);
        scene.step(70, scene.surface(array, Direction.UP)).colored(PonderPalette.RED)
            .text("They need open sky above. Rain and night stop most of their work");
        scene.idle(90);
    }

    public static void radioisotopeGenerator(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("radioisotope_generator", "Power from Radioactive Decay");
        BlockPos generator = util.grid().at(3, 2, 3);
        Selection all = util.select().fromTo(1, 1, 3, 6, 3, 3).add(util.select().position(6, 0, 4));
        scene.halt(all);
        scene.plate(5);
        scene.show(util.select().fromTo(1, 1, 3, 3, 1, 3), Direction.DOWN, 10);
        scene.show(util.select().position(generator), Direction.DOWN, 15);
        scene.step(60, scene.surface(generator, Direction.WEST))
            .text("Radioactive elements get warm on their own. This generator turns that heat into rotation");
        scene.idle(70);

        scene.hand(50, scene.surface(generator, Direction.UP), Pointing.DOWN, item("polonium_ingot"));
        scene.idle(7);
        scene.slot(generator, 0, item("polonium_ingot"));
        scene.run(generator, 24000);
        scene.spin(all);
        scene.gauges(util.select().position(2, 1, 3), 0.25f);
        scene.effects().indicateSuccess(generator);
        scene.step(60, scene.surface(generator, Direction.WEST)).colored(PonderPalette.GREEN)
            .text("Put in an ingot of a radioactive element. No fuel, no fire, it just runs");
        scene.idle(80);

        scene.effects().rotationSpeedIndicator(util.grid().at(3, 1, 3));
        scene.step(80, util.vector().topOf(2, 1, 3)).colored(PonderPalette.MEDIUM)
            .text("Elements with a short life are strong but soon used up. Others last for many hours");
        scene.idle(90);

        scene.slot(generator, 0, item("minecraft:air"));
        scene.slot(generator, 1, item("lead_ingot"));
        scene.stop(generator);
        scene.halt(all);
        scene.gauges(util.select().position(2, 1, 3), 0);
        scene.overlay().showControls(scene.surface(generator, Direction.UP), Pointing.DOWN, 50).withItem(item("lead_ingot"));
        scene.idle(7);
        scene.step(60, scene.surface(generator, Direction.WEST)).colored(PonderPalette.OUTPUT)
            .text("In the end only its daughter element is left, here it is Lead");
        scene.idle(70);

        scene.slot(generator, 1, item("minecraft:air"));
        scene.show(util.select().position(generator.above()), Direction.DOWN, 15);
        for (BlockPos pos : new BlockPos[]{generator, generator.above()}) {
            scene.slot(pos, 0, item("polonium_ingot"));
            scene.run(pos, 24000);
        }
        scene.spin(all);
        scene.gauges(util.select().position(2, 1, 3), 0.25f);
        scene.step(60, scene.surface(generator.above(), Direction.WEST))
            .text("The shaft goes through, so you can stack them");
        scene.idle(70);
        scene.step(70, scene.surface(generator, Direction.NORTH)).colored(PonderPalette.RED)
            .text("The samples are radioactive. Keep your distance or wear a Hazmat Suit");
        scene.idle(80);
    }
}

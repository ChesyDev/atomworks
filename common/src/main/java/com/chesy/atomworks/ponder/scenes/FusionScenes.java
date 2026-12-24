package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.content.fusion.FusionGlassBlock;
import com.chesy.atomworks.content.fusion.FusionPattern;
import com.chesy.atomworks.ponder.MachineSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class FusionScenes {
    private static final BlockPos CENTER = new BlockPos(7, 1, 6);
    private static final BlockPos CONTROLLER = new BlockPos(7, 2, 2);
    private static final List<BlockPos> PUMPS = List.of(new BlockPos(2, 1, 4), new BlockPos(2, 1, 6), new BlockPos(2, 1, 8));

    private FusionScenes() {
    }

    private static MachineSceneBuilder start(SceneBuilder builder, SceneBuildingUtil util, String id, String title) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        builder.title(id, title);
        scene.scaleSceneView(0.65f);
        scene.setSceneOffsetY(-1);
        return scene;
    }

    /** Turns the loose blocks into the finished reactor. */
    private static void form(MachineSceneBuilder scene) {
        scene.addInstruction(ponder -> {
            FusionPattern.blocks(Direction.NORTH, true).forEach((offset, state) -> ponder.getWorld().setBlockAndUpdate(CENTER.offset(offset), state));
            ponder.forEach(WorldSectionElement.class, WorldSectionElement::queueRedraw);
        });
    }

    private static void glow(MachineSceneBuilder scene, Selection ring, int glow) {
        scene.world().modifyBlocks(ring, state -> state.hasProperty(FusionGlassBlock.GLOW) ? state.setValue(FusionGlassBlock.GLOW, glow) : state, false);
    }

    public static void build(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = start(builder, util, "fusion_reactor", "Building a Fusion Reactor");
        scene.plate(11);
        scene.show(util.select().fromTo(3, 1, 2, 11, 1, 10), Direction.DOWN, 20);
        scene.step(70, util.vector().topOf(5, 1, 3))
            .text("A Fusion Reactor is a ring of nine by nine blocks. Fusion Vessels make the floor and the inner wall");
        scene.idle(80);

        scene.show(util.select().position(CONTROLLER), Direction.DOWN, 15);
        scene.hand(60, scene.surface(CONTROLLER, Direction.UP), Pointing.DOWN, ItemStack.EMPTY);
        scene.idle(7);
        scene.overlay().showOutline(PonderPalette.BLUE, "missing", util.select().fromTo(3, 2, 2, 11, 3, 10), 90);
        scene.step(90, scene.surface(CONTROLLER, Direction.NORTH)).colored(PonderPalette.BLUE)
            .text("The Fusion Controller knows the plan. Click it with an empty hand and it shows every missing block");
        scene.idle(100);

        Selection middle = util.select().fromTo(3, 2, 2, 11, 2, 10).substract(util.select().position(CONTROLLER));
        scene.show(middle, Direction.DOWN, 20);
        scene.step(70, util.vector().centerOf(3, 2, 6))
            .text("Fusion Coils hold the hot plasma in place");
        scene.idle(80);
        scene.show(util.select().fromTo(3, 3, 2, 11, 3, 10), Direction.DOWN, 20);
        scene.step(70, util.vector().topOf(5, 3, 3))
            .text("Fusion Glass lets you watch it. The room inside of the ring has to stay empty");
        scene.idle(80);

        scene.hand(40, scene.surface(CONTROLLER, Direction.UP), Pointing.DOWN, ItemStack.EMPTY);
        scene.idle(20);
        form(scene);
        scene.effects().indicateSuccess(CONTROLLER);
        scene.idle(10);
        scene.step(80, util.vector().topOf(CENTER.above(2))).colored(PonderPalette.GREEN)
            .text("Click the Controller again when everything is in place, and the ring closes");
        scene.idle(90);
    }

    public static void run(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = start(builder, util, "fusion_plasma", "Lighting a Star in the Fusion Reactor");
        Selection ring = util.select().fromTo(3, 1, 2, 11, 3, 10);
        Selection shaft = util.select().fromTo(7, 2, 0, 7, 2, 2).add(util.select().position(8, 1, 0));
        Selection output = util.select().fromTo(7, 3, 6, 7, 5, 6);
        form(scene);
        scene.halt(shaft);
        scene.halt(output);
        scene.plate(11);
        scene.show(ring, Direction.DOWN, 20);
        scene.show(util.select().fromTo(0, 0, 4, 2, 2, 10), Direction.EAST, 15);
        PUMPS.forEach(scene::openPump);
        scene.step(80, util.vector().centerOf(3, 1, 6)).colored(PonderPalette.INPUT)
            .text("Pipes at any Fusion Vessel bring in Deuterium, Tritium and Liquid Helium for the coils");
        scene.idle(100);

        scene.show(shaft.substract(util.select().position(CONTROLLER)), Direction.SOUTH, 15);
        scene.spin(shaft);
        scene.effects().rotationSpeedIndicator(CONTROLLER.north());
        scene.sync(CONTROLLER, tag -> tag.putString("Phase", "HEATING"));
        scene.ramp(CONTROLLER, 170, (tag, value) -> tag.putFloat("Heat", value));
        glow(scene, ring, 1);
        scene.step(80, scene.surface(CONTROLLER, Direction.NORTH))
            .text("Turn the Controller with at least 128 RPM and a lot of Stress to heat the plasma");
        scene.idle(80);
        glow(scene, ring, 2);
        scene.idle(90);

        scene.sync(CONTROLLER, tag -> {
            tag.putString("Phase", "BURNING");
            tag.putFloat("Heat", 1);
        });
        glow(scene, ring, 3);
        scene.work(CONTROLLER, 340).recipe(100).uses(0, 10).uses(1, 10).makes(3, "helium", 10);
        scene.idle(15);
        scene.step(70, util.vector().topOf(CENTER.above(2))).colored(PonderPalette.BLUE)
            .text("At 100 million degrees it ignites and burns on its own");
        scene.idle(80);

        scene.halt(shaft);
        scene.world().hideSection(shaft.substract(util.select().position(CONTROLLER)), Direction.NORTH);
        scene.show(util.select().fromTo(7, 4, 6, 7, 5, 6), Direction.DOWN, 15);
        scene.sync(CENTER.above(2), tag -> tag.putFloat("Output", 1048576));
        scene.spin(output);
        scene.effects().indicateSuccess(CENTER.above(3));
        scene.step(80, util.vector().topOf(CENTER.above(4))).colored(PonderPalette.GREEN)
            .text("The middle column now gives more than a million Stress Units");
        scene.idle(90);
        scene.step(80, util.vector().centerOf(3, 1, 6)).colored(PonderPalette.RED)
            .text("The plasma goes out without fuel or coolant, or when no pipe takes the Helium away");
        scene.idle(90);
    }
}

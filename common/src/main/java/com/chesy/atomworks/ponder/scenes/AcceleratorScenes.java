package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.content.accelerator.AcceleratorContent;
import com.chesy.atomworks.content.accelerator.BeamPipeBlock;
import com.chesy.atomworks.content.accelerator.BeamRing;
import com.chesy.atomworks.content.accelerator.CollisionChamberBlockEntity;
import com.chesy.atomworks.content.accelerator.SuperconductingMagnetBlock;
import com.chesy.atomworks.ponder.MachineSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

import static com.chesy.atomworks.ponder.MachineSceneBuilder.canister;
import static com.chesy.atomworks.ponder.MachineSceneBuilder.item;

public final class AcceleratorScenes {
    private static final BlockPos INJECTOR = new BlockPos(3, 1, 5);
    private static final BlockPos CHAMBER = new BlockPos(3, 1, 1);
    private static final List<BlockPos> MAGNETS = List.of(new BlockPos(1, 1, 2), new BlockPos(1, 1, 4), new BlockPos(5, 1, 4), new BlockPos(5, 1, 2));
    private static final int NOBELIUM = 102;
    private static final int COLLISION_EVENT = 1;

    private AcceleratorScenes() {
    }

    /** The server does the walk along the ring in a real world. */
    private static void beam(MachineSceneBuilder scene, int needed, int ticks) {
        scene.update(INJECTOR, (entity, tag) -> {
            tag.put("Ring", BeamRing.scan(entity.getLevel(), INJECTOR).save());
            tag.putInt("Needed", needed);
            tag.putInt("Ramp", ticks);
            tag.putFloat("Energy", 0);
            tag.putBoolean("Running", ticks > 0);
        });
    }

    private static void cool(MachineSceneBuilder scene, BlockPos magnet) {
        scene.tank(magnet, 0, "liquid_helium", 1000);
        scene.world().modifyBlock(magnet, state -> state.setValue(SuperconductingMagnetBlock.COLD, true), false);
    }

    public static void ring(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("particle_accelerator", "Building a Particle Accelerator");
        Selection shaft = util.select().fromTo(3, 1, 5, 3, 1, 6).add(util.select().position(4, 0, 6));
        BlockState pipe = AcceleratorContent.BEAM_PIPE.get().defaultBlockState().setValue(BeamPipeBlock.LEGS, true);
        scene.halt(shaft);
        MAGNETS.forEach(pos -> scene.world().setBlock(pos, pipe, false));
        scene.plate(5);
        scene.show(util.select().fromTo(1, 1, 1, 1, 1, 5), Direction.DOWN, 5);
        scene.show(util.select().position(2, 1, 5), Direction.DOWN, 2);
        scene.show(util.select().position(4, 1, 5), Direction.DOWN, 5);
        scene.show(util.select().fromTo(5, 1, 1, 5, 1, 5), Direction.DOWN, 5);
        scene.show(util.select().position(4, 1, 1), Direction.DOWN, 2);
        scene.show(util.select().position(2, 1, 1), Direction.DOWN, 15);
        scene.step(70, util.vector().centerOf(1, 1, 3))
            .text("Beam Pipes guide tiny particles in a flat ring. It has to be at least 12 blocks long");
        scene.idle(80);

        scene.show(util.select().position(INJECTOR), Direction.DOWN, 10);
        scene.world().showSection(util.select().position(4, 0, 6), Direction.UP);
        scene.show(util.select().position(3, 1, 6), Direction.NORTH, 10);
        scene.spin(shaft);
        scene.effects().indicateSuccess(INJECTOR);
        scene.step(60, util.vector().topOf(INJECTOR))
            .text("One Ion Injector shoots them in. The faster it turns, the better");
        scene.idle(70);

        scene.show(util.select().position(CHAMBER), Direction.DOWN, 15);
        scene.step(60, util.vector().topOf(CHAMBER))
            .text("One Collision Chamber holds the target and closes the ring");
        scene.idle(70);

        scene.addKeyframe();
        for (BlockPos magnet : MAGNETS) {
            scene.world().restoreBlocks(util.select().position(magnet));
            scene.effects().indicateSuccess(magnet);
            scene.idle(6);
        }
        scene.note(70, scene.surface(MAGNETS.get(1), Direction.WEST)).colored(PonderPalette.BLUE)
            .text("Superconducting Magnets keep fast particles on their way, so the beam gets stronger");
        scene.idle(80);

        scene.addKeyframe();
        scene.note(80, scene.surface(MAGNETS.get(1), Direction.WEST)).colored(PonderPalette.INPUT)
            .text("They only work when they are cold. Fill each of them with Liquid Helium");
        for (BlockPos magnet : MAGNETS) {
            scene.hand(14, util.vector().topOf(magnet), Pointing.DOWN, canister("liquid_helium"));
            scene.idle(8);
            cool(scene, magnet);
            scene.idle(8);
        }
        scene.idle(30);

        beam(scene, 36, 160);
        scene.step(80, util.vector().centerOf(2, 1, 1)).colored(PonderPalette.GREEN)
            .text("Speed, length and cold magnets decide how strong the beam is. Heavy elements need a large ring");
        scene.idle(100);
    }

    public static void collision(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("particle_collision", "Making New Elements");
        MAGNETS.forEach(magnet -> cool(scene, magnet));
        scene.plate(5);
        scene.world().showSection(util.select().fromTo(1, 1, 1, 5, 1, 5), Direction.DOWN);
        scene.show(util.select().position(3, 1, 6).add(util.select().position(4, 0, 6)), Direction.NORTH, 20);
        beam(scene, 36, 0);

        scene.hand(50, scene.surface(CHAMBER, Direction.UP), Pointing.DOWN, item("curium_nugget"));
        scene.idle(7);
        scene.slot(CHAMBER, 0, item("curium_nugget", 4));
        scene.step(60, scene.surface(CHAMBER, Direction.NORTH)).colored(PonderPalette.INPUT)
            .text("Put the target into the Collision Chamber, here it is Curium");
        scene.idle(70);

        scene.hand(50, scene.surface(INJECTOR, Direction.UP), Pointing.DOWN, item("graphite_dust"));
        scene.idle(7);
        scene.slot(INJECTOR, 0, item("graphite_dust", 4));
        scene.step(60, scene.surface(INJECTOR, Direction.NORTH)).colored(PonderPalette.INPUT)
            .text("The Ion Injector takes the element for the beam, as an item or as a gas");
        scene.idle(70);

        scene.hand(50, scene.surface(CHAMBER, Direction.UP), Pointing.DOWN, item("empty_ion_trap"));
        scene.idle(7);
        scene.slot(CHAMBER, 1, item("empty_ion_trap", 4));
        scene.step(70, scene.surface(CHAMBER, Direction.NORTH)).colored(PonderPalette.BLUE)
            .text("The heaviest atoms fall apart at once. An Empty Ion Trap keeps one of them safe");
        scene.idle(80);

        beam(scene, 36, 170);
        scene.idle(10);
        scene.step(70, util.vector().centerOf(1, 1, 3)).colored(PonderPalette.GREEN)
            .text("Now the beam gets faster with every round");
        scene.idle(130);
        scene.world().modifyBlockEntity(CHAMBER, CollisionChamberBlockEntity.class, chamber -> chamber.triggerEvent(COLLISION_EVENT, NOBELIUM));
        beam(scene, 36, 0);
        scene.slot(CHAMBER, 0, item("curium_nugget", 3));
        scene.slot(CHAMBER, 1, item("empty_ion_trap", 3));
        scene.slot(CHAMBER, 2, item("nobelium_ion_trap"));
        scene.idle(10);
        scene.step(70, scene.surface(CHAMBER, Direction.NORTH)).colored(PonderPalette.OUTPUT)
            .text("With enough energy it hits the target. With some luck the atoms melt into a new element");
        scene.idle(80);
        scene.overlay().showControls(scene.surface(CHAMBER, Direction.UP), Pointing.DOWN, 60).rightClick().withItem(item("nobelium_ion_trap"));
        scene.idle(7);
        scene.step(60, scene.surface(CHAMBER, Direction.NORTH)).colored(PonderPalette.GREEN)
            .text("You just made Nobelium, element 102");
        scene.slot(CHAMBER, 2, item("minecraft:air"));
        scene.idle(70);
    }
}

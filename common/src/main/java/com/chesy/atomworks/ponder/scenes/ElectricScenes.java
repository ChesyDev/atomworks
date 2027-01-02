package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.content.bomb.NuclearBombBlock;
import com.chesy.atomworks.content.control.ControlBlock;
import com.chesy.atomworks.content.electric.CableBlock;
import com.chesy.atomworks.content.electric.ElectricContent;
import com.chesy.atomworks.content.nuclear.WasteCaskBlock;
import com.chesy.atomworks.ponder.MachineSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.chesy.atomworks.ponder.MachineSceneBuilder.item;

/** Electricity, control rooms, waste and the bomb. */
public final class ElectricScenes {
    private ElectricScenes() {
    }

    public static void electricity(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("electricity", "Moving Power with Electricity");
        BlockPos generator = util.grid().at(5, 1, 3);
        BlockPos motor = util.grid().at(2, 1, 3);
        BlockPos battery = util.grid().at(3, 1, 2);
        BlockPos tank = util.grid().at(4, 1, 2);
        Selection cables = util.select().fromTo(3, 1, 3, 4, 1, 3);
        Selection driven = util.select().fromTo(1, 1, 3, 2, 1, 3);
        scene.halt(driven);
        scene.plate(5);
        scene.show(util.select().fromTo(5, 1, 3, 5, 1, 5).add(util.select().fromTo(5, 0, 6, 5, 1, 6)), Direction.DOWN, 15);
        scene.sync(generator, tag -> tag.putFloat("Output", 512));
        scene.step(70, util.vector().topOf(generator))
            .text("An Electric Generator turns Rotational Force into electricity (FE). Many other mods use the same energy");
        scene.idle(80);

        scene.show(cables, Direction.DOWN, 15);
        scene.show(driven, Direction.EAST, 15);
        scene.spin(driven);
        scene.sync(motor, tag -> {
            tag.putBoolean("Running", true);
            tag.putInt("Energy", 20000);
            tag.putFloat("Use", 450);
        });
        scene.step(70, util.vector().topOf(motor)).colored(PonderPalette.GREEN)
            .text("Cables bring it to an Electric Motor, which turns it into rotation again. A part of the energy gets lost");
        scene.idle(80);
        scene.step(60, scene.surface(motor, Direction.NORTH))
            .text("Set the speed of the motor on its sides");
        scene.idle(70);

        scene.show(util.select().position(battery), Direction.SOUTH, 10);
        scene.ramp(battery, 60, (tag, value) -> tag.putInt("Energy", (int) (3_200_000 * value)));
        scene.step(80, util.vector().topOf(battery)).colored(PonderPalette.BLUE)
            .text("A Lithium Battery stores what is left over. It gives energy at the front and takes it on all other sides");
        scene.idle(90);

        scene.world().modifyBlocks(cables, state -> copy(state, ElectricContent.SUPERCONDUCTING_CABLE.get().defaultBlockState()), true);
        scene.show(util.select().position(tank), Direction.DOWN, 10);
        scene.tank(tank, 0, "liquid_nitrogen", 24000);
        scene.world().modifyBlocks(cables, state -> state.setValue(CableBlock.COLD, true), false);
        scene.step(80, util.vector().topOf(tank)).colored(PonderPalette.INPUT)
            .text("Superconducting Cables carry far more, but only next to a Cryogenic Tank with Liquid Nitrogen or Helium");
        scene.idle(90);
    }

    private static BlockState copy(BlockState from, BlockState to) {
        for (var side : CableBlock.SIDES.values()) {
            to = to.setValue(side, from.getValue(side));
        }
        return to;
    }

    public static void controlRoom(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("control_room", "Building a Control Room");
        BlockPos core = util.grid().at(5, 1, 2);
        BlockPos gauge = util.grid().at(1, 2, 3);
        BlockPos light = util.grid().at(2, 3, 3);
        BlockPos siren = util.grid().at(4, 3, 3);
        BlockPos button = util.grid().at(3, 2, 3);
        scene.slot(core, 0, item("uranium_fuel_rod", 4));
        scene.plate(5);
        scene.show(util.select().position(core), Direction.DOWN, 5);
        scene.show(util.select().fromTo(1, 1, 4, 4, 3, 4), Direction.DOWN, 15);
        scene.hand(40, util.vector().topOf(core), Pointing.DOWN, item("control_gauge"));
        scene.idle(7);
        scene.step(70, util.vector().topOf(core)).colored(PonderPalette.BLUE)
            .text("Click a reactor, turbine or battery with a Control Gauge, then place the gauge up to 64 blocks away");
        scene.idle(80);

        scene.show(util.select().position(gauge), Direction.SOUTH, 10);
        reading(scene, gauge, 0.35f, "420 \u00b0C", false);
        scene.hand(40, scene.surface(gauge, Direction.NORTH), Pointing.RIGHT, ItemStack.EMPTY);
        scene.step(70, scene.surface(gauge, Direction.NORTH))
            .text("It shows one value of the machine. Click it to see the next value");
        scene.idle(80);

        scene.show(util.select().position(light).add(util.select().position(siren)), Direction.SOUTH, 10);
        reading(scene, gauge, 0.92f, "1104 \u00b0C", true);
        active(scene, light, true);
        active(scene, siren, true);
        scene.step(80, scene.surface(light, Direction.NORTH)).colored(PonderPalette.RED)
            .text("Warning Lights and Alarm Sirens connect the same way. They start when the machine is in danger, or with Redstone");
        scene.idle(90);

        scene.show(util.select().position(button), Direction.SOUTH, 10);
        scene.hand(40, scene.surface(button, Direction.NORTH), Pointing.RIGHT, ItemStack.EMPTY);
        scene.idle(7);
        active(scene, button, true);
        scene.step(80, scene.surface(button, Direction.NORTH))
            .text("The Emergency Button stops the machine until you click it again");
        scene.idle(40);
        reading(scene, gauge, 0.5f, "600 \u00b0C", false);
        active(scene, light, false);
        active(scene, siren, false);
        scene.idle(50);
    }

    private static void active(MachineSceneBuilder scene, BlockPos pos, boolean on) {
        scene.world().modifyBlock(pos, state -> state.setValue(ControlBlock.ACTIVE, on), false);
    }

    private static void reading(MachineSceneBuilder scene, BlockPos gauge, float fill, String value, boolean bad) {
        scene.sync(gauge, tag -> {
            tag.putString("Key", "temperature");
            tag.putFloat("Fill", fill);
            tag.putString("Value", value);
            tag.putBoolean("Bad", bad);
        });
    }

    public static void waste(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("waste_cask", "Storing Nuclear Waste");
        BlockPos cask = util.grid().at(3, 1, 3);
        scene.plate(5);
        scene.show(util.select().position(cask), Direction.DOWN, 15);
        scene.hand(60, util.vector().topOf(cask), Pointing.DOWN, item("vitrified_waste"));
        scene.idle(7);
        scene.world().modifyBlock(cask, state -> state.setValue(WasteCaskBlock.FILLED, true), false);
        scene.step(80, util.vector().topOf(cask)).colored(PonderPalette.INPUT)
            .text("Recycled fuel leaves Nuclear Waste. Melt it into glass and put up to 16 pieces into a Waste Cask");
        scene.idle(90);

        scene.hand(60, util.vector().topOf(cask), Pointing.DOWN, item("lead_plate"));
        scene.idle(7);
        scene.world().modifyBlock(cask, state -> state.setValue(WasteCaskBlock.SEALED, true), true);
        scene.effects().indicateSuccess(cask);
        scene.step(70, scene.surface(cask, Direction.NORTH)).colored(PonderPalette.GREEN)
            .text("Close it with a Lead Plate. A closed cask does not radiate, and you can carry it away");
        scene.idle(80);
        scene.show(util.select().fromTo(1, 1, 2, 5, 2, 5).substract(util.select().position(cask)), Direction.DOWN, 15);
        scene.step(70, scene.surface(cask, Direction.NORTH))
            .text("Store your casks deep below the ground. A Wrench opens them again");
        scene.idle(80);
    }

    public static void bomb(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("nuclear_bomb", "Using the Nuclear Bomb");
        BlockPos bomb = util.grid().at(3, 1, 3);
        Selection houses = util.select().fromTo(1, 1, 5, 5, 2, 5).add(util.select().fromTo(5, 1, 2, 5, 2, 4));
        Vec3 middle = util.vector().centerOf(bomb);
        scene.plate(5);
        scene.show(houses, Direction.DOWN, 10);
        scene.show(util.select().position(bomb), Direction.DOWN, 15);
        scene.hand(60, scene.surface(bomb, Direction.NORTH), Pointing.RIGHT, ItemStack.EMPTY);
        scene.idle(7);
        scene.world().modifyBlock(bomb, state -> state.setValue(NuclearBombBlock.ARMED, true), false);
        scene.step(80, scene.surface(bomb, Direction.NORTH)).colored(PonderPalette.RED)
            .text("Sneak and click the Nuclear Bomb with an empty hand to start the countdown. Redstone starts it too");
        scene.idle(90);
        scene.step(70, scene.surface(bomb, Direction.NORTH))
            .text("You have 60 seconds. Sneak and click again to stop it, or run very far away");
        scene.idle(80);

        scene.sync(bomb, tag -> tag.putInt("Remaining", 40));
        scene.idle(40);
        scene.effects().emitParticles(middle, scene.effects().simpleParticleEmitter(ParticleTypes.EXPLOSION_EMITTER, Vec3.ZERO), 3, 4);
        scene.world().setBlocks(houses.add(util.select().position(bomb)), Blocks.AIR.defaultBlockState(), false);
        scene.world().setBlocks(util.select().fromTo(2, 0, 2, 4, 0, 4), Blocks.BLACKSTONE.defaultBlockState(), false);
        scene.idle(20);
        scene.effects().emitParticles(middle, scene.effects().simpleParticleEmitter(ParticleTypes.CAMPFIRE_COSY_SMOKE, new Vec3(0, 0.08, 0)), 1, 60);
        scene.step(80, middle).colored(PonderPalette.RED)
            .text("It leaves a huge crater that stays radioactive for a long time. Server owners can turn the bomb off in the config");
        scene.idle(90);
    }
}

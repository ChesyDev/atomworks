package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.content.decor.BunsenBurnerBlock;
import com.chesy.atomworks.content.knowledge.ElementDisplayBlock;
import com.chesy.atomworks.content.knowledge.ElementDisplayBlockEntity;
import com.chesy.atomworks.ponder.MachineSceneBuilder;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import static com.chesy.atomworks.ponder.MachineSceneBuilder.canister;
import static com.chesy.atomworks.ponder.MachineSceneBuilder.item;

public final class LaboratoryScenes {
    private LaboratoryScenes() {
    }

    public static void bunsenBurner(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("bunsen_burner", "Flame Tests with the Bunsen Burner");
        scene.scaleSceneView(1.5f);
        BlockPos burner = util.grid().at(2, 1, 2);
        BlockPos lever = util.grid().at(3, 1, 2);
        Vec3 flame = util.vector().topOf(burner);
        scene.plate(3);
        scene.show(util.select().position(burner), Direction.DOWN, 15);
        scene.step(60, flame)
            .text("The Bunsen Burner burns on its own with a clean blue flame");
        scene.idle(70);

        scene.addKeyframe();
        test(scene, burner, flame, "lithium");
        scene.idle(10);
        scene.note(110, util.vector().centerOf(burner)).colored(PonderPalette.OUTPUT)
            .text("Hold a sample into it. Every element colours the flame in its own way");
        scene.idle(35);
        test(scene, burner, flame, "copper");
        scene.idle(45);
        test(scene, burner, flame, "sodium");
        scene.idle(50);

        scene.hand(40, flame, Pointing.DOWN, ItemStack.EMPTY);
        scene.idle(7);
        scene.sync(burner, tag -> tag.remove("Sample"));
        scene.step(60, util.vector().centerOf(burner))
            .text("The sample is not used up. An empty hand cleans the flame again");
        scene.idle(70);

        scene.show(util.select().position(lever), Direction.DOWN, 15);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.effects().indicateRedstone(lever);
        scene.world().modifyBlock(burner, state -> state.setValue(BunsenBurnerBlock.LIT, false), false);
        scene.step(50, util.vector().centerOf(burner)).colored(PonderPalette.RED)
            .text("Redstone turns it off");
        scene.idle(60);
    }

    private static void test(MachineSceneBuilder scene, BlockPos burner, Vec3 flame, String element) {
        scene.hand(35, flame, Pointing.DOWN, item(element + "_dust"));
        scene.idle(7);
        scene.sync(burner, tag -> tag.putString("Sample", element));
    }

    public static void elementDisplay(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("element_display", "Collecting the Elements");
        BlockPos carbon = util.grid().at(4, 3, 3);
        ItemStack[] samples = {item("graphite"), canister("nitrogen"), canister("oxygen"), item("silicon"), item("phosphorus"), item("sulfur")};
        scene.plate(5);
        scene.show(util.select().fromTo(1, 1, 4, 5, 3, 4), Direction.DOWN, 15);
        scene.show(util.select().position(carbon), Direction.SOUTH, 15);
        scene.hand(50, util.vector().centerOf(carbon), Pointing.DOWN, samples[0]);
        scene.idle(7);
        insert(scene, carbon, samples[0]);
        scene.step(70, util.vector().centerOf(carbon))
            .text("An Element Display keeps a sample of one element behind glass");
        scene.idle(80);

        scene.addKeyframe();
        for (int i = 1; i < samples.length; i++) {
            BlockPos pos = carbon.offset(-(i % 3), -(i / 3), 0);
            scene.show(util.select().position(pos), Direction.SOUTH, 4);
            insert(scene, pos, samples[i]);
            if (i == 1) {
                scene.note(80, util.vector().centerOf(2, 3, 3))
                    .text("Use ingots, dusts and crystals, or a Canister for the gases and liquids");
            }
            scene.idle(8);
        }
        scene.idle(45);

        scene.hand(50, util.vector().centerOf(3, 2, 3), Pointing.UP, ItemStack.EMPTY);
        scene.idle(7);
        scene.step(60, util.vector().centerOf(3, 2, 3)).colored(PonderPalette.BLUE)
            .text("Click a display to read more about its element");
        scene.idle(70);
        scene.step(80, util.vector().centerOf(2, 2, 3)).colored(PonderPalette.OUTPUT)
            .text("Can you find all 118? Hang them up in the shape of the periodic table and see what happens");
        scene.idle(90);
    }

    private static void insert(MachineSceneBuilder scene, BlockPos pos, ItemStack sample) {
        scene.world().modifyBlockEntity(pos, ElementDisplayBlockEntity.class, display -> display.insert(sample.copy(), null));
        scene.world().modifyBlock(pos, state -> state.setValue(ElementDisplayBlock.LIT, true), false);
    }

    public static void canisters(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("canister", "Filling Canisters and Gas Lamps");
        BlockPos depot = util.grid().at(3, 1, 3);
        BlockPos spout = util.grid().at(3, 3, 3);
        BlockPos tank = util.grid().at(3, 1, 5);
        Selection lamps = util.select().fromTo(1, 1, 1, 1, 1, 5);
        Vec3 table = util.vector().topOf(depot);
        scene.plate(5);
        scene.show(util.select().position(depot), Direction.DOWN, 5);
        scene.world().showSection(util.select().fromTo(4, 3, 4, 4, 3, 6).add(util.select().position(5, 2, 6)), Direction.DOWN);
        scene.show(util.select().fromTo(3, 1, 4, 3, 3, 5), Direction.DOWN, 5);
        scene.show(util.select().position(spout), Direction.DOWN, 15);
        scene.openPump(util.grid().at(3, 3, 4));
        scene.world().createItemOnBeltLike(depot, Direction.NORTH, item("canister"));
        scene.idle(20);
        pour(scene, util, spout, depot, canister("neon"));
        scene.step(70, table)
            .text("Canisters hold 2000 mB of any gas or liquid. A Spout can fill them");
        scene.idle(80);

        scene.world().removeItemsFromBelt(depot);
        scene.hand(60, util.vector().blockSurface(tank.above(), Direction.WEST), Pointing.RIGHT, canister("neon"));
        scene.idle(7);
        scene.step(70, util.vector().blockSurface(tank.above(), Direction.NORTH)).colored(PonderPalette.INPUT)
            .text("Or click a tank or a machine with them, that works in both directions");
        scene.idle(80);

        scene.world().createItemOnBeltLike(depot, Direction.NORTH, item("empty_lamp"));
        scene.idle(20);
        pour(scene, util, spout, depot, item("neon_lamp"));
        scene.step(60, table).colored(PonderPalette.OUTPUT)
            .text("A Spout also turns Empty Lamps into gas lamps");
        scene.idle(70);
        scene.world().removeItemsFromBelt(depot);

        scene.show(lamps, Direction.EAST, 15);
        scene.step(60, util.vector().topOf(1, 1, 2)).colored(PonderPalette.MEDIUM)
            .text("Every gas glows in its own colour");
        scene.idle(70);
        scene.world().modifyBlocks(lamps, state -> state.setValue(BlockStateProperties.LIT, false), false);
        scene.effects().indicateRedstone(util.grid().at(1, 1, 3));
        scene.step(50, util.vector().topOf(1, 1, 3)).colored(PonderPalette.RED)
            .text("Redstone turns the lamps off");
        scene.idle(60);
    }

    private static void pour(MachineSceneBuilder scene, SceneBuildingUtil util, BlockPos spout, BlockPos depot, ItemStack result) {
        scene.world().modifyBlockEntityNBT(util.select().position(spout), SpoutBlockEntity.class, tag -> tag.putInt("ProcessingTicks", 20));
        scene.idle(20);
        scene.world().removeItemsFromBelt(depot);
        scene.world().createItemOnBeltLike(depot, Direction.UP, result);
    }
}

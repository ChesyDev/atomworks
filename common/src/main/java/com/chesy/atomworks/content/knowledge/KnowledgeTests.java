package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.fluid.ItemFluid;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModItems;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

import java.util.HashSet;
import java.util.Set;

final class KnowledgeTests {
    private static final BlockPos TILE = new BlockPos(4, 3, 4);

    private KnowledgeTests() {
    }

    static void init() {
        ModGameTests.add("element_display_sample", 40, KnowledgeTests::sample);
        ModGameTests.add("element_display_canister", 40, KnowledgeTests::canister);
        ModGameTests.add("element_display_breaks", 60, KnowledgeTests::breaks);
        ModGameTests.add("element_display_wall", 120, KnowledgeTests::wall);
        ModGameTests.add("knowledge_table", 20, KnowledgeTests::table);
        ModGameTests.add("knowledge_shells", 20, KnowledgeTests::shells);
    }

    private static ElementDisplayBlockEntity place(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, KnowledgeContent.ELEMENT_DISPLAY.get());
        return MachineTests.entity(helper, pos);
    }

    /** Takes one ingot, refuses a second sample and gives the first one back. */
    private static void sample(GameTestHelper helper) {
        ElementDisplayBlockEntity display = place(helper, TILE);
        Player player = MachineTests.mockPlayer(helper, GameType.SURVIVAL);
        ItemStack ingots = new ItemStack(Items.IRON_INGOT, 5);
        player.setItemInHand(InteractionHand.MAIN_HAND, ingots);
        helper.useBlock(TILE, player);
        helper.assertTrue(display.element() == Element.of("iron"), "Iron is not in the display");
        helper.assertTrue(ingots.getCount() == 4, "One ingot has to be used, left are " + ingots.getCount());
        helper.assertBlockProperty(TILE, ElementDisplayBlock.LIT, true);
        BlockState state = helper.getBlockState(TILE);
        helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(TILE)) == 15, "Comparator signal is not 15");
        helper.assertFalse(display.insert(ModItems.stack("titanium_ingot"), player), "A second sample was accepted");
        helper.assertTrue(display.element() == Element.of("iron"), "The first sample was replaced");
        display.takeOut(player);
        helper.assertTrue(display.sample().isEmpty() && ingots.getCount() == 5, "The sample did not come back");
        helper.assertBlockProperty(TILE, ElementDisplayBlock.LIT, false);
        helper.assertFalse(display.insert(new ItemStack(Items.STICK), player), "A stick is no element");
        helper.succeed();
    }

    private static void canister(GameTestHelper helper) {
        ElementDisplayBlockEntity display = place(helper, TILE);
        ItemStack canister = ModItems.stack("canister");
        helper.assertFalse(display.insert(canister, null), "An empty canister was accepted");
        ItemFluid.set(canister, new FluidAmount(ModFluids.get("ammonia"), 500));
        helper.assertFalse(display.insert(canister, null), "Ammonia is no element");
        ItemFluid.set(canister, new FluidAmount(ModFluids.get("neon"), 500));
        helper.assertTrue(display.insert(canister, null) && display.element() == Element.of("neon"), "Neon was refused");
        helper.assertTrue(canister.isEmpty(), "The canister was not used");
        helper.succeed();
    }

    private static void breaks(GameTestHelper helper) {
        place(helper, TILE).insert(ModItems.stack("titanium_ingot"), null);
        helper.destroyBlock(TILE);
        helper.succeedWhen(() -> helper.assertItemEntityPresent(ModItems.get("titanium_ingot"), TILE, 3));
    }

    /** Builds the whole table on the floor of the world far above the test room and waits for the check of the hydrogen tile. */
    private static void wall(GameTestHelper helper) {
        BlockPos hydrogen = helper.absolutePos(TILE).above(60);
        BlockState state = KnowledgeContent.ELEMENT_DISPLAY.get().defaultBlockState().setValue(ElementDisplayBlock.FACE, AttachFace.WALL).setValue(ElementDisplayBlock.FACING, Direction.SOUTH);
        for (Element element : Element.ALL) {
            BlockPos pos = ElementWall.position(hydrogen, state, element, 1);
            helper.getLevel().setBlockAndUpdate(pos, state);
            ItemStack stack = sampleOf(element);
            helper.assertTrue(helper.getLevel().getBlockEntity(pos) instanceof ElementDisplayBlockEntity display && display.insert(stack, null), "No sample for " + element);
        }
        helper.runAfterDelay(60, () -> {
            boolean complete = helper.getLevel().getBlockEntity(hydrogen) instanceof ElementDisplayBlockEntity display && display.wasComplete();
            for (Element element : Element.ALL) {
                helper.getLevel().removeBlock(ElementWall.position(hydrogen, state, element, 1), false);
            }
            helper.assertTrue(complete, "The wall was not recognised");
            helper.succeed();
        });
    }

    private static ItemStack sampleOf(Element element) {
        return switch (element.kind) {
            case METAL -> ModItems.stack(element.id + "_ingot");
            case CRYSTAL -> ModItems.stack(element.crystalId());
            case EXISTING -> ModItems.stack(element.id + "_dust");
            case TRAPPED -> ModItems.stack(element.id + "_ion_trap");
            case FLUID -> {
                ItemStack canister = ModItems.stack("canister");
                ItemFluid.set(canister, new FluidAmount(ModFluids.get(element.id), 1000));
                yield canister;
            }
        };
    }

    /** Every element has its own place in the table and a criterion in the discovery advancement. */
    private static void table(GameTestHelper helper) {
        Set<PeriodicTable.Cell> cells = new HashSet<>();
        Advancement table = helper.getLevel().getServer().getAdvancements().getAdvancement(Discoveries.TABLE);
        helper.assertTrue(table != null, "The discovery advancement is missing");
        for (Element element : Element.ALL) {
            PeriodicTable.Cell cell = PeriodicTable.cell(element);
            helper.assertTrue(cells.add(cell) && PeriodicTable.at(cell.column(), cell.row()) == element, "Wrong place for " + element);
            helper.assertTrue(table.getCriteria().containsKey(element.id), "No criterion for " + element);
        }
        helper.assertTrue(table.getCriteria().size() == Element.ALL.size(), "Too many criteria");
        helper.assertTrue(PeriodicTable.group(Element.of("titanium")) == 4 && PeriodicTable.group(Element.of("oganesson")) == 18, "Wrong group");
        helper.assertTrue(helper.getLevel().getServer().getAdvancements().getAdvancement(Discoveries.MENDELEEV) != null, "The final advancement is missing");
        helper.succeed();
    }

    private static void shells(GameTestHelper helper) {
        for (Element element : Element.ALL) {
            int sum = 0;
            for (int electrons : ElectronShells.of(element.number)) {
                helper.assertTrue(electrons >= 0, "Negative shell in " + element);
                sum += electrons;
            }
            helper.assertTrue(sum == element.number, "Wrong electron count for " + element);
        }
        helper.succeed();
    }
}

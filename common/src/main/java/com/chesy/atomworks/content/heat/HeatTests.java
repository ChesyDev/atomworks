package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.chesy.atomworks.machine.TallMachineBlock;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModItems;
import com.chesy.atomworks.storage.MachineInventory;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class HeatTests {
    private static final BlockPos ETCHER = new BlockPos(4, 4, 4);
    private static final BlockPos DEPOT = ETCHER.below(2);
    private static final String WAFER = "silicon_wafer";

    private HeatTests() {
    }

    static void add() {
        ModGameTests.add("laser_etcher_depot", 400, HeatTests::etchOnDepot);
        ModGameTests.add("laser_etcher_ignores", 200, HeatTests::ignoreOtherItems);
        ModGameTests.add("laser_etcher_belt", 600, HeatTests::etchOnBelt);
        ModGameTests.add("laser_etcher_ground", 400, HeatTests::etchOnGround);
        ModGameTests.add("laser_etcher_lens", 100, HeatTests::changeLens);
        ModGameTests.add("arc_furnace_light", 600, HeatTests::lightWhileRunning);
        ModGameTests.add("arc_furnace_throw", 200, HeatTests::throwItemsIn);
        ModGameTests.add("arc_furnace_wrench", 100, HeatTests::pickUpWithWrench);
    }

    private static LaserEtcherBlockEntity etcher(GameTestHelper helper, String lens) {
        helper.setBlock(ETCHER, HeatContent.LASER_ETCHER.get());
        MachineTests.motor(helper, ETCHER.south(), Direction.NORTH, 256);
        LaserEtcherBlockEntity etcher = MachineTests.entity(helper, ETCHER);
        if (!lens.isEmpty()) {
            etcher.exchangeLens(ModItems.stack(lens));
        }
        return etcher;
    }

    private static MachineRecipe recipe(GameTestHelper helper, String lens) {
        return MachineRecipeType.LASER_ETCHING.all(helper.getLevel()).stream().map(holder -> holder)
            .filter(recipe -> recipe.items().get(0).test(ModItems.stack(WAFER)) && recipe.catalyst().orElseThrow().test(ModItems.stack(lens)))
            .findFirst().orElseThrow(() -> new IllegalStateException("No etching recipe for " + lens));
    }

    /** Three wafers one after the other, all results stay on the depot. */
    private static void etchOnDepot(GameTestHelper helper) {
        ItemStack result = recipe(helper, "ruby_lens").results().get(0).stack();
        helper.setBlock(DEPOT, AllBlocks.DEPOT.get());
        LaserEtcherBlockEntity etcher = etcher(helper, "ruby_lens");
        DepotBlockEntity depot = MachineTests.entity(helper, DEPOT);
        depot.setHeldItem(ModItems.stack(WAFER).copyWithCount(3));
        helper.succeedWhen(() -> {
            DepotBehaviour behaviour = BlockEntityBehaviour.get(depot, DepotBehaviour.TYPE);
            helper.assertTrue(depot.getHeldItem().is(result.getItem()), "Depot holds " + depot.getHeldItem());
            helper.assertTrue(behaviour.getPresentStackSize() == 3 * result.getCount(), "Depot has " + behaviour.getPresentStackSize() + " items");
            helper.assertFalse(etcher.isRunning(), "Etcher still runs");
            helper.assertTrue(etcher.lens().is(ModItems.get("ruby_lens")), "Lens is gone");
        });
    }

    private static void ignoreOtherItems(GameTestHelper helper) {
        helper.setBlock(DEPOT, AllBlocks.DEPOT.get());
        LaserEtcherBlockEntity etcher = etcher(helper, "ruby_lens");
        DepotBlockEntity depot = MachineTests.entity(helper, DEPOT);
        depot.setHeldItem(new ItemStack(Items.STICK));
        helper.runAfterDelay(60, () -> {
            helper.assertFalse(etcher.isRunning(), "Etcher works on a stick");
            etcher.exchangeLens(ItemStack.EMPTY);
            depot.setHeldItem(ModItems.stack(WAFER));
        });
        helper.runAfterDelay(120, () -> {
            helper.assertFalse(etcher.isRunning(), "Etcher works without a lens");
            helper.assertTrue(depot.getHeldItem().is(ModItems.get(WAFER)), "Wafer changed without a lens");
            helper.succeed();
        });
    }

    /** A stick has to pass, the wafer behind it has to be etched. Both end on the depot or in the output of the belt. */
    private static void etchOnBelt(GameTestHelper helper) {
        ItemStack result = recipe(helper, "garnet_lens").results().get(0).stack();
        BlockPos start = DEPOT.west(2);
        BlockPos end = DEPOT.east(2);
        for (BlockPos pos : new BlockPos[]{start, end}) {
            helper.setBlock(pos, AllBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        }
        BeltConnectorItem.createBelts(helper.getLevel(), helper.absolutePos(start), helper.absolutePos(end));
        MachineTests.motor(helper, start.south(), Direction.NORTH, 32);
        etcher(helper, "garnet_lens");
        helper.runAfterDelay(20, () -> {
            BeltBlockEntity belt = MachineTests.entity(helper, start);
            boolean east = belt.getMovementFacing() == Direction.EAST;
            BlockPos first = east ? start : end;
            put(helper, first, new ItemStack(Items.STICK));
            helper.runAfterDelay(30, () -> put(helper, first, ModItems.stack(WAFER)));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(MachineTests.itemsOnGround(helper, Items.STICK) > 0, "No stick");
            helper.assertTrue(MachineTests.itemsOnGround(helper, result.getItem()) > 0, "No result");
            helper.assertTrue(MachineTests.itemsOnGround(helper, ModItems.get(WAFER)) == 0, "Wafer left");
        });
    }

    private static void put(GameTestHelper helper, BlockPos belt, ItemStack stack) {
        DirectBeltInputBehaviour input = BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(belt), DirectBeltInputBehaviour.TYPE);
        helper.assertTrue(input.handleInsertion(stack, Direction.DOWN, false).isEmpty(), "Belt does not take " + stack);
    }

    private static void etchOnGround(GameTestHelper helper) {
        ItemStack result = recipe(helper, "excimer_cell").results().get(0).stack();
        helper.setBlock(DEPOT, Blocks.STONE);
        etcher(helper, "excimer_cell");
        Vec3 spot = helper.absoluteVec(Vec3.atBottomCenterOf(DEPOT.above()));
        ItemEntity item = new ItemEntity(helper.getLevel(), spot.x, spot.y, spot.z, ModItems.stack(WAFER).copyWithCount(2));
        item.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(item);
        helper.succeedWhen(() -> {
            int made = MachineTests.itemsOnGround(helper, result.getItem());
            helper.assertTrue(made == 2 * result.getCount(), "Made " + made);
            helper.assertTrue(item.isRemoved(), "Wafers left");
        });
    }

    private static void changeLens(GameTestHelper helper) {
        LaserEtcherBlockEntity etcher = etcher(helper, "");
        Player player = MachineTests.mockPlayer(helper, GameType.SURVIVAL);
        use(helper, player, ModItems.stack("ruby_lens").copyWithCount(2));
        helper.assertTrue(etcher.lens().is(ModItems.get("ruby_lens")) && player.getMainHandItem().getCount() == 1, "Ruby lens not inserted");
        use(helper, player, ModItems.stack("garnet_lens"));
        helper.assertTrue(etcher.lens().is(ModItems.get("garnet_lens")), "Lens not exchanged");
        helper.assertTrue(player.getInventory().contains(ModItems.stack("ruby_lens")), "Old lens lost");
        player.getInventory().clearContent();
        use(helper, player, ItemStack.EMPTY);
        helper.assertTrue(etcher.lens().is(ModItems.get("garnet_lens")), "Lens came out without sneaking");
        player.setShiftKeyDown(true);
        use(helper, player, ItemStack.EMPTY);
        helper.assertTrue(etcher.lens().isEmpty() && player.getInventory().contains(ModItems.stack("garnet_lens")), "Lens did not come back");
        helper.succeed();
    }

    private static void use(GameTestHelper helper, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(ETCHER);
        helper.getBlockState(ETCHER).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false));
    }

    private static ArcFurnaceBlockEntity furnace(GameTestHelper helper) {
        BlockState state = HeatContent.ARC_FURNACE.get().defaultBlockState().setValue(HorizontalMachineBlock.HORIZONTAL_FACING, Direction.NORTH);
        helper.setBlock(MachineTests.MACHINE, state);
        helper.setBlock(MachineTests.MACHINE.above(), state.setValue(TallMachineBlock.HALF, DoubleBlockHalf.UPPER));
        return MachineTests.entity(helper, MachineTests.MACHINE);
    }

    private static void lightWhileRunning(GameTestHelper helper) {
        ArcFurnaceBlockEntity furnace = furnace(helper);
        MachineTests.motor(helper, MachineTests.MACHINE.south(), Direction.NORTH, 256);
        MachineTests.fill(furnace, MachineRecipeType.ARC_SMELTING.all(helper.getLevel()).get(0));
        helper.startSequence()
            .thenWaitUntil(() -> checkLight(helper, true))
            .thenWaitUntil(() -> helper.assertFalse(furnace.isRunning(), "Still running"))
            .thenWaitUntil(() -> checkLight(helper, false))
            .thenExecute(() -> helper.assertTrue(furnace.getSpeed() != 0, "Lost its rotation"))
            .thenSucceed();
    }

    private static void checkLight(GameTestHelper helper, boolean lit) {
        for (BlockPos pos : new BlockPos[]{MachineTests.MACHINE, MachineTests.MACHINE.above()}) {
            helper.assertBlockProperty(pos, GlowingMachineBlock.LIT, lit);
        }
    }

    private static void throwItemsIn(GameTestHelper helper) {
        ArcFurnaceBlockEntity furnace = furnace(helper);
        ItemStack input = MachineRecipeType.ARC_SMELTING.all(helper.getLevel()).get(0).items().get(0).displayStacks().get(0).copyWithCount(5);
        Vec3 spot = helper.absoluteVec(Vec3.atBottomCenterOf(MachineTests.MACHINE).add(0, 0.9, 0));
        ItemEntity item = new ItemEntity(helper.getLevel(), spot.x, spot.y, spot.z, input.copy());
        item.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(item);
        helper.succeedWhen(() -> {
            ItemStack inside = furnace.inventory().getItem(furnace.inventory().slots(MachineInventory.Role.INPUT)[0]);
            helper.assertTrue(ItemStack.matches(inside, input) && item.isRemoved(), "Furnace has " + inside);
        });
    }

    private static void pickUpWithWrench(GameTestHelper helper) {
        furnace(helper);
        Player player = MachineTests.mockPlayer(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        BlockPos upper = helper.absolutePos(MachineTests.MACHINE.above());
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(upper), Direction.WEST, upper, false));
        HeatContent.ARC_FURNACE.get().onSneakWrenched(helper.getLevel().getBlockState(upper), context);
        helper.assertTrue(player.getInventory().countItem(HeatContent.ARC_FURNACE.get().asItem()) == 1, "Player did not get the machine");
        helper.assertBlockPresent(Blocks.AIR, MachineTests.MACHINE);
        helper.assertBlockPresent(Blocks.AIR, MachineTests.MACHINE.above());
        helper.succeed();
    }
}

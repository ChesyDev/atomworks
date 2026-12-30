package com.chesy.atomworks.content.decor;

import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.fluid.ItemFluid;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModItems;
import com.chesy.atomworks.registry.RegistryHandler;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

final class DecorTests {
    private static final BlockPos POS = new BlockPos(4, 2, 4);

    private DecorTests() {
    }

    static void init() {
        ModGameTests.add("decor_place", 40, DecorTests::placeAll);
        ModGameTests.add("decor_lamp", 100, DecorTests::lamps);
        ModGameTests.add("decor_burner_sample", 60, DecorTests::burnerSample);
        ModGameTests.add("decor_burner_off", 100, DecorTests::burnerOff);
        ModGameTests.add("decor_burner_touch", 200, DecorTests::burnerTouch);
        ModGameTests.add("decor_grate_water", 100, DecorTests::grateWater);
        ModGameTests.add("decor_grate_air", 40, DecorTests::grateAir);
        ModGameTests.add("decor_glass_blast", 40, DecorTests::glassBlast);
        ModGameTests.add("decor_nodule", 100, DecorTests::nodule);
    }

    private static void placeAll(GameTestHelper helper) {
        for (RegistryHandler<? extends Block> handler : DecorContent.ALL) {
            Block block = handler.get();
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                helper.setBlock(POS, Blocks.AIR);
                helper.setBlock(POS, state);
                helper.assertTrue(helper.getBlockState(POS) == state, "Could not place " + state);
            }
            helper.assertTrue(new ItemStack(block).getItem() != Items.AIR, "No item for " + handler.id());
            helper.assertTrue(!Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(POS), null).isEmpty(), "No drop for " + handler.id());
        }
        for (RegistryHandler<? extends Block> glass : List.of(DecorContent.REINFORCED_GLASS, DecorContent.LEAD_GLASS, DecorContent.VENT_GRATE)) {
            BlockState state = glass.get().defaultBlockState();
            helper.assertTrue(state.propagatesSkylightDown(helper.getLevel(), helper.absolutePos(POS)), "No sky light through " + glass.id());
            helper.assertTrue(state.getLightBlock(helper.getLevel(), helper.absolutePos(POS)) == 0, "Light gets lost in " + glass.id());
        }
        helper.succeed();
    }

    private static void lamps(GameTestHelper helper) {
        List<RegistryHandler<? extends Block>> lamps = DecorContent.LAMPS.stream().filter(lamp -> lamp.get() instanceof GasLampBlock).toList();
        helper.assertTrue(lamps.size() == 10, "Expected ten gas lamps, found " + lamps.size());
        for (int i = 0; i < lamps.size(); i++) {
            BlockPos pos = new BlockPos(1 + i % 5, 2, 1 + i / 5 * 3);
            helper.setBlock(pos, lamps.get(i).get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.values()[i % 3]));
            helper.assertBlockProperty(pos, GasLampBlock.LIT, true);
            int light = helper.getBlockState(pos).getLightEmission();
            helper.assertTrue(light >= 13 && light <= 15, "Light of " + lamps.get(i).id() + " is " + light);
            helper.setBlock(pos.above(), Blocks.REDSTONE_BLOCK);
        }
        helper.runAfterDelay(5, () -> {
            for (int i = 0; i < lamps.size(); i++) {
                BlockPos pos = new BlockPos(1 + i % 5, 2, 1 + i / 5 * 3);
                helper.assertBlockProperty(pos, GasLampBlock.LIT, false);
                helper.assertTrue(helper.getBlockState(pos).getLightEmission() == 0, "Lamp still gives light");
                helper.setBlock(pos.above(), Blocks.AIR);
            }
        });
        helper.runAfterDelay(10, () -> {
            for (int i = 0; i < lamps.size(); i++) {
                helper.assertBlockProperty(new BlockPos(1 + i % 5, 2, 1 + i / 5 * 3), GasLampBlock.LIT, true);
            }
            helper.succeed();
        });
    }

    private static BunsenBurnerBlockEntity burner(GameTestHelper helper) {
        helper.setBlock(POS, DecorContent.BUNSEN_BURNER.get());
        return MachineTests.entity(helper, POS);
    }

    private static void click(GameTestHelper helper, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.useBlock(POS, player);
    }

    private static void expect(GameTestHelper helper, BunsenBurnerBlockEntity burner, @Nullable String element, int color) {
        Element wanted = element == null ? null : Element.of(element);
        helper.assertTrue(burner.sample() == wanted, "Flame shows " + burner.sample() + " and not " + element);
        helper.assertTrue(FlameColors.of(burner.sample()) == color, "Wrong flame colour for " + element);
    }

    /** Any item with the fluid component, so the test does not need the canister itself. */
    private static ItemStack container(String fluid) {
        ItemStack stack = new ItemStack(Items.GLASS_BOTTLE);
        ItemFluid.set(stack, new FluidAmount(ModFluids.get(fluid), 1000));
        return stack;
    }

    private static void burnerSample(GameTestHelper helper) {
        BunsenBurnerBlockEntity burner = burner(helper);
        Player player = MachineTests.mockPlayer(helper, GameType.SURVIVAL);
        expect(helper, burner, null, FlameColors.GAS);
        click(helper, player, ModItems.stack("lithium_ingot"));
        expect(helper, burner, "lithium", 0xF0244E);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "The sample was used up");
        click(helper, player, ModItems.stack("strontium_dust"));
        expect(helper, burner, "strontium", 0xFF2A20);
        click(helper, player, ModItems.stack("sulfur"));
        expect(helper, burner, "sulfur", 0x4C70FF);
        click(helper, player, new ItemStack(Items.COPPER_INGOT));
        expect(helper, burner, "copper", 0x20DC80);
        click(helper, player, new ItemStack(Blocks.DIRT));
        expect(helper, burner, "copper", 0x20DC80);
        click(helper, player, container("neon"));
        helper.assertTrue(burner.sample() == Element.of("neon"), "A container with neon is a sample too");
        click(helper, player, container("brine"));
        helper.assertTrue(burner.sample() == Element.of("neon"), "Brine is not an element");
        click(helper, player, ItemStack.EMPTY);
        expect(helper, burner, null, FlameColors.GAS);
        for (Element element : Element.ALL) {
            int color = FlameColors.of(element);
            int brightest = Math.max(color >> 16 & 255, Math.max(color >> 8 & 255, color & 255));
            helper.assertTrue(color >> 24 == 0 && brightest >= 200, "The flame of " + element + " is too dark");
        }
        helper.succeed();
    }

    private static void burnerOff(GameTestHelper helper) {
        BunsenBurnerBlockEntity burner = burner(helper);
        Player player = MachineTests.mockPlayer(helper, GameType.SURVIVAL);
        helper.assertBlockProperty(POS, BunsenBurnerBlock.LIT, true);
        helper.assertTrue(helper.getBlockState(POS).getLightEmission() == 12, "A burning flame gives light 12");
        helper.setBlock(POS.east(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(4, () -> {
            helper.assertBlockProperty(POS, BunsenBurnerBlock.LIT, false);
            helper.assertTrue(helper.getBlockState(POS).getLightEmission() == 0, "No light without a flame");
            click(helper, player, ModItems.stack("sodium_dust"));
            expect(helper, burner, null, FlameColors.GAS);
            helper.setBlock(POS.east(), Blocks.AIR);
        });
        helper.runAfterDelay(8, () -> {
            helper.assertBlockProperty(POS, BunsenBurnerBlock.LIT, true);
            BlockPos pos = helper.absolutePos(POS);
            DecorContent.BUNSEN_BURNER.get().placeLiquid(helper.getLevel(), pos, helper.getBlockState(POS), Fluids.WATER.getSource(false));
            helper.assertBlockProperty(POS, BunsenBurnerBlock.LIT, false);
            helper.assertBlockProperty(POS, BunsenBurnerBlock.WATERLOGGED, true);
            DecorContent.BUNSEN_BURNER.get().pickupBlock(helper.getLevel(), pos, helper.getBlockState(POS));
            helper.assertBlockProperty(POS, BunsenBurnerBlock.WATERLOGGED, false);
            helper.assertBlockProperty(POS, BunsenBurnerBlock.LIT, true);
            player.setShiftKeyDown(true);
            click(helper, player, ItemStack.EMPTY);
            helper.assertBlockProperty(POS, BunsenBurnerBlock.LIT, false);
            helper.setBlock(POS.east(), Blocks.STONE);
            helper.assertBlockProperty(POS, BunsenBurnerBlock.LIT, false);
            click(helper, player, ItemStack.EMPTY);
            helper.assertBlockProperty(POS, BunsenBurnerBlock.LIT, true);
            helper.succeed();
        });
    }

    private static void burnerTouch(GameTestHelper helper) {
        burner(helper);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(POS.relative(side), Blocks.GLASS);
            helper.setBlock(POS.relative(side).above(), Blocks.GLASS);
        }
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, POS.above());
        helper.runAfterDelay(25, () -> helper.assertTrue(!cow.isOnFire(), "A short touch must be harmless"));
        helper.runAfterDelay(26, () -> helper.succeedWhen(() -> helper.assertTrue(cow.isOnFire(), "A long touch must burn")));
    }

    private static void grateWater(GameTestHelper helper) {
        BlockPos grate = POS.above(2);
        helper.setBlock(grate, DecorContent.VENT_GRATE.get());
        DecorContent.VENT_GRATE.get().placeLiquid(helper.getLevel(), helper.absolutePos(grate), helper.getBlockState(grate), Fluids.WATER.getSource(false));
        helper.assertBlockProperty(grate, BlockStateProperties.WATERLOGGED, true);
        helper.assertTrue(helper.getBlockState(grate).isFaceSturdy(helper.getLevel(), helper.absolutePos(grate), Direction.UP), "Blocks can stand on a grate");
        helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.WATER, grate.below()));
    }

    private static void grateAir(GameTestHelper helper) {
        BlockPos fan = helper.absolutePos(POS.west(3));
        helper.setBlock(POS, DecorContent.STAINLESS_STEEL_CASING.get());
        helper.assertTrue(AirCurrent.getFlowLimit(helper.getLevel(), fan, 5, Direction.EAST) < 5, "A casing has to stop the air");
        helper.setBlock(POS, DecorContent.VENT_GRATE.get());
        helper.assertTrue(AirCurrent.getFlowLimit(helper.getLevel(), fan, 5, Direction.EAST) == 5, "Air has to pass the grate");
        helper.succeed();
    }

    private static void glassBlast(GameTestHelper helper) {
        helper.setBlock(POS.east(), DecorContent.REINFORCED_GLASS.get());
        helper.setBlock(POS.west(), Blocks.GLASS);
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(POS));
        helper.getLevel().explode(null, center.x, center.y, center.z, 4, Level.ExplosionInteraction.TNT);
        helper.assertBlockPresent(DecorContent.REINFORCED_GLASS.get(), POS.east());
        helper.assertBlockNotPresent(Blocks.GLASS, POS.west());
        helper.succeed();
    }

    private static void nodule(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.CLAY);
        helper.setBlock(POS, Blocks.WATER);
        helper.setBlock(POS, DecorContent.MANGANESE_NODULE.get());
        helper.assertBlockProperty(POS, ManganeseNoduleBlock.WATERLOGGED, true);
        helper.assertTrue(helper.getBlockState(POS).getFluidState().isSource(), "Nodules lie in water");
        helper.setBlock(POS.below(), Blocks.AIR);
        helper.succeedWhen(() -> helper.assertBlockNotPresent(DecorContent.MANGANESE_NODULE.get(), POS));
    }
}

package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.content.nuclear.Radiation;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.registry.ModComponents;
import com.chesy.atomworks.registry.ModFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class EquipmentTests {
    private static final BlockPos MIDDLE = new BlockPos(4, 2, 4);

    private EquipmentTests() {
    }

    static void init() {
        ModGameTests.add("equipment_canister_tank", 60, EquipmentTests::canisterAtTank);
        ModGameTests.add("equipment_canister_stacks", 20, EquipmentTests::canisterStacks);
        ModGameTests.add("equipment_cutter", 40, EquipmentTests::cutter);
        ModGameTests.add("equipment_cutter_sneak", 40, EquipmentTests::cutterSneaking);
        ModGameTests.add("equipment_hazmat", 40, EquipmentTests::hazmat);
        ModGameTests.add("equipment_release", 40, EquipmentTests::release);
        ModGameTests.add("equipment_fertilizer", 40, EquipmentTests::fertilizer);
        ModGameTests.add("equipment_formula", 20, EquipmentTests::formula);
    }

    /** One click moves all of it: from the full canister into a Create tank and back again. */
    private static void canisterAtTank(GameTestHelper helper) {
        helper.setBlock(MIDDLE, AllBlocks.FLUID_TANK.get());
        helper.runAfterDelay(5, () -> {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            Fluid oxygen = ModFluids.get("oxygen");
            player.setItemInHand(InteractionHand.MAIN_HAND, FluidContainerItem.filled(new ItemStack(EquipmentContent.CANISTER.get()), oxygen));
            click(helper, player);
            amount(helper, player, 0, "after emptying it");
            helper.assertTrue(player.getMainHandItem().getMaxStackSize() == 16, "Empty canisters have to stack");
            click(helper, player);
            amount(helper, player, CanisterItem.CAPACITY, "after filling it again");
            helper.assertTrue(ModComponents.fluid(player.getMainHandItem()).fluid() == oxygen, "Wrong fluid in the canister");
            helper.succeed();
        });
    }

    private static void click(GameTestHelper helper, Player player) {
        BlockPos pos = helper.absolutePos(MIDDLE);
        helper.useBlock(MIDDLE, player, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0, -0.5), Direction.NORTH, pos, false));
    }

    private static void amount(GameTestHelper helper, Player player, int expected, String when) {
        int found = FluidContainerItem.amount(player.getMainHandItem());
        helper.assertTrue(found == expected, "Canister holds " + found + " mB instead of " + expected + " " + when);
    }

    private static void canisterStacks(GameTestHelper helper) {
        ItemStack canister = new ItemStack(EquipmentContent.CANISTER.get());
        ItemStack fresh = canister.copy();
        helper.assertTrue(canister.getMaxStackSize() == 16, "Empty canisters have to stack to 16");
        ModComponents.setFluid(canister, new FluidAmount(ModFluids.get("neon"), 500));
        helper.assertTrue(canister.getMaxStackSize() == 1, "Filled canisters must not stack");
        ModComponents.setFluid(canister, FluidAmount.EMPTY);
        helper.assertTrue(ItemStack.isSameItemSameComponents(canister, fresh), "An emptied canister has to stack with a new one");
        helper.assertTrue(PlasmaCutterItem.isGas(ModFluids.get("argon")) && !PlasmaCutterItem.isGas(ModFluids.get("oxygen")), "The cutter takes the wrong gas");
        helper.assertTrue(HydrogenJetpackItem.isFuel(ModFluids.get("hydrogen")) && !HydrogenJetpackItem.isFuel(ModFluids.get("methane")), "The jetpack takes the wrong gas");
        helper.succeed();
    }

    private static void cutter(GameTestHelper helper) {
        cut(helper, false, 9);
    }

    private static void cutterSneaking(GameTestHelper helper) {
        cut(helper, true, 1);
    }

    /** Wall of stone with obsidian in one corner and a chest in another one, both have to stay. */
    private static void cut(GameTestHelper helper, boolean sneaking, int expected) {
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-2, -1, 0), MIDDLE.offset(2, 3, 0))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        BlockPos center = MIDDLE.above();
        helper.setBlock(center.offset(1, 1, 0), Blocks.OBSIDIAN);
        helper.setBlock(center.offset(-1, 1, 0), Blocks.CHEST);
        ServerPlayer player = MachineTests.player(helper);
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 1)));
        player.moveTo(stand.x, stand.y, stand.z, 0, 0);
        player.setShiftKeyDown(sneaking);
        ItemStack cutter = FluidContainerItem.filled(new ItemStack(EquipmentContent.PLASMA_CUTTER.get()), ModFluids.get("argon"));
        player.setItemInHand(InteractionHand.MAIN_HAND, cutter);
        lookAt(player, Vec3.atCenterOf(helper.absolutePos(center)));
        player.gameMode.destroyBlock(helper.absolutePos(center));
        int gone = 0;
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-2, -1, 0), MIDDLE.offset(2, 3, 0))) {
            gone += helper.getBlockState(pos).isAir() ? 1 : 0;
        }
        int left = sneaking ? expected : expected - 2;
        int used = PlasmaCutterItem.CAPACITY - FluidContainerItem.amount(player.getMainHandItem());
        helper.assertBlockPresent(Blocks.OBSIDIAN, center.offset(1, 1, 0));
        helper.assertBlockPresent(Blocks.CHEST, center.offset(-1, 1, 0));
        helper.assertTrue(gone == left, "Cut " + gone + " blocks instead of " + left);
        helper.assertTrue(used == left * 4, "Used " + used + " mB instead of " + left * 4);
        helper.assertItemEntityCountIs(Items.COBBLESTONE, center, 5, left);
        helper.succeed();
    }

    private static void lookAt(Player player, Vec3 target) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target);
    }

    private static void hazmat(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        wear(player, EquipmentContent.HAZMAT_HELMET.get(), EquipmentContent.HAZMAT_CHESTPLATE.get());
        helper.assertTrue(!HazmatArmor.isProtected(player), "Half a suit must not protect");
        float half = Radiation.armorFactor(player);
        wear(player, EquipmentContent.HAZMAT_LEGGINGS.get(), EquipmentContent.HAZMAT_BOOTS.get());
        helper.assertTrue(HazmatArmor.isProtected(player), "The full suit has to protect");
        helper.assertTrue(HazmatArmor.hasVisor(player), "The mask has to work as goggles");
        helper.assertTrue(GogglesItem.isWearingGoggles(player), "Create has to accept the mask as goggles");
        helper.assertTrue(half == 0.5F && Radiation.armorFactor(player) == 0, "Two pieces let through " + half + " and four " + Radiation.armorFactor(player));
        helper.succeed();
    }

    private static void wear(LivingEntity entity, Item... pieces) {
        for (Item piece : pieces) {
            ItemStack stack = new ItemStack(piece);
            entity.setItemSlot(entity.getEquipmentSlotForItem(stack), stack);
        }
    }

    private static void release(GameTestHelper helper) {
        LivingEntity open = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        LivingEntity suited = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(3, 1, 2));
        wear(suited, EquipmentContent.HAZMAT_HELMET.get(), EquipmentContent.HAZMAT_CHESTPLATE.get(), EquipmentContent.HAZMAT_LEGGINGS.get(), EquipmentContent.HAZMAT_BOOTS.get());
        AABB area = new AABB(helper.absolutePos(new BlockPos(2, 1, 2))).inflate(2);
        FluidRelease.effects(helper.getLevel(), area, ModFluids.get("chlorine"), 5);
        FluidRelease.effects(helper.getLevel(), area, ModFluids.get("helium"), 5);
        helper.assertTrue(open.hasEffect(MobEffects.POISON) && open.getHealth() < open.getMaxHealth(), "Chlorine has to hurt without a suit");
        helper.assertTrue(!suited.hasEffect(MobEffects.POISON) && suited.getHealth() == suited.getMaxHealth(), "The suit has to keep chlorine out");
        helper.assertTrue(open.hasEffect(MobEffects.SLOW_FALLING), "Helium has to give slow falling");
        open.setAirSupply(20);
        FluidRelease.effects(helper.getLevel(), area, ModFluids.get("oxygen"), 250);
        helper.assertTrue(open.getAirSupply() == open.getMaxAirSupply(), "Oxygen has to refill the air");
        FluidRelease.effects(helper.getLevel(), area, ModFluids.get("hydrogen"), 20);
        helper.assertTrue(!open.isOnFire(), "Hydrogen must not burn by itself");
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.TORCH);
        FluidRelease.effects(helper.getLevel(), area, ModFluids.get("hydrogen"), 20);
        helper.assertTrue(open.isOnFire(), "Hydrogen has to burn beside a torch");
        helper.succeed();
    }

    private static void fertilizer(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, 0, 1))) {
            helper.setBlock(pos.below(), Blocks.FARMLAND);
            helper.setBlock(pos, Blocks.WHEAT);
        }
        helper.assertTrue(FertilizerItem.feedField(helper.getLevel(), helper.absolutePos(MIDDLE)), "Nothing was fed");
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, 0, 1))) {
            helper.assertTrue(helper.getBlockState(pos).getValue(CropBlock.AGE) >= 4, "Wheat did not grow");
        }
        helper.succeed();
    }

    private static float calcium(Composition composition) {
        return (float) composition.shares().stream().filter(share -> share.element().id.equals("calcium")).mapToDouble(Composition.Share::percent).sum();
    }

    private static void formula(GameTestHelper helper) {
        Composition water = Composition.parse("H2O");
        helper.assertTrue(Math.abs(water.shares().get(0).percent() - 88.8F) < 0.2F, "Water has to be 88.8 percent oxygen");
        helper.assertTrue(Formula.pretty("H2SO4").equals("H\u2082SO\u2084") && Formula.pretty("235UF6").equals("\u00b2\u00b3\u2075UF\u2086"), "Wrong small digits");
        helper.assertTrue(Compositions.seawater().shares().stream().anyMatch(share -> share.element().id.equals("chlorine")), "Sea water has no salt");
        helper.assertTrue(Compositions.seawater().shares().stream().anyMatch(share -> share.element().id.equals("sulfur") && share.percent() > 0.08F), "Sea water has too little sulfur");
        Composition warden = Compositions.of(EntityType.WARDEN.create(helper.getLevel()));
        Composition pig = Compositions.of(EntityType.PIG.create(helper.getLevel()));
        helper.assertTrue(calcium(warden) > 5 * calcium(pig), "A warden needs strong bones");
        for (Block block : BuiltInRegistries.BLOCK) {
            Composition composition = Compositions.of(block.defaultBlockState());
            if (composition != null) {
                float sum = 0;
                for (Composition.Share share : composition.shares()) {
                    sum += share.percent();
                }
                helper.assertTrue(Math.abs(sum - 100) < 0.1F, "Shares of " + block + " add up to " + sum);
            }
        }
        helper.succeed();
    }
}

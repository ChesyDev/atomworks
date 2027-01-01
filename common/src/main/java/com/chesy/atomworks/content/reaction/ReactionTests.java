package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.content.equipment.EquipmentContent;
import com.chesy.atomworks.content.equipment.FluidRelease;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModItems;
import com.chesy.atomworks.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ReactionTests {
    private static final BlockPos MIDDLE = new BlockPos(4, 2, 4);

    private ReactionTests() {
    }

    static void init() {
        ModGameTests.add("reaction_sodium", 120, ReactionTests::sodium);
        ModGameTests.add("reaction_lithium", 200, ReactionTests::lithium);
        ModGameTests.add("reaction_dry", 100, ReactionTests::dry);
        ModGameTests.add("reaction_block", 120, ReactionTests::block);
        ModGameTests.add("reaction_hand", 40, ReactionTests::hand);
        ModGameTests.add("reaction_gas_later", 100, ReactionTests::gasLater);
        ModGameTests.add("reaction_gas_thins", 600, ReactionTests::gasThins);
        ModGameTests.add("reaction_gas_measured", 40, ReactionTests::gasMeasured);
        ModGameTests.add("reaction_gas_command", 40, ReactionTests::gasCommand);
        ModGameTests.add("reaction_config", 40, ReactionTests::config);
        ModGameTests.add("reaction_exposure", 40, ReactionTests::exposure);
    }

    /** One block of water in a stone basin. */
    private static void pool(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, -1, -1), MIDDLE.offset(1, 0, 1))) {
            helper.setBlock(pos, Blocks.OBSIDIAN);
        }
        helper.setBlock(MIDDLE, Blocks.WATER);
    }

    private static ItemEntity drop(GameTestHelper helper, ItemStack stack, double x, double y, double z) {
        Vec3 pos = helper.absoluteVec(new Vec3(x, y, z));
        ItemEntity entity = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack, 0, 0, 0);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static void sodium(GameTestHelper helper) {
        pool(helper);
        LivingEntity witness = helper.spawnWithNoFreeWill(EntityType.VILLAGER, MIDDLE.offset(1, 1, 0));
        ItemEntity metal = drop(helper, ModItems.stack("sodium_ingot"), 4.5, 2.6, 4.5);
        helper.runAfterDelay(20, () -> helper.assertTrue(metal.isAlive() && witness.getHealth() == witness.getMaxHealth(), "It went off too early"));
        helper.succeedWhen(() -> helper.assertTrue(!metal.isAlive() && witness.getHealth() < witness.getMaxHealth(), "Sodium did not explode"));
    }

    private static void lithium(GameTestHelper helper) {
        pool(helper);
        LivingEntity witness = helper.spawnWithNoFreeWill(EntityType.VILLAGER, MIDDLE.offset(1, 1, 0));
        ItemEntity metal = drop(helper, new ItemStack(ModItems.get("lithium_ingot"), 2), 4.5, 2.6, 4.5);
        helper.succeedWhen(() -> {
            helper.assertTrue(!metal.isAlive(), "Lithium did not dissolve");
            helper.assertTrue(witness.getHealth() == witness.getMaxHealth(), "Lithium must not explode");
        });
    }

    private static void dry(GameTestHelper helper) {
        pool(helper);
        ItemEntity iron = drop(helper, new ItemStack(Items.IRON_INGOT), 4.5, 2.6, 4.5);
        ItemEntity sodium = drop(helper, ModItems.stack("sodium_ingot"), 1.5, 1.2, 1.5);
        helper.runAfterDelay(90, () -> {
            helper.assertTrue(iron.isAlive(), "Iron must not react");
            helper.assertTrue(sodium.isAlive(), "Dry sodium must not react");
            helper.succeed();
        });
    }

    private static void block(GameTestHelper helper) {
        pool(helper);
        helper.setBlock(new BlockPos(1, 1, 1), ModBlocks.get("sodium_block"));
        helper.setBlock(MIDDLE.above(), ModBlocks.get("sodium_block"));
        helper.runAfterDelay(80, () -> {
            helper.assertBlockPresent(ModBlocks.get("sodium_block"), new BlockPos(1, 1, 1));
            helper.assertBlockNotPresent(ModBlocks.get("sodium_block"), MIDDLE.above());
            helper.succeed();
        });
    }

    private static void hand(GameTestHelper helper) {
        pool(helper);
        ServerPlayer player = MachineTests.player(helper);
        player.setPos(helper.absoluteVec(new Vec3(4.5, 2.1, 4.5)));
        player.getInventory().setItem(20, new ItemStack(ModItems.get("sodium_ingot"), 5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.get("sodium_ingot"), 5));
        player.baseTick();
        player.tickCount = 100;
        player.invulnerableTime = 0;
        WaterReactions.tick(player);
        helper.assertTrue(player.getMainHandItem().getCount() == 4, "The wet piece is still there");
        helper.assertTrue(player.getInventory().getItem(20).getCount() == 5, "The inventory has to stay dry");
        helper.succeed();
    }

    private static void gasLater(GameTestHelper helper) {
        Vec3 pos = helper.absoluteVec(Vec3.atCenterOf(MIDDLE));
        LivingEntity witness = helper.spawnWithNoFreeWill(EntityType.VILLAGER, MIDDLE.offset(1, -1, 0));
        FluidRelease.effects(helper.getLevel(), new AABB(pos, pos).inflate(1), ModFluids.get("hydrogen"), 2000);
        helper.assertTrue(GasClouds.amountAt(helper.getLevel(), pos) >= 2000, "The gas did not stay in the air");
        helper.assertTrue(witness.getHealth() == witness.getMaxHealth(), "It must not burn without a flame");
        helper.setBlock(new BlockPos(4, 1, 4), Blocks.TORCH);
        helper.succeedWhen(() -> helper.assertTrue(witness.getHealth() < witness.getMaxHealth() && GasClouds.amountAt(helper.getLevel(), pos) == 0, "The gas did not explode"));
    }

    private static void gasThins(GameTestHelper helper) {
        Vec3 pos = helper.absoluteVec(Vec3.atCenterOf(MIDDLE));
        GasClouds.add(helper.getLevel(), pos, ModFluids.get("methane"), 1000);
        helper.succeedWhen(() -> helper.assertTrue(GasClouds.amountAt(helper.getLevel(), pos) == 0, "The gas stays for ever"));
    }

    private static void gasMeasured(GameTestHelper helper) {
        Vec3 pos = helper.absoluteVec(Vec3.atCenterOf(MIDDLE));
        helper.assertTrue(GasClouds.measure(helper.getLevel(), pos) == null, "The air should be clean");
        GasClouds.add(helper.getLevel(), pos, ModFluids.get("hydrogen"), 100);
        helper.assertTrue(hasKey(GasClouds.measure(helper.getLevel(), pos), "spectrometer.atomworks.air.flammable"), "A little gas only burns");
        GasClouds.add(helper.getLevel(), pos, ModFluids.get("methane"), 1000);
        Component gas = GasClouds.measure(helper.getLevel(), pos);
        helper.assertTrue(hasKey(gas, "spectrometer.atomworks.air.explosive"), "This much gas explodes");
        helper.assertTrue(((TranslatableContents) gas.getContents()).getArgs()[0].equals(Services.FLUIDS.name(ModFluids.get("methane"))), "The bigger part gives the name");
        helper.succeed();
    }

    /** Only looks at its own cloud, other tests have gas in the air too. */
    private static void gasCommand(GameTestHelper helper) {
        Vec3 pos = helper.absoluteVec(Vec3.atCenterOf(MIDDLE));
        GasClouds.add(helper.getLevel(), pos, ModFluids.get("hydrogen"), 1000);
        GasClouds.View cloud = GasClouds.all(helper.getLevel()).stream().filter(view -> view.pos().closerThan(pos, 1)).findFirst().orElse(null);
        helper.assertTrue(cloud != null && cloud.explosive() && cloud.amount() >= 900, "The list does not have the cloud");
        var server = helper.getLevel().getServer();
        var root = server.getCommands().getDispatcher().getRoot().getChild("atomworks");
        helper.assertTrue(root != null && root.getChild("gas") != null && root.getChild("gas").getChildren().size() == 3, "The command is missing");
        helper.assertTrue(!root.canUse(server.createCommandSourceStack().withPermission(0)), "Players without rights can use it");
        helper.succeed();
    }

    private static boolean hasKey(Component text, String key) {
        return text != null && text.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key);
    }

    /** Both explosions happen in the same tick, so no other test sees the changed setting. */
    private static void config(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.GLASS);
        Vec3 pos = helper.absoluteVec(Vec3.atCenterOf(MIDDLE.above()));
        boolean before = ModConfig.explosionsBreakBlocks;
        ModConfig.explosionsBreakBlocks = false;
        Blasts.explode(helper.getLevel(), pos, 2);
        boolean kept = helper.getBlockState(MIDDLE).is(Blocks.GLASS);
        ModConfig.explosionsBreakBlocks = true;
        Blasts.explode(helper.getLevel(), pos, 2);
        ModConfig.explosionsBreakBlocks = before;
        helper.assertTrue(kept, "The setting has to protect blocks");
        helper.assertBlockNotPresent(Blocks.GLASS, MIDDLE);
        helper.succeed();
    }

    private static void exposure(GameTestHelper helper) {
        LivingEntity open = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 4));
        LivingEntity suited = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(5, 1, 4));
        suited.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EquipmentContent.HAZMAT_HELMET.get()));
        suited.setItemSlot(EquipmentSlot.CHEST, new ItemStack(EquipmentContent.HAZMAT_CHESTPLATE.get()));
        suited.setItemSlot(EquipmentSlot.LEGS, new ItemStack(EquipmentContent.HAZMAT_LEGGINGS.get()));
        suited.setItemSlot(EquipmentSlot.FEET, new ItemStack(EquipmentContent.HAZMAT_BOOTS.get()));
        AABB area = new AABB(helper.absolutePos(new BlockPos(4, 1, 4))).inflate(1.5);
        FluidRelease.effects(helper.getLevel(), area, ModFluids.get("sulfur_dioxide"), 250);
        helper.assertTrue(open.hasEffect(MobEffects.POISON) && !open.hasEffect(MobEffects.BLINDNESS), "One breath has to be bad but not more");
        FluidRelease.effects(helper.getLevel(), area, ModFluids.get("sulfur_dioxide"), 250);
        helper.assertTrue(open.hasEffect(MobEffects.BLINDNESS) && open.getEffect(MobEffects.POISON).getAmplifier() == 1, "The second breath has to be worse");
        helper.assertTrue(open.getHealth() == open.getMaxHealth(), "Two breaths must not hurt at once");
        for (int i = 0; i < 12; i++) {
            open.invulnerableTime = 0;
            FluidRelease.effects(helper.getLevel(), area, ModFluids.get("sulfur_dioxide"), 250);
        }
        helper.assertTrue(!open.isAlive(), "A lot of toxic gas has to be deadly");
        helper.assertTrue(GasExposure.of(suited) == 0 && !suited.hasEffect(MobEffects.POISON), "The suit has to keep the gas out");
        helper.succeed();
    }
}

package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.content.equipment.EquipmentContent;
import com.chesy.atomworks.content.equipment.FluidContainerItem;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.registry.ModComponents;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

/** Game tests of radioactive decay. */
final class DecayTests {
    private static final BlockPos POS = new BlockPos(3, 2, 3);
    private static final double FOREVER = 1e9;
    private static final int POLONIUM = 180 * 1200;

    private DecayTests() {
    }

    static void init() {
        ModGameTests.add("decay_rules", 20, DecayTests::rules);
        ModGameTests.add("decay_half_life", 20, DecayTests::halfLife);
        ModGameTests.add("decay_full_chest", 20, DecayTests::fullChest);
        ModGameTests.add("decay_treasure", 20, DecayTests::treasure);
        ModGameTests.add("decay_vault", 20, DecayTests::vault);
        ModGameTests.add("decay_player", 20, DecayTests::player);
        ModGameTests.add("decay_tritium", 40, DecayTests::tritium);
        ModGameTests.add("decay_radon", 40, DecayTests::radon);
        ModGameTests.add("decay_finds_chest", 300, DecayTests::findsChest);
    }

    private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Blocks.CHEST);
        return (ChestBlockEntity) helper.getBlockEntity(pos);
    }

    private static int count(ChestBlockEntity chest, String id) {
        return chest.countItem(ModItems.get(id));
    }

    private static ItemStack canister(String fluid) {
        return FluidContainerItem.filled(new ItemStack(EquipmentContent.CANISTER.get()), ModFluids.get(fluid));
    }

    private static void rules(GameTestHelper helper) {
        for (String id : Decay.items()) {
            ItemStack stack = ModItems.stack(id);
            helper.assertTrue(!stack.isEmpty() && Decay.halfLife(stack) >= 20 * 1200, "No item or too fast: " + id);
            helper.assertTrue(!Decay.products(stack, 1, helper.getLevel().random).get(0).isEmpty(), id + " turns into nothing");
        }
        for (String id : new String[]{"uranium_ingot", "thorium_ingot", "plutonium_ingot", "radium_ingot", "lead_ingot", "empty_ion_trap"}) {
            helper.assertTrue(Decay.halfLife(ModItems.stack(id)) == 0, id + " must be stable");
        }
        helper.assertTrue(Decay.halfLife(canister("helium")) == 0 && Decay.halfLife(canister("tritium")) > 0, "Canisters are wrong");
        helper.succeed();
    }

    private static void halfLife(GameTestHelper helper) {
        ChestBlockEntity chest = chest(helper, POS);
        for (int slot = 0; slot < 10; slot++) {
            chest.setItem(slot, ModItems.stack("polonium_ingot").copyWithCount(64));
        }
        DecayTicker.storage(helper.getLevel(), chest, POLONIUM);
        int polonium = count(chest, "polonium_ingot"), lead = count(chest, "lead_ingot");
        helper.assertTrue(polonium + lead == 640, "Lost items: " + polonium + " and " + lead);
        helper.assertTrue(Math.abs(lead - 320) < 80, lead + " of 640 decayed in one half-life");
        DecayTicker.storage(helper.getLevel(), chest, FOREVER);
        helper.assertTrue(count(chest, "lead_ingot") == 640, "Something is left");
        helper.succeed();
    }

    private static void fullChest(GameTestHelper helper) {
        ChestBlockEntity chest = chest(helper, POS);
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            chest.setItem(slot, new ItemStack(Items.STONE, 64));
        }
        chest.setItem(4, ModItems.stack("polonium_ingot").copyWithCount(64));
        DecayTicker.storage(helper.getLevel(), chest, POLONIUM);
        helper.assertTrue(count(chest, "polonium_ingot") == 64 && chest.countItem(Items.STONE) == 64 * (chest.getContainerSize() - 1), "A full chest lost items");
        DecayTicker.storage(helper.getLevel(), chest, FOREVER);
        helper.assertTrue(count(chest, "lead_ingot") == 64, "A whole stack has room in its own slot");
        helper.succeed();
    }

    private static void treasure(GameTestHelper helper) {
        ChestBlockEntity chest = chest(helper, POS);
        chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1);
        DecayTicker.storage(helper.getLevel(), chest, FOREVER);
        helper.assertTrue(RadiationSources.isUnopened(chest), "The treasure was rolled");
        helper.succeed();
    }

    private static void vault(GameTestHelper helper) {
        helper.setBlock(POS, AllBlocks.ITEM_VAULT.get());
        ItemVaultBlockEntity vault = (ItemVaultBlockEntity) helper.getBlockEntity(POS);
        vault.getInventoryOfBlock().setStackInSlot(0, ModItems.stack("francium_nugget").copyWithCount(9));
        DecayTicker.storage(helper.getLevel(), vault, FOREVER);
        ItemStack found = Services.STORAGE.vaultItems(vault).get(0);
        helper.assertTrue(found.is(ModItems.get("radium_nugget")) && found.getCount() == 9, "The vault holds " + found);
        helper.succeed();
    }

    private static void player(GameTestHelper helper) {
        ServerPlayer player = MachineTests.player(helper);
        player.getInventory().setItem(3, ModItems.stack("oganesson_ion_trap").copyWithCount(2));
        player.getInventory().setItem(5, canister("tritium"));
        player.getInventory().setItem(40, canister("radon"));
        DecayTicker.player(player, FOREVER);
        helper.assertTrue(player.getInventory().countItem(ModItems.get("livermorium_ion_trap")) == 2, "No livermorium");
        FluidAmount gas = ModComponents.fluid(player.getInventory().getItem(5));
        helper.assertTrue(gas.fluid() == ModFluids.get("helium_3") && gas.amount() == 2000, "The canister holds " + gas);
        helper.assertTrue(ModComponents.fluid(player.getInventory().getItem(40)).isEmpty() && player.getInventory().countItem(ModItems.get("lead_nugget")) == 8, "Radon leaves " + player.getInventory().items + player.getInventory().offhand);
        helper.succeed();
    }

    /** The normal decay of the running game may take a few mB too. */
    private static void tritium(GameTestHelper helper) {
        helper.setBlock(POS, AllBlocks.FLUID_TANK.get());
        helper.setBlock(POS.east(2), AllBlocks.FLUID_TANK.get());
        helper.setBlock(POS.east(), Blocks.STONE);
        Services.STORAGE.fillTank(helper.getLevel(), helper.absolutePos(POS), ModFluids.get("tritium"), 8000);
        helper.runAfterDelay(5, () -> {
            DecayTicker.storage(helper.getLevel(), helper.getBlockEntity(POS), 480 * 1200);
            helper.assertTrue(Math.abs(contents(helper, POS).amount() - 4000) < 20, "Half must be left, not " + contents(helper, POS));
            helper.assertTrue(contents(helper, POS.east(2)).isEmpty(), "The far tank must stay empty");
            helper.setBlock(POS.west(), AllBlocks.FLUID_TANK.get());
        });
        helper.runAfterDelay(10, () -> {
            DecayTicker.storage(helper.getLevel(), helper.getBlockEntity(POS), FOREVER);
            FluidAmount gas = contents(helper, POS.west());
            helper.assertTrue(gas.fluid() == ModFluids.get("helium_3") && Math.abs(gas.amount() - 4000) < 20, "The second tank holds " + gas);
            helper.assertTrue(contents(helper, POS).isEmpty(), "Tritium is left");
            helper.succeed();
        });
    }

    private static FluidAmount contents(GameTestHelper helper, BlockPos pos) {
        return Services.STORAGE.tankContents(helper.getLevel(), helper.absolutePos(pos));
    }

    private static void radon(GameTestHelper helper) {
        helper.setBlock(POS, AllBlocks.FLUID_TANK.get());
        ChestBlockEntity chest = chest(helper, POS.north());
        Services.STORAGE.fillTank(helper.getLevel(), helper.absolutePos(POS), ModFluids.get("radon"), 4000);
        helper.runAfterDelay(5, () -> {
            DecayTicker.storage(helper.getLevel(), helper.getBlockEntity(POS), FOREVER);
            helper.assertTrue(contents(helper, POS).isEmpty() && count(chest, "lead_nugget") == 16, "The chest has " + count(chest, "lead_nugget") + " lead");
            helper.succeed();
        });
    }

    private static void findsChest(GameTestHelper helper) {
        helper.assertTrue(ModConfig.radioactiveDecay, "Decay must be on by default");
        BlockEntity chest = chest(helper, POS);
        helper.succeedWhen(() -> {
            int found = 0;
            for (int turn = 0; turn < DecayTicker.INTERVAL; turn++) {
                found += DecayTicker.storages(helper.getLevel(), turn).contains(chest) ? 1 : 0;
            }
            helper.assertTrue(found == 1, "The chest had " + found + " turns");
        });
    }
}

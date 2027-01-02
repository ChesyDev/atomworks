package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import java.util.List;

final class WasteTests {
    private static final BlockPos CASK = new BlockPos(4, 2, 4);

    private WasteTests() {
    }

    static void init() {
        ModGameTests.add("waste_cask_seals", 100, WasteTests::seals);
        ModGameTests.add("waste_cask_automation", 200, WasteTests::automation);
    }

    private static float dose(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(CASK);
        return RadiationSources.emitted(helper.getLevel(), pos);
    }

    private static void seals(GameTestHelper helper) {
        helper.setBlock(CASK, NuclearContent.WASTE_CASK.get());
        WasteCaskBlockEntity cask = helper.getBlockEntity(CASK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack waste = ModItems.stack("vitrified_waste").copyWithCount(20);
        ItemStack lead = ModItems.stack("lead_plate").copyWithCount(2);
        helper.assertTrue(!cask.use(lead, player, InteractionHand.MAIN_HAND), "An empty cask must stay open");
        helper.assertTrue(!cask.use(ModItems.stack("nuclear_waste"), player, InteractionHand.MAIN_HAND), "Loose waste must not fit");
        player.setItemInHand(InteractionHand.MAIN_HAND, waste);
        helper.assertTrue(cask.use(waste, player, InteractionHand.MAIN_HAND) && cask.contents().getCount() == WasteCaskBlockEntity.ROOM, "Not filled");
        helper.startSequence()
            .thenExecuteAfter(25, () -> {
                helper.assertTrue(dose(helper) > 0, "An open cask must radiate");
                helper.assertTrue(cask.use(lead, player, InteractionHand.MAIN_HAND) && cask.isSealed() && lead.getCount() == 1, "Not sealed");
            })
            .thenExecuteAfter(65, () -> helper.assertTrue(dose(helper) == 0, "A sealed cask radiates"))
            .thenExecute(() -> {
                BlockPos pos = helper.absolutePos(CASK);
                List<ItemStack> drops = Block.getDrops(helper.getBlockState(CASK), helper.getLevel(), pos, cask, null, new ItemStack(Items.NETHERITE_PICKAXE));
                helper.assertTrue(drops.size() == 1 && WasteCaskItem.contents(drops.get(0)).getCount() == WasteCaskBlockEntity.ROOM, "The waste is gone");
                helper.assertTrue(Radiation.ofStack(drops.get(0)) == 0, "A sealed cask radiates as an item");
                helper.assertTrue(cask.unseal(player) && !cask.isSealed(), "Does not open");
            })
            .thenSucceed();
    }

    private static void automation(GameTestHelper helper) {
        helper.setBlock(CASK, NuclearContent.WASTE_CASK.get());
        helper.setBlock(CASK.above(), Blocks.HOPPER);
        HopperBlockEntity hopper = helper.getBlockEntity(CASK.above());
        hopper.setItem(0, ModItems.stack("spent_fuel_rod").copyWithCount(3));
        WasteCaskBlockEntity cask = helper.getBlockEntity(CASK);
        helper.succeedWhen(() -> helper.assertTrue(cask.contents().getCount() == 3, "Only " + cask.contents().getCount() + " rods arrived"));
    }
}

package com.chesy.atomworks.gametest;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.recipe.HeatRequirement;
import com.chesy.atomworks.recipe.ItemResult;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Ready made tests for machines that extend {@link MachineBlockEntity}. */
public final class MachineTests {
    public static final BlockPos MACHINE = new BlockPos(4, 3, 4);

    private MachineTests() {
    }

    /** Puts the machine next to a creative motor, feeds up to four of its recipes one after the other and expects the results. */
    public static void addRecipeTests(RegistryHandler<? extends Block> block, Direction shaftSide) {
        String name = block.id().getPath();
        for (int i = 0; i < 4; i++) {
            int index = i;
            ModGameTests.add(name + "_recipe_" + i, 1200, helper -> runRecipe(helper, block.get(), shaftSide, index));
        }
    }

    private static void runRecipe(GameTestHelper helper, Block block, Direction shaftSide, int index) {
        helper.setBlock(MACHINE, block.defaultBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING) && shaftSide.getAxis().isHorizontal()
            ? block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, shaftSide.getOpposite()) : block.defaultBlockState());
        motor(helper, MACHINE.relative(shaftSide), shaftSide.getOpposite(), 256);
        if (!(entity(helper, MACHINE) instanceof MachineBlockEntity machine)) {
            helper.fail("No machine block entity", MACHINE);
            return;
        }
        List<MachineRecipe> recipes = machine.recipeType().all(helper.getLevel());
        if (recipes.isEmpty()) {
            helper.fail("No recipes of type " + machine.recipeType().id());
            return;
        }
        MachineRecipe recipe = recipes.get(index * recipes.size() / 4 % recipes.size());
        if (recipe.heat() != HeatRequirement.NONE && shaftSide != Direction.DOWN) {
            burner(helper, MACHINE.below());
        }
        fill(machine, recipe);
        helper.succeedWhen(() -> check(helper, machine, recipe));
    }

    /** Blaze burner with endless blaze cake, a plain one goes out in the first tick. */
    public static void burner(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, AllBlocks.BLAZE_BURNER.get().defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SEETHING));
        CompoundTag tag = new CompoundTag();
        tag.putInt("fuelLevel", 2);
        tag.putInt("burnTimeRemaining", 10000);
        tag.putBoolean("isCreative", true);
        entity(helper, pos).load(tag);
    }

    /** A survival player with a dead connection, enough for effects, items and breaking blocks. It never joins the server. */
    public static ServerPlayer player(GameTestHelper helper) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "test-player");
        ServerPlayer player = new SurvivalPlayer(helper.getLevel(), profile);
        new ServerGamePacketListenerImpl(helper.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        player.setPos(helper.absoluteVec(new Vec3(4.5, 2, 4.5)));
        return player;
    }

    /** The typed version of the method in the helper. */
    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity> T entity(GameTestHelper helper, BlockPos pos) {
        return (T) helper.getBlockEntity(pos);
    }

    /** A player without a connection. */
    public static Player mockPlayer(GameTestHelper helper, GameType mode) {
        return new MockPlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "test-mock-player"), mode);
    }

    private static class SurvivalPlayer extends ServerPlayer {
        SurvivalPlayer(ServerLevel level, GameProfile profile) {
            super(level.getServer(), level, profile);
        }

        @Override
        public boolean isCreative() {
            return false;
        }

        @Override
        public boolean isSpectator() {
            return false;
        }
    }

    private static class MockPlayer extends Player {
        private final GameType mode;

        MockPlayer(ServerLevel level, GameProfile profile, GameType mode) {
            super(level, BlockPos.ZERO, 0, profile);
            this.mode = mode;
            mode.updatePlayerAbilities(getAbilities());
        }

        @Override
        public boolean isSpectator() {
            return mode == GameType.SPECTATOR;
        }

        @Override
        public boolean isCreative() {
            return mode != null && mode.isCreative();
        }
    }

    /** Dropped items of a kind inside the room. */
    public static int itemsOnGround(GameTestHelper helper, Item item) {
        return helper.getEntities(EntityType.ITEM, MACHINE, 12).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    public static void motor(GameTestHelper helper, BlockPos pos, Direction facing, int speed) {
        helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState().setValue(CreativeMotorBlock.FACING, facing));
        helper.runAfterDelay(2, () -> {
            ScrollValueBehaviour scroll = BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(pos), ScrollValueBehaviour.TYPE);
            scroll.setValue(speed);
        });
    }

    public static void fill(MachineBlockEntity machine, MachineRecipe recipe) {
        int slot = 0;
        int[] inputs = machine.inventory().slots(MachineInventory.Role.INPUT);
        for (var item : recipe.items()) {
            machine.inventory().setItem(inputs[slot++], item.displayStacks().get(0).copy());
        }
        int[] catalysts = machine.inventory().slots(MachineInventory.Role.CATALYST);
        recipe.catalyst().ifPresent(item -> machine.inventory().setItem(catalysts[0], item.displayStacks().get(0).copy()));
        int tankIndex = 0;
        List<MachineTank> tanks = machine.tanks().stream().filter(MachineTank::isInput).toList();
        for (var fluid : recipe.fluids()) {
            tanks.get(tankIndex++).set(fluid.options().get(0), fluid.amount());
        }
    }

    private static void check(GameTestHelper helper, MachineBlockEntity machine, MachineRecipe recipe) {
        for (ItemResult result : recipe.results()) {
            if (result.chance() < 1) {
                continue;
            }
            int found = 0;
            for (int slot : machine.inventory().slots(MachineInventory.Role.OUTPUT)) {
                ItemStack stack = machine.inventory().getItem(slot);
                found += stack.is(result.stack().getItem()) ? stack.getCount() : 0;
            }
            helper.assertTrue(found >= result.stack().getCount(), "Missing result " + result.stack());
        }
        for (FluidAmount result : recipe.fluidResults()) {
            helper.assertTrue(machine.tanks().stream().anyMatch(tank -> tank.isOutput() && tank.fluid() == result.fluid() && tank.amount() >= result.amount()),
                "Missing fluid result " + result.fluid());
        }
        helper.assertTrue(recipe.results().stream().anyMatch(result -> result.chance() >= 1) || !recipe.fluidResults().isEmpty() || machine.inventory().slots(MachineInventory.Role.INPUT).length == 0
            || machine.inventory().getItem(0).isEmpty(), "Recipe did not run");
    }
}

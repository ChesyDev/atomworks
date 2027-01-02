package com.chesy.atomworks.content.bomb;

import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The bomb and its blast. Servers can switch it off in the config. */
public final class BombContent {
    public static final RegistryHandler<NuclearBombBlock> BOMB = ModBlocks.register("nuclear_bomb",
        () -> new NuclearBombBlock(ModBlocks.machine().strength(5, 30).lightLevel(state -> state.getValue(NuclearBombBlock.ARMED) ? 6 : 0)),
        block -> new BlockItem(block, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<NuclearBombBlockEntity>> BOMB_ENTITY = ModBlocks.blockEntity("nuclear_bomb", NuclearBombBlockEntity::new, BOMB);

    private BombContent() {
    }

    public static void init() {
        Services.NETWORK.toClient(BlastPayload.TYPE, BlastPayload.CODEC, payload -> BlastEffects.start(payload));
        Detonation.init();
        BombTests.init();
    }
}

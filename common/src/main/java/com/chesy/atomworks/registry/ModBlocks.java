package com.chesy.atomworks.registry;

import com.chesy.atomworks.content.reaction.Alkali;
import com.chesy.atomworks.content.reaction.AlkaliBlock;
import com.chesy.atomworks.Constants;
import com.chesy.atomworks.element.DataFiles;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.element.ElementBlockItem;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.platform.services.IRegistryHelper.BlockEntityFactory;
import com.chesy.atomworks.platform.services.IStorageHelper;
import com.chesy.atomworks.storage.MachineStorage;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Storage blocks and ores, plus the helpers all content packages use to register blocks and block entities. */
public final class ModBlocks {
    /** Ore blocks, they need the cutout layer for their overlay. */
    public static final List<RegistryHandler<Block>> ORES = new ArrayList<>();

    private ModBlocks() {
    }

    static void init() {
        for (Element element : Element.ALL) {
            if (element.hasBlock) {
                String id = (element.kind == Element.Kind.CRYSTAL ? element.crystalId() : element.id) + "_block";
                int light = element.radioactivity > 0 ? 4 : 0;
                RegistryHandler<Block> block = Services.REGISTRY.register(Registries.BLOCK, id, () -> storage(element, metal().lightLevel(state -> light)));
                Tab.ELEMENTS.add(Services.REGISTRY.register(Registries.ITEM, id, () -> new ElementBlockItem(element, block.get(), new Item.Properties())));
            }
        }
        for (JsonElement entry : DataFiles.array("alloys")) {
            JsonObject alloy = entry.getAsJsonObject();
            if (alloy.get("block").getAsBoolean()) {
                register(alloy.get("id").getAsString() + "_block", () -> new Block(metal()), Tab.MATERIALS);
            }
        }
        for (JsonElement entry : DataFiles.array("minerals")) {
            JsonObject mineral = entry.getAsJsonObject();
            String id = mineral.get("id").getAsString();
            if (!mineral.get("ore").getAsBoolean()) {
                continue;
            }
            switch (mineral.get("host").getAsString()) {
                case "overworld" -> {
                    ore(id + "_ore", Blocks.IRON_ORE);
                    ore("deepslate_" + id + "_ore", Blocks.DEEPSLATE_IRON_ORE);
                }
                case "nether" -> ore("nether_" + id.replace("native_", "") + "_ore", Blocks.NETHER_GOLD_ORE);
                default -> ore("end_" + id + "_ore", Blocks.END_STONE);
            }
        }
    }

    private static Block storage(Element element, BlockBehaviour.Properties properties) {
        Alkali metal = Alkali.of(element);
        return metal == null ? new Block(properties) : new AlkaliBlock(metal, properties);
    }

    private static void ore(String id, Block like) {
        ORES.add(register(id, () -> new DropExperienceBlock(id.contains("sulfur") ? UniformInt.of(1, 3) : ConstantInt.of(0),
            BlockBehaviour.Properties.ofFullCopy(like).requiresCorrectToolForDrops().strength(3, 3)), Tab.MATERIALS));
    }

    public static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4, 6).requiresCorrectToolForDrops().sound(SoundType.METAL);
    }

    /** Default properties for machines: metal, not a full cube for light and culling. */
    public static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3, 6).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).noOcclusion();
    }

    public static <T extends Block> RegistryHandler<T> register(String id, Supplier<? extends T> block, Tab tab) {
        return register(id, block, b -> new BlockItem(b, new Item.Properties()), tab);
    }

    @SuppressWarnings("unchecked")
    public static <T extends Block> RegistryHandler<T> register(String id, Supplier<? extends T> block, Function<T, ? extends Item> item, Tab tab) {
        RegistryHandler<T> handler = Services.REGISTRY.register(Registries.BLOCK, id, (Supplier<T>) block);
        tab.add(Services.REGISTRY.<Item, Item>register(Registries.ITEM, id, () -> item.apply(handler.get())));
        return handler;
    }

    @SafeVarargs
    public static <T extends BlockEntity> RegistryHandler<BlockEntityType<T>> blockEntity(String id, BlockEntityFactory<T> factory, Supplier<? extends Block>... blocks) {
        return Services.REGISTRY.register(Registries.BLOCK_ENTITY_TYPE, id, () -> {
            Block[] resolved = new Block[blocks.length];
            for (int i = 0; i < blocks.length; i++) {
                resolved[i] = blocks[i].get();
            }
            return Services.REGISTRY.createBlockEntityType(factory, resolved);
        });
    }

    /** Block entity whose slots and tanks are open to automation, see {@link IStorageHelper}. */
    @SafeVarargs
    public static <T extends BlockEntity & MachineStorage> RegistryHandler<BlockEntityType<T>> storageBlockEntity(String id, BlockEntityFactory<T> factory, Supplier<? extends Block>... blocks) {
        RegistryHandler<BlockEntityType<T>> type = blockEntity(id, factory, blocks);
        Services.STORAGE.registerBlockEntity(type);
        return type;
    }

    public static Block get(String id) {
        return BuiltInRegistries.BLOCK.get(Constants.id(id));
    }
}

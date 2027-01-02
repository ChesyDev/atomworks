package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.compat.Ships;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.registry.ModComponents;
import com.chesy.atomworks.platform.Services;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/** Knows what radiates and adds up what reaches a player. */
final class RadiationSources {
    static final double RANGE = 14;
    private static final int BLOCK_RANGE = 5;
    private static final int DROP_RANGE = 4;
    private static final int EMITTER_LIFETIME = 40;
    private static final int CONTAINER_INTERVAL = 60;
    private static final float SHIELD = 0.2f;
    /** Dose of one ingot by the radioactivity of its element. */
    private static final float[] INGOT = {0, 0.01f, 0.04f, 0.15f, 0.6f};
    private static final Map<String, Float> COMPOUNDS = Map.ofEntries(
        Map.entry("hot_spent_fuel_rod", 4f), Map.entry("spent_fuel_rod", 2f), Map.entry("nuclear_waste", 2f), Map.entry("vitrified_waste", 1f),
        Map.entry("pitchblende", 0.005f), Map.entry("yellowcake", 0.01f), Map.entry("enriched_uranium", 0.03f), Map.entry("depleted_uranium", 0.005f),
        Map.entry("uranium_fuel_rod", 0.05f), Map.entry("mox_fuel_rod", 0.4f), Map.entry("thorium_fuel_rod", 0.04f));
    private static final TagKey<Item> NUGGETS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "nuggets"));
    private static final TagKey<Item> STORAGE_BLOCKS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "storage_blocks"));

    private static final Map<Item, Float> ITEMS = new ConcurrentHashMap<>();
    private static final Map<Block, Float> BLOCKS = new ConcurrentHashMap<>();
    private static final Map<Level, Map<BlockPos, Emitter>> EMITTERS = new WeakHashMap<>();

    private record Emitter(float strength, long time) {
    }

    /** Opening every slot of a big storage room each second would be slow. */
    private record Measured(float strength, long time) {
    }

    private static final Map<BlockEntity, Measured> CONTAINERS = new WeakHashMap<>();

    private RadiationSources() {
    }

    static void clear() {
        ITEMS.clear();
        BLOCKS.clear();
        EMITTERS.clear();
        CONTAINERS.clear();
    }

    static void emit(ServerLevel level, BlockPos pos, float strength) {
        EMITTERS.computeIfAbsent(level, key -> new HashMap<>()).put(pos.immutable(), new Emitter(strength, level.getGameTime()));
    }

    /** For tests. */
    static float emitted(ServerLevel level, BlockPos pos) {
        Emitter emitter = EMITTERS.getOrDefault(level, Map.of()).get(pos);
        return emitter == null || emitter.time < level.getGameTime() - EMITTER_LIFETIME ? 0 : emitter.strength;
    }

    /** A thick stack shields itself, so the dose grows slower than the count. Boxes and bundles do not stop anything. */
    static float ofStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        float dose = ITEMS.computeIfAbsent(stack.getItem(), item -> ofItem(new ItemStack(item)));
        if (dose > 0 && stack.getCount() > 1) {
            dose *= (float) Math.pow(stack.getCount(), 0.75);
        }
        FluidAmount fluid = ModComponents.fluid(stack);
        if (!fluid.isEmpty()) {
            dose += ofFluid(fluid);
        }
        for (ItemStack inner : stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems()) {
            dose += ofStack(inner);
        }
        for (ItemStack inner : stack.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).items()) {
            dose += ofStack(inner);
        }
        return dose;
    }

    private static float ofItem(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id.getNamespace().equals(Constants.MOD_ID) && COMPOUNDS.containsKey(id.getPath())) {
            return COMPOUNDS.get(id.getPath());
        }
        Element element = Element.of(stack);
        if (element == null || element.kind == Element.Kind.TRAPPED) {
            return 0;
        }
        float size = stack.getItem() instanceof BlockItem || stack.is(STORAGE_BLOCKS) ? 9 : stack.is(NUGGETS) ? 1 / 9f : 1;
        return INGOT[element.radioactivity] * size;
    }

    private static float ofFluid(FluidAmount contents) {
        FluidDefinition definition = ChemicalFluid.definitionOf(contents.fluid());
        if (definition == null || !definition.radioactive()) {
            return 0;
        }
        float bucket = definition.id().equals("spent_fuel_slurry") ? 2 : definition.element() != null ? 2 * INGOT[definition.element().radioactivity] : 0.15f;
        return bucket * contents.amount() / 1000;
    }

    private static float ofBlock(BlockState state) {
        return BLOCKS.computeIfAbsent(state.getBlock(), block -> block.asItem() instanceof BlockItem item ? ofItem(new ItemStack(item)) : 0);
    }

    /** Everything that reaches the player at this moment, without armour. */
    static float measure(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 body = player.position().add(0, player.getBbHeight() / 2, 0);
        float dose = carried(player.getInventory());
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(DROP_RANGE))) {
            dose += ofStack(drop.getItem()) * falloff(drop.position().distanceToSqr(body));
        }
        for (Vec3 place : Ships.instance.around(level, body, BLOCK_RANGE + 1)) {
            BlockPos center = BlockPos.containing(place);
            dose += blocks(level, center, body);
            dose += containers(level, center, body);
        }
        dose += emitters(level, body);
        return dose + RadiationData.of(level).strengthAt(level, body);
    }

    private static float carried(Inventory inventory) {
        float dose = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            dose += ofStack(inventory.getItem(slot));
        }
        return dose;
    }

    /** Placed blocks. Chunk sections know which blocks they hold, so almost all of them are skipped right away. */
    private static float blocks(ServerLevel level, BlockPos center, Vec3 body) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        float dose = 0;
        for (int chunkX = SectionPos.blockToSectionCoord(center.getX() - BLOCK_RANGE); chunkX <= SectionPos.blockToSectionCoord(center.getX() + BLOCK_RANGE); chunkX++) {
            for (int chunkZ = SectionPos.blockToSectionCoord(center.getZ() - BLOCK_RANGE); chunkZ <= SectionPos.blockToSectionCoord(center.getZ() + BLOCK_RANGE); chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                for (int sectionY = SectionPos.blockToSectionCoord(center.getY() - BLOCK_RANGE); sectionY <= SectionPos.blockToSectionCoord(center.getY() + BLOCK_RANGE); sectionY++) {
                    int index = level.getSectionIndexFromSectionY(sectionY);
                    if (index < 0 || index >= chunk.getSectionsCount()) {
                        continue;
                    }
                    LevelChunkSection section = chunk.getSection(index);
                    if (section.hasOnlyAir() || !section.maybeHas(state -> ofBlock(state) > 0)) {
                        continue;
                    }
                    int baseX = SectionPos.sectionToBlockCoord(chunkX), baseY = SectionPos.sectionToBlockCoord(sectionY), baseZ = SectionPos.sectionToBlockCoord(chunkZ);
                    for (int y = Math.max(baseY, center.getY() - BLOCK_RANGE); y <= Math.min(baseY + 15, center.getY() + BLOCK_RANGE); y++) {
                        for (int x = Math.max(baseX, center.getX() - BLOCK_RANGE); x <= Math.min(baseX + 15, center.getX() + BLOCK_RANGE); x++) {
                            for (int z = Math.max(baseZ, center.getZ() - BLOCK_RANGE); z <= Math.min(baseZ + 15, center.getZ() + BLOCK_RANGE); z++) {
                                float strength = ofBlock(section.getBlockState(x & 15, y & 15, z & 15));
                                if (strength > 0) {
                                    dose += reaching(level, pos.set(x, y, z), strength, body);
                                }
                            }
                        }
                    }
                }
            }
        }
        return dose;
    }

    /** Chests, barrels, hoppers and vaults do not stop radiation. */
    private static float containers(ServerLevel level, BlockPos center, Vec3 body) {
        float dose = 0;
        for (int chunkX = SectionPos.blockToSectionCoord(center.getX() - BLOCK_RANGE); chunkX <= SectionPos.blockToSectionCoord(center.getX() + BLOCK_RANGE); chunkX++) {
            for (int chunkZ = SectionPos.blockToSectionCoord(center.getZ() - BLOCK_RANGE); chunkZ <= SectionPos.blockToSectionCoord(center.getZ() + BLOCK_RANGE); chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    BlockPos pos = entity.getBlockPos();
                    if (Math.abs(pos.getX() - center.getX()) <= BLOCK_RANGE && Math.abs(pos.getY() - center.getY()) <= BLOCK_RANGE && Math.abs(pos.getZ() - center.getZ()) <= BLOCK_RANGE) {
                        float strength = ofContainer(entity, level.getGameTime());
                        if (strength > 0) {
                            dose += reaching(level, pos, strength, body);
                        }
                    }
                }
            }
        }
        return dose;
    }

    private static float ofContainer(BlockEntity entity, long time) {
        Measured before = CONTAINERS.get(entity);
        if (before != null && time - before.time < CONTAINER_INTERVAL) {
            return before.strength;
        }
        float strength = contents(entity);
        CONTAINERS.put(entity, new Measured(strength, time));
        return strength;
    }

    /** Looking into an unopened treasure chest would roll its loot, so those are left alone. */
    static boolean isUnopened(BlockEntity entity) {
        return entity instanceof RandomizableContainerBlockEntity random && random.getLootTable() != null;
    }

    static float contents(BlockEntity entity) {
        if (isUnopened(entity)) {
            return 0;
        }
        float dose = 0;
        if (entity instanceof Container container) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                dose += ofStack(container.getItem(slot));
            }
        } else if (entity instanceof ItemVaultBlockEntity vault) {
            for (ItemStack stack : Services.STORAGE.vaultItems(vault)) {
                dose += ofStack(stack);
            }
        }
        return dose;
    }

    private static float emitters(ServerLevel level, Vec3 body) {
        Map<BlockPos, Emitter> emitters = EMITTERS.get(level);
        if (emitters == null) {
            return 0;
        }
        float dose = 0;
        long oldest = level.getGameTime() - EMITTER_LIFETIME;
        for (Iterator<Map.Entry<BlockPos, Emitter>> iterator = emitters.entrySet().iterator(); iterator.hasNext(); ) {
            Map.Entry<BlockPos, Emitter> entry = iterator.next();
            if (entry.getValue().time < oldest) {
                iterator.remove();
            } else {
                dose += reaching(level, entry.getKey(), entry.getValue().strength, body);
            }
        }
        return dose;
    }

    /** Share of a source that arrives at a point, after distance and lead. */
    static float reaching(Level level, BlockPos source, float strength, Vec3 body) {
        Vec3 target = Ships.instance.toShip(level, source, body);
        double distance = target.distanceToSqr(source.getX() + 0.5, source.getY() + 0.5, source.getZ() + 0.5);
        float dose = strength * falloff(distance);
        return distance > RANGE * RANGE || dose < 0.001f ? 0 : dose * shielding(level, source, target);
    }

    private static float falloff(double distanceSquared) {
        return 1 / (1 + (float) distanceSquared / 4);
    }

    private static float shielding(Level level, BlockPos source, Vec3 target) {
        int[] layers = {0};
        BlockGetter.traverseBlocks(Vec3.atCenterOf(source), target, layers, (count, pos) -> {
            if (!pos.equals(source) && level.getBlockState(pos).is(Radiation.SHIELDING)) {
                count[0]++;
            }
            return null;
        }, count -> null);
        return layers[0] == 0 ? 1 : (float) Math.pow(SHIELD, Mth.clamp(layers[0], 0, 4));
    }
}

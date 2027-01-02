package com.chesy.atomworks.content.bomb;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.compat.Ships;
import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.content.nuclear.Radiation;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The blast. Living things are hit at once, the blocks go column by column from the middle to the outside. Every tick only takes a short
 * time, so the server keeps running even with the largest radius.
 */
public final class Detonation {
    /** How far the blast hurts, as a multiple of the radius. */
    static final float DAMAGE_RANGE = 2.5f;
    private static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Constants.id("nuclear_bomb"));
    private static final float SCORCHED = 1.7f;
    private static final float DEPTH = 0.55f;
    /** Obsidian and everything that is at least as hard stays. */
    private static final float TOO_HARD = 1200;
    private static final long BUDGET_NANOS = 15_000_000;
    private static final int MAX_COLUMNS = 600;
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final int CONTAMINATION_TICKS = 72000;
    private static final double SEEN_DISTANCE = 768;

    /** Keeps the area loaded until the crater is done. */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("atomworks_blast", Comparator.comparingLong(ChunkPos::toLong), 600);
    private static final int PATIENCE = 400;

    private static final List<Detonation> RUNNING = new ArrayList<>();

    private record Column(int x, int z, float distance) {
    }

    private final ServerLevel level;
    private final BlockPos center;
    private final int radius;
    private final List<Column> columns = new ArrayList<>();
    private final float[] bumps = new float[3];
    private int next;
    private int waited;

    private Detonation(ServerLevel level, BlockPos center, int radius) {
        this.level = level;
        this.center = center;
        this.radius = radius;
        for (int i = 0; i < bumps.length; i++) {
            bumps[i] = level.random.nextFloat() * Mth.TWO_PI;
        }
        int outer = Mth.ceil(radius * SCORCHED);
        for (int x = -outer; x <= outer; x++) {
            for (int z = -outer; z <= outer; z++) {
                float distance = Mth.sqrt(x * x + z * z);
                if (distance <= outer) {
                    columns.add(new Column(x, z, distance));
                }
            }
        }
        columns.sort(Comparator.comparingDouble(Column::distance));
        ChunkPos chunk = new ChunkPos(center);
        level.getChunkSource().addRegionTicket(TICKET, chunk, outer / 16 + 2, chunk);
    }

    static void init() {
        CommonEvents.SERVER_TICK.add(server -> RUNNING.removeIf(Detonation::work));
        CommonEvents.SERVER_STOPPED.add(server -> RUNNING.clear());
    }

    static void start(ServerLevel level, BlockPos bomb, int radius) {
        BlockPos center = Ships.instance.toWorld(level, bomb);
        boolean destroy = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        level.removeBlock(bomb, false);
        Vec3 middle = Vec3.atCenterOf(center);
        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE));
        hit(level, middle, radius, source);
        // A normal explosion in the middle, so that ships and contraptions of other mods react too.
        level.explode(null, source, null, middle, Math.min(8, radius / 5f), false, destroy ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        contaminate(level, center, radius);
        for (ServerPlayer player : level.players()) {
            if (player.position().closerThan(middle, SEEN_DISTANCE)) {
                Services.NETWORK.sendToPlayer(player, new BlastPayload(center, radius));
            }
        }
        if (destroy) {
            RUNNING.add(new Detonation(level, center, radius));
        }
    }

    static boolean isRunning() {
        return !RUNNING.isEmpty();
    }

    private static void hit(ServerLevel level, Vec3 center, int radius, DamageSource source) {
        double range = radius * DAMAGE_RANGE;
        for (Entity entity : level.getEntities(null, AABB.ofSize(center, 2 * range, 2 * range, 2 * range))) {
            Vec3 way = Ships.instance.toWorld(level, entity.getBoundingBox().getCenter()).subtract(center);
            double distance = way.length();
            if (distance > range || entity.ignoreExplosion(null) && !(entity instanceof Player)) {
                continue;
            }
            if (!(entity instanceof LivingEntity)) {
                if (distance < radius * 0.8) {
                    entity.discard();
                }
                continue;
            }
            float seen = 0.25f + 0.75f * Explosion.getSeenPercent(center, entity);
            float near = (float) (1 - distance / range);
            if (distance < radius) {
                entity.hurt(source, 1000);
            } else {
                entity.hurt(source, 70 * near * near * seen + 2);
                if (seen > 0.3f) {
                    entity.igniteForSeconds(10 * near * seen);
                }
            }
            Vec3 push = way.normalize().scale(3.5 * near * seen).add(0, 0.5 * near, 0);
            entity.setDeltaMovement(entity.getDeltaMovement().add(push));
            entity.hurtMarked = true;
        }
    }

    private static void contaminate(ServerLevel level, BlockPos center, int radius) {
        RandomSource random = level.random;
        int depth = Math.round(radius * DEPTH);
        Radiation.contaminate(level, center.below(depth - 1), 15, CONTAMINATION_TICKS);
        int spots = Mth.clamp(radius, 6, 60);
        for (int i = 0; i < spots; i++) {
            float angle = i * 2.4f + random.nextFloat() * 0.4f;
            float distance = Mth.sqrt((i + 0.5f) / spots) * radius * 1.5f;
            int x = center.getX() + Math.round(Mth.cos(angle) * distance);
            int z = center.getZ() + Math.round(Mth.sin(angle) * distance);
            if (!level.hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
                continue;
            }
            int y = distance < radius ? center.getY() - Math.round(Mth.sqrt(radius * radius - distance * distance) * DEPTH) + 1 : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            Radiation.contaminate(level, new BlockPos(x, y, z), 9 * (1 - distance / radius / 2) + 1, CONTAMINATION_TICKS / 2 + random.nextInt(CONTAMINATION_TICKS / 2));
        }
    }

    /** True when everything is done. */
    private boolean work() {
        long end = System.nanoTime() + BUDGET_NANOS;
        for (int i = 0; i < MAX_COLUMNS && next < columns.size() && System.nanoTime() < end; i++) {
            Column column = columns.get(next);
            int x = center.getX() + column.x;
            int z = center.getZ() + column.z;
            LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
            if (chunk == null && waited < PATIENCE) {
                waited++;
                return false;
            }
            next++;
            if (chunk == null) {
                continue;
            }
            float edge = edge(column);
            if (column.distance < edge) {
                dig(chunk, x, z, Mth.sqrt(edge * edge - column.distance * column.distance), column.distance > edge - 1.5f);
            } else {
                scorch(chunk, x, z, (column.distance - edge) / (radius * SCORCHED - edge));
            }
        }
        return next >= columns.size();
    }

    /** The edge is not a perfect circle. */
    private float edge(Column column) {
        float angle = (float) Mth.atan2(column.z, column.x);
        return radius * (1 + 0.05f * Mth.sin(3 * angle + bumps[0]) + 0.03f * Mth.sin(7 * angle + bumps[1]) + 0.02f * Mth.sin(13 * angle + bumps[2])) + level.random.nextFloat() * 0.8f - 0.8f;
    }

    private void dig(LevelChunk chunk, int x, int z, float height, boolean rim) {
        int top = Math.min(center.getY() + Mth.ceil(height), chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15));
        int bottom = Math.max(level.getMinBuildHeight(), center.getY() - Math.round(height * DEPTH));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top, z);
        for (int y = top; y >= bottom; y--) {
            BlockState state = chunk.getBlockState(pos.setY(y));
            if (!state.isAir() && canBreak(state, pos)) {
                remove(pos, state);
            }
        }
        pos.setY(bottom - 1);
        BlockState floor = chunk.getBlockState(pos);
        BlockState burnt = melted(floor);
        if (burnt != floor && canBreak(floor, pos)) {
            level.setBlock(pos, burnt, SILENT);
        }
        for (int y = bottom - 1; rim && y <= top; y++) {
            for (BlockPos side : new BlockPos[]{new BlockPos(x + 1, y, z), new BlockPos(x - 1, y, z), new BlockPos(x, y, z + 1), new BlockPos(x, y, z - 1)}) {
                FluidState fluid = level.isLoaded(side) ? level.getFluidState(side) : Blocks.AIR.defaultBlockState().getFluidState();
                if (!fluid.isEmpty()) {
                    level.scheduleTick(side, fluid.getType(), 5);
                }
            }
        }
        if (!rim && level.random.nextInt(60) == 0 && level.isEmptyBlock(pos.above())) {
            light(pos.above());
        }
    }

    private boolean canBreak(BlockState state, BlockPos pos) {
        return state.getDestroySpeed(level, pos) >= 0 && state.getBlock().getExplosionResistance() < TOO_HARD || !state.getFluidState().isEmpty() && state.canBeReplaced();
    }

    /** Without its block entity a container can not drop what is inside. */
    private void remove(BlockPos pos, BlockState state) {
        if (state.hasBlockEntity()) {
            level.removeBlockEntity(pos);
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT);
    }

    private BlockState melted(BlockState floor) {
        RandomSource random = level.random;
        if (floor.is(BlockTags.SAND)) {
            return random.nextInt(4) == 0 ? floor : Blocks.GREEN_STAINED_GLASS.defaultBlockState();
        }
        if (!floor.is(BlockTags.BASE_STONE_OVERWORLD) && !floor.is(BlockTags.DIRT) && !floor.is(BlockTags.BASE_STONE_NETHER)) {
            return floor;
        }
        int roll = random.nextInt(20);
        return roll == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : roll < 8 ? Blocks.BLACKSTONE.defaultBlockState() : roll < 13 ? Blocks.SMOOTH_BASALT.defaultBlockState()
            : roll < 16 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : floor.is(BlockTags.DIRT) ? Blocks.COARSE_DIRT.defaultBlockState() : floor;
    }

    /** Takes leaves, plants and glass away and burns the ground. Gets weaker to the outside. */
    private void scorch(LevelChunk chunk, int x, int z, float far) {
        RandomSource random = level.random;
        if (random.nextFloat() < far * far) {
            return;
        }
        int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
        if (Math.abs(top - center.getY()) > radius * 1.5f) {
            return;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top, z);
        for (int i = 0; i < 24; i++) {
            BlockState state = chunk.getBlockState(pos);
            boolean weak = state.is(BlockTags.LEAVES) || state.is(BlockTags.IMPERMEABLE) || state.canBeReplaced() && state.getFluidState().isEmpty() || state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS);
            if (!state.isAir()) {
                if (weak) {
                    remove(pos, state);
                } else if (!state.is(BlockTags.LOGS)) {
                    break;
                }
            }
            pos.move(0, -1, 0);
        }
        BlockState ground = chunk.getBlockState(pos);
        if (ground.is(BlockTags.DIRT) && random.nextFloat() > far) {
            level.setBlock(pos, (random.nextInt(4) == 0 ? Blocks.GRAVEL : Blocks.COARSE_DIRT).defaultBlockState(), SILENT);
        }
        if (random.nextFloat() < 0.07f * (1 - far) && level.isEmptyBlock(pos.above())) {
            light(pos.above());
        }
    }

    private void light(BlockPos pos) {
        BlockState fire = BaseFireBlock.getState(level, pos);
        if (ModConfig.explosionsBreakBlocks && fire.canSurvive(level, pos)) {
            level.setBlock(pos, fire, Block.UPDATE_ALL);
        }
    }
}

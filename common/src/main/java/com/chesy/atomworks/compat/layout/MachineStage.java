package com.chesy.atomworks.compat.layout;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.content.accelerator.BeamEnergy;
import com.chesy.atomworks.content.accelerator.BeamRing;
import com.chesy.atomworks.content.chemistry.ElectrolyzerBlockEntity;
import com.chesy.atomworks.content.fusion.FusionPattern;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.fluid.FluidRequirement;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.recipe.CountedIngredient;
import com.chesy.atomworks.recipe.HeatRequirement;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModItems;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.gui.CustomLightingSettings;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.gui.ILightingSettings;
import net.createmod.catnip.gui.UIRenderHelper;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Tiny world with the machine of one recipe. The real block entity runs in it and draws itself with its own renderer, so the recipe
 * viewers show it at work with the right contents. It stands far away from the player and has no particles and sounds.
 */
final class MachineStage extends SchematicLevel {
    private static final BlockPos ORIGIN = new BlockPos(20_000_000, 64, 20_000_000);
    private static final ILightingSettings LIGHT = CustomLightingSettings.builder().firstLightRotation(12.5F, -45).secondLightRotation(-20, -50).build();
    private static final int DISTANCE = 100;
    private static final int NORMAL_SPEED = 64;
    private static final int SHORTEST_RUN = 40;
    private static final int LONGEST_RUN = 100;
    private static final int BEAM_RUN = 70;
    private static final int COLLISION_EVENT = 1;
    private static final int CATCH_UP = 5;
    private static final int RING_WIDTH = 5;
    private static final int RING_DEPTH = 4;

    private final MachineRecipe recipe;
    private final Level world;
    private final Map<BlockPos, BlockState> statics = new LinkedHashMap<>();
    /** The block entity that shows the progress. */
    @Nullable
    private MachineBlockEntity machine;
    private int lastTick = AnimationTickHolder.getTicks();
    private int age;
    private boolean broken;

    MachineStage(MachineRecipe recipe, Level world) {
        super(world);
        this.recipe = recipe;
        this.world = world;
        renderMode = true;
        try {
            build();
        } catch (RuntimeException e) {
            fail(e);
        }
    }

    boolean belongsTo(@Nullable Level level) {
        return world == level;
    }

    private void fail(RuntimeException e) {
        broken = true;
        Constants.LOG.warn("Could not run the {} machine for a recipe viewer", recipe.kind().id(), e);
    }

    private void build() {
        switch (recipe.kind()) {
            case DISTILLATION -> buildColumn();
            case LASER_ETCHING -> buildEtcher();
            case FISSION, IRRADIATION -> buildCore();
            case FUEL_COOLING -> buildRack();
            case BREEDING -> buildBlanket();
            case COLLISION -> buildRing();
            case FUSION -> buildReactor();
            default -> buildMachine();
        }
    }

    private BlockState machineState() {
        Block block = Block.byItem(MachineCategories.machine(recipe.kind()).getItem());
        return with(with(block.defaultBlockState(), "facing", "south"), "lit", "true");
    }

    private void buildMachine() {
        BlockPos pos = ORIGIN;
        if (recipe.heat() != HeatRequirement.NONE) {
            place(pos, with(block("create:blaze_burner"), "blaze", recipe.heat() == HeatRequirement.SUPERHEATED ? "seething" : "kindled"));
            pos = pos.above();
        }
        BlockState state = with(machineState(), "heat", "3");
        BlockEntity entity = place(pos, state);
        BlockState upper = with(state, "half", "upper");
        if (upper != state) {
            place(pos.above(), upper);
        }
        if (entity instanceof MachineBlockEntity found) {
            start(found);
        }
    }

    private void buildColumn() {
        if (place(ORIGIN, machineState()) instanceof MachineBlockEntity base) {
            start(base);
        }
        List<FluidAmount> products = recipe.fluidResults();
        for (int i = 0; i < products.size(); i++) {
            BlockState tray = with(with(block("atomworks:distillation_tray"), "level", String.valueOf(i + 1)), "cap", String.valueOf(i == products.size() - 1));
            if (place(ORIGIN.above(i + 1), tray) instanceof MachineStorage storage) {
                storage.getTanks(null).forEach(fill(products.get(i).fluid(), 0.6F));
            }
        }
    }

    /** The etcher hangs two blocks above the item like a press. */
    private void buildEtcher() {
        if (place(ORIGIN, block("create:depot")) instanceof DepotBlockEntity depot && !recipe.items().isEmpty()) {
            depot.setHeldItem(first(recipe.items().get(0)));
        }
        if (place(ORIGIN.above(2), machineState()) instanceof MachineBlockEntity etcher) {
            start(etcher);
        }
    }

    private void buildCore() {
        BlockEntity core = place(ORIGIN, with(machineState(), "glow", "3"));
        if (core instanceof MachineStorage storage && storage.getItems(null) instanceof MachineInventory slots && !recipe.items().isEmpty()) {
            boolean fuel = recipe.kind() == MachineRecipeType.FISSION;
            slots.setItem(0, fuel ? first(recipe.items().get(0)).copyWithCount(4) : new ItemStack(ModItems.get("uranium_fuel_rod"), 4));
            if (!fuel) {
                slots.setItem(1, first(recipe.items().get(0)));
            }
        }
        change(core, tag -> {
            tag.putFloat("Flux", 1);
            tag.putFloat("Temperature", 400);
        });
    }

    private void buildRack() {
        if (place(ORIGIN, with(machineState(), "waterlogged", "false")) instanceof MachineStorage rack && rack.getItems(null) instanceof MachineInventory slots && !recipe.items().isEmpty()) {
            slots.setItem(0, first(recipe.items().get(0)).copyWithCount(4));
        }
    }

    private void buildBlanket() {
        BlockEntity blanket = place(ORIGIN, machineState());
        if (blanket instanceof MachineStorage storage && storage.getItems(null) instanceof MachineInventory slots && !recipe.items().isEmpty()) {
            slots.setItem(0, first(recipe.items().get(0)));
        }
        change(blanket, tag -> tag.putFloat("Flux", 1));
    }

    /** A small ring with everything it needs, the injector is on the left and the chamber on the right of the front side. */
    private void buildRing() {
        for (int x = 0; x < RING_WIDTH; x++) {
            for (int z = 0; z < RING_DEPTH; z++) {
                boolean side = x == 0 || x == RING_WIDTH - 1;
                boolean front = z == RING_DEPTH - 1;
                if (!side && !front && z != 0) {
                    continue;
                }
                BlockState state = with(with(block("atomworks:superconducting_magnet"), "axis", side ? "z" : "x"), "cold", "true");
                if (side && (front || z == 0)) {
                    state = with(block("atomworks:beam_pipe"), "shape", (front ? "north" : "south") + "_" + (x == 0 ? "east" : "west"));
                } else if (front && x == 1) {
                    state = with(with(block("atomworks:ion_injector"), "facing", "south"), "lit", "true");
                } else if (front && x == RING_WIDTH - 2) {
                    state = with(with(block("atomworks:collision_chamber"), "axis", "x"), "lit", "true");
                }
                BlockEntity entity = place(ORIGIN.offset(x - RING_WIDTH / 2, 0, z - RING_DEPTH / 2), state);
                if (entity instanceof MachineBlockEntity injector) {
                    machine = injector;
                } else if (entity instanceof MachineStorage storage) {
                    storage.getTanks(null).forEach(fill(ModFluids.get("liquid_helium"), 0.8F));
                    if (storage.getItems(null) instanceof MachineInventory slots && !recipe.items().isEmpty()) {
                        slots.setItem(0, first(recipe.items().get(0)));
                    }
                }
            }
        }
        accelerate();
    }

    private void accelerate() {
        BeamRing ring = BeamRing.scan(this, machine.getBlockPos());
        change(machine, tag -> {
            tag.putFloat("Speed", BeamEnergy.FULL_SPEED);
            tag.putBoolean("Running", true);
            tag.put("Ring", ring.save());
            tag.putFloat("Energy", 0);
            tag.putInt("Needed", Math.round(BeamEnergy.strongest(BeamEnergy.FULL_SPEED, ring.length(), ring.coldMagnets())));
            tag.putInt("Ramp", BEAM_RUN);
        });
    }

    private void buildReactor() {
        FusionPattern.blocks(Direction.SOUTH, true).forEach((offset, state) -> {
            BlockEntity entity = place(ORIGIN.offset(offset), with(state, "glow", "3"));
            if (entity instanceof MachineBlockEntity controller) {
                start(controller);
                change(controller, tag -> {
                    tag.putString("Phase", "BURNING");
                    tag.putFloat("Heat", 1);
                });
            }
        });
    }

    @Nullable
    private BlockEntity place(BlockPos pos, BlockState state) {
        setBlock(pos, state, 0);
        statics.put(pos, state);
        BlockEntity entity = getBlockEntity(pos);
        if (entity instanceof SmartBlockEntity smart) {
            smart.markVirtual();
        }
        return entity;
    }

    /** Fills slots and tanks with the recipe and lets the machine run. */
    private void start(MachineBlockEntity entity) {
        machine = entity;
        MachineInventory slots = entity.inventory();
        put(slots, MachineInventory.Role.INPUT, recipe.items().stream().map(MachineStage::first).toList());
        put(slots, MachineInventory.Role.CATALYST, recipe.catalyst().stream().map(MachineStage::first).toList());
        int next = 0;
        for (FluidRequirement fluid : recipe.fluids()) {
            while (next < entity.tanks().size() && !entity.tanks().get(next).isInput()) {
                next++;
            }
            if (next < entity.tanks().size() && !fluid.options().isEmpty()) {
                fill(fluid.options().get(0), 0.7F).accept(entity.tanks().get(next++));
            }
        }
        List<MachineTank> outputs = entity.tanks().stream().filter(MachineTank::isOutput).toList();
        for (int i = 0; i < recipe.fluidResults().size(); i++) {
            int tank = recipe.kind() == MachineRecipeType.ELECTROLYSIS ? ElectrolyzerBlockEntity.portOf(recipe, i).ordinal() : i;
            if (tank < outputs.size()) {
                fill(recipe.fluidResults().get(i).fluid(), 0.45F).accept(outputs.get(tank));
            }
        }
        restart();
    }

    private void restart() {
        int speed = recipe.speed() > 0 ? recipe.speed() : Math.max(NORMAL_SPEED, recipe.minSpeed());
        change(machine, tag -> {
            tag.putFloat("Speed", speed);
            tag.putBoolean("Running", true);
            tag.putFloat("Progress", 0);
            tag.putInt("Duration", Mth.clamp(recipe.duration(), SHORTEST_RUN, LONGEST_RUN) * (isGenerator() ? 1 : speed / NORMAL_SPEED));
        });
    }

    private boolean isGenerator() {
        return recipe.kind() == MachineRecipeType.TURBINE_FUEL || recipe.kind() == MachineRecipeType.DECAY || recipe.kind() == MachineRecipeType.FUSION;
    }

    private static void put(MachineInventory slots, MachineInventory.Role role, List<ItemStack> stacks) {
        int[] places = slots.slots(role);
        for (int i = 0; i < Math.min(places.length, stacks.size()); i++) {
            slots.setItem(places[i], stacks.get(i));
        }
    }

    private static ItemStack first(CountedIngredient ingredient) {
        List<ItemStack> stacks = ingredient.displayStacks();
        return stacks.isEmpty() ? ItemStack.EMPTY : stacks.get(0);
    }

    private static Consumer<MachineTank> fill(Fluid fluid, float share) {
        return tank -> tank.set(fluid, Math.round(tank.capacity() * share));
    }

    /** Talks to the block entity like a packet from the server. */
    private void change(@Nullable BlockEntity entity, Consumer<CompoundTag> change) {
        if (entity instanceof SmartBlockEntity smart) {
            CompoundTag tag = smart.writeClient(new CompoundTag(), registryAccess());
            change.accept(tag);
            smart.readClient(tag, registryAccess());
        }
    }

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState();
    }

    /** Sets a property if the block has it. */
    private static BlockState with(BlockState state, String name, String value) {
        Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
        return property == null ? state : with(state, property, value);
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return property.getValue(value).map(parsed -> state.setValue(property, parsed)).orElse(state);
    }

    private void advance() {
        int now = AnimationTickHolder.getTicks();
        int due = Math.min(CATCH_UP, Math.floorMod(now - lastTick, 1728000));
        lastTick = now;
        for (int i = 0; i < due; i++) {
            age++;
            for (BlockEntity entity : List.copyOf(blockEntities.values())) {
                if (entity instanceof SmartBlockEntity smart) {
                    smart.tick();
                }
            }
            if (recipe.kind() == MachineRecipeType.COLLISION) {
                if (age % BEAM_RUN == 0) {
                    fire();
                }
            } else if (machine != null && machine.progressFraction(0) >= 1) {
                restart();
            }
        }
    }

    private void fire() {
        Element made = recipe.results().isEmpty() ? null : Element.of(recipe.results().get(0).stack());
        for (BlockEntity entity : List.copyOf(blockEntities.values())) {
            if (entity != machine) {
                entity.triggerEvent(COLLISION_EVENT, made == null ? 0 : made.number);
            }
        }
        accelerate();
    }

    /** From 0 to 1 while the machine works on one batch. */
    float progress() {
        float partialTicks = AnimationTickHolder.getPartialTicks();
        if (broken || machine == null) {
            return (AnimationTickHolder.getTicks() + partialTicks) % LONGEST_RUN / LONGEST_RUN;
        }
        return recipe.kind() == MachineRecipeType.COLLISION ? (age % BEAM_RUN + partialTicks) / BEAM_RUN : machine.progressFraction(partialTicks);
    }

    /** Draws everything around a point on the floor below the middle of the machine. */
    void draw(GuiGraphics graphics, RecipeLayout.Machine place) {
        if (!broken) {
            try {
                advance();
            } catch (RuntimeException e) {
                fail(e);
            }
        }
        graphics.flush();
        MultiBufferSource.BufferSource buffers = graphics.bufferSource();
        // An own stack, so that a renderer that fails halfway can not break the rest of the screen.
        PoseStack pose = new PoseStack();
        pose.last().pose().set(graphics.pose().last().pose());
        pose.last().normal().set(graphics.pose().last().normal());
        pose.translate(place.x(), place.floor(), DISTANCE);
        pose.mulPose(Axis.XP.rotationDegrees(-place.pitch()));
        pose.mulPose(Axis.YP.rotationDegrees(RecipeLayout.YAW));
        UIRenderHelper.flipForGuiRender(pose);
        pose.scale(place.scale(), place.scale(), place.scale());
        pose.translate(-0.5, 0, recipe.kind() == MachineRecipeType.COLLISION ? 0 : -0.5);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        LIGHT.applyLighting();
        drawBlocks(pose, buffers);
        if (!broken) {
            try {
                drawEntities(pose, buffers);
            } catch (RuntimeException e) {
                fail(e);
            }
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        Lighting.setupFor3DItems();
    }

    private void drawBlocks(PoseStack pose, MultiBufferSource.BufferSource buffers) {
        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        for (BlockPos pos : statics.keySet()) {
            BlockState state = getBlockState(pos);
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            pose.pushPose();
            move(pose, pos);
            renderer.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(ItemBlockRenderTypes.getRenderType(state, true)), state, renderer.getBlockModel(state),
                1, 1, 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        buffers.endBatch();
    }

    private void drawEntities(PoseStack pose, MultiBufferSource.BufferSource buffers) {
        float partialTicks = AnimationTickHolder.getPartialTicks();
        for (BlockEntity entity : List.copyOf(renderedBlockEntities)) {
            BlockEntityRenderer<BlockEntity> renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(entity);
            if (renderer == null) {
                continue;
            }
            pose.pushPose();
            move(pose, entity.getBlockPos());
            renderer.render(entity, partialTicks, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        buffers.endBatch();
    }

    private static void move(PoseStack pose, BlockPos pos) {
        pose.translate(pos.getX() - ORIGIN.getX(), pos.getY() - ORIGIN.getY(), pos.getZ() - ORIGIN.getZ());
    }

    @Override
    protected BlockState processBlockStateForPrinting(BlockState state) {
        return state;
    }

    @Override
    public boolean isLoaded(BlockPos pos) {
        return true;
    }

    @Override
    public boolean hasChunkAt(BlockPos pos) {
        return true;
    }

    @Override
    public void addParticle(ParticleOptions particle, double x, double y, double z, double speedX, double speedY, double speedZ) {
    }
}

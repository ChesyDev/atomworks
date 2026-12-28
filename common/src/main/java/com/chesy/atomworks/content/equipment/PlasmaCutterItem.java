package com.chesy.atomworks.content.equipment;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.fluid.ItemFluid;
import com.simibubi.create.foundation.item.CustomArmPoseItem;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Cuts blocks with a plasma beam, three by three unless the player sneaks. It runs on argon or hydrogen and never wears out. */
public class PlasmaCutterItem extends TankItem implements CustomArmPoseItem {
    public static final int CAPACITY = 2000;
    private static final float SPEED = 11;
    private static final int ARGON_USE = 4;
    private static final int HYDROGEN_USE = 5;
    private static final float HYDROGEN_BOOST = 1.3F;
    private static final int HIT_USE = 20;
    private static final double DAMAGE = 7;
    private static final double ATTACK_SPEED = -2.4;
    private static final AABB CUBE = new AABB(BlockPos.ZERO);

    /** Set while the neighbours break, they must not spread again. Only used on the server thread. */
    private static boolean spreading;

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public PlasmaCutterItem(Properties properties) {
        super(CAPACITY, properties.stacksTo(1));
        modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
            .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Tool modifier", DAMAGE, AttributeModifier.Operation.ADDITION))
            .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Tool modifier", ATTACK_SPEED, AttributeModifier.Operation.ADDITION))
            .build();
    }

    public static boolean isGas(Fluid fluid) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        return definition != null && (definition.id().equals("argon") || definition.id().equals("hydrogen"));
    }

    static boolean isHydrogen(ItemStack stack) {
        FluidDefinition definition = ChemicalFluid.definitionOf(ItemFluid.get(stack).fluid());
        return definition != null && definition.id().equals("hydrogen");
    }

    /** Gas for one block, hydrogen burns hotter and cuts faster but needs a bit more. */
    public static int use(ItemStack stack) {
        return isHydrogen(stack) ? HYDROGEN_USE : ARGON_USE;
    }

    public static boolean hasGas(ItemStack stack) {
        return FluidContainerItem.amount(stack) >= use(stack);
    }

    @Override
    public boolean accepts(Fluid fluid) {
        return isGas(fluid);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (!hasGas(stack)) {
            return 1;
        }
        float speed = isCuttable(state) ? SPEED : 1;
        return speed > 1 && isHydrogen(stack) ? speed * HYDROGEN_BOOST : speed;
    }

    private static boolean isCuttable(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    /** Asked by the item stack, the method of the item does not know how much gas is left. */
    public static boolean canHarvest(ItemStack stack, BlockState state) {
        return hasGas(stack) && isCuttable(state);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        float hardness = state.getDestroySpeed(level, pos);
        if (!(level instanceof ServerLevel server) || hardness == 0 || !hasGas(stack)) {
            return true;
        }
        if (!spreading && miner instanceof ServerPlayer player && !player.isShiftKeyDown()) {
            spreading = true;
            try {
                cutAround(server, player, stack, pos, hardness);
            } finally {
                spreading = false;
            }
        }
        FluidContainerItem.drain(stack, use(stack), miner instanceof Player player ? player : null);
        return true;
    }

    private void cutAround(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos pos, float hardness) {
        Direction.Axis axis = hitSide(player, pos).getAxis();
        int x = axis == Direction.Axis.X ? 0 : 1;
        int y = axis == Direction.Axis.Y ? 0 : 1;
        int z = axis == Direction.Axis.Z ? 0 : 1;
        for (BlockPos other : BlockPos.betweenClosed(pos.offset(-x, -y, -z), pos.offset(x, y, z))) {
            // One portion stays in the tank for the block in the middle.
            if (FluidContainerItem.amount(stack) < use(stack) * 2) {
                return;
            }
            BlockState state = level.getBlockState(other);
            if (!other.equals(pos) && cuts(level, other, state, stack, hardness) && player.gameMode.destroyBlock(other.immutable())) {
                level.sendParticles(player, new BlockParticleOption(ParticleTypes.BLOCK, state), false, other.getX() + 0.5, other.getY() + 0.5, other.getZ() + 0.5, 8, 0.25, 0.25, 0.25, 0.05);
            }
        }
    }

    /** Neighbours break if they are not much harder than the block in the middle. Blocks with contents such as machines and chests are left alone. */
    private boolean cuts(ServerLevel level, BlockPos pos, BlockState state, ItemStack stack, float hardness) {
        float other = state.getDestroySpeed(level, pos);
        return other > 0 && other <= Math.max(3, hardness * 1.5F) && !state.hasBlockEntity() && getDestroySpeed(stack, state) > 1 && canHarvest(stack, state);
    }

    /** Side of the block the player looks at. The block is already on its way out, so its shape does not matter. */
    public static Direction hitSide(Player player, BlockPos pos) {
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = AABB.clip(List.of(CUBE), eye, eye.add(player.getLookAngle().scale(16)), pos);
        return hit == null ? nearest(player.getLookAngle()).getOpposite() : hit.getDirection();
    }

    private static Direction nearest(Vec3 way) {
        return Direction.getNearest(way.x, way.y, way.z);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (FluidContainerItem.amount(stack) >= HIT_USE) {
            target.setSecondsOnFire(4);
            FluidContainerItem.drain(stack, HIT_USE, attacker instanceof Player player ? player : null);
        }
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return FluidContainerItem.amount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return FluidContainerItem.barWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return FluidContainerItem.color(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        FluidContainerItem.describe(stack, tooltip, true);
    }

    @Override
    public ArmPose getArmPose(ItemStack stack, AbstractClientPlayer player, InteractionHand hand) {
        return ArmPose.CROSSBOW_HOLD;
    }
}

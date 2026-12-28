package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModItems;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.mojang.serialization.Codec;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.block.DispenserBlock;

import java.util.function.Supplier;

/** Canister, tools, armour and gadgets. */
public final class EquipmentContent {
    @FunctionalInterface
    private interface ToolFactory {
        Item create(Tier tier, float damage, float speed, Item.Properties properties);
    }

    /** The constructors of these are protected in Minecraft. Inline classes do not compile on GitHub, where Minecraft has no parameter names. */
    private static class ToolPickaxe extends PickaxeItem {
        ToolPickaxe(Tier tier, float damage, float speed, Properties properties) {
            super(tier, (int) damage, speed, properties);
        }
    }

    private static class ToolAxe extends AxeItem {
        ToolAxe(Tier tier, float damage, float speed, Properties properties) {
            super(tier, damage, speed, properties);
        }
    }

    private static class ToolHoe extends HoeItem {
        ToolHoe(Tier tier, float damage, float speed, Properties properties) {
            super(tier, (int) damage, speed, properties);
        }
    }

    private static class GasParticleType extends ParticleType<GasParticleOptions> {
        GasParticleType() {
            super(false, GasParticleOptions.DESERIALIZER);
        }

        @Override
        public Codec<GasParticleOptions> codec() {
            return GasParticleOptions.CODEC;
        }
    }

    private static final ToolFactory SWORD = (tier, damage, speed, properties) -> new SwordItem(tier, (int) damage, speed, properties);
    private static final ToolFactory PICKAXE = ToolPickaxe::new;
    private static final ToolFactory AXE = ToolAxe::new;
    private static final ToolFactory SHOVEL = ShovelItem::new;
    private static final ToolFactory HOE = ToolHoe::new;

    public static final RegistryHandler<ParticleType<GasParticleOptions>> GAS_PARTICLE = Services.REGISTRY.register(Registries.PARTICLE_TYPE, "gas", GasParticleType::new);

    public static final RegistryHandler<CanisterItem> CANISTER = ModItems.register("canister", () -> new CanisterItem(new Item.Properties().stacksTo(16)), Tab.FLUIDS);
    public static final RegistryHandler<Item> HANDBOOK = item("periodic_handbook", () -> new HandbookItem(single()));
    public static final RegistryHandler<Item> SPECTROMETER = item("spectrometer", () -> new SpectrometerItem(single()));
    public static final RegistryHandler<Item> GEIGER_COUNTER = item("geiger_counter", () -> new GeigerCounterItem(single()));

    public static final RegistryHandler<Item> HAZMAT_HELMET = armor("hazmat", SuitMaterial.HAZMAT, ArmorItem.Type.HELMET, ArmorItem::new);
    public static final RegistryHandler<Item> HAZMAT_CHESTPLATE = armor("hazmat", SuitMaterial.HAZMAT, ArmorItem.Type.CHESTPLATE, ArmorItem::new);
    public static final RegistryHandler<Item> HAZMAT_LEGGINGS = armor("hazmat", SuitMaterial.HAZMAT, ArmorItem.Type.LEGGINGS, ArmorItem::new);
    public static final RegistryHandler<Item> HAZMAT_BOOTS = armor("hazmat", SuitMaterial.HAZMAT, ArmorItem.Type.BOOTS, ArmorItem::new);

    public static final RegistryHandler<Item> TITANIUM_SWORD = tool("sword", EquipmentTiers.TITANIUM, SWORD, 3, -2.2F);
    public static final RegistryHandler<Item> TITANIUM_PICKAXE = tool("pickaxe", EquipmentTiers.TITANIUM, PICKAXE, 1, -2.6F);
    public static final RegistryHandler<Item> TITANIUM_AXE = tool("axe", EquipmentTiers.TITANIUM, AXE, 5, -2.8F);
    public static final RegistryHandler<Item> TITANIUM_SHOVEL = tool("shovel", EquipmentTiers.TITANIUM, SHOVEL, 1.5F, -2.8F);
    public static final RegistryHandler<Item> TITANIUM_HOE = tool("hoe", EquipmentTiers.TITANIUM, HOE, -3, 0);
    public static final RegistryHandler<Item> TITANIUM_HELMET = armor("titanium", SuitMaterial.TITANIUM, ArmorItem.Type.HELMET, TitaniumArmorItem::new);
    public static final RegistryHandler<Item> TITANIUM_CHESTPLATE = armor("titanium", SuitMaterial.TITANIUM, ArmorItem.Type.CHESTPLATE, TitaniumArmorItem::new);
    public static final RegistryHandler<Item> TITANIUM_LEGGINGS = armor("titanium", SuitMaterial.TITANIUM, ArmorItem.Type.LEGGINGS, TitaniumArmorItem::new);
    public static final RegistryHandler<Item> TITANIUM_BOOTS = armor("titanium", SuitMaterial.TITANIUM, ArmorItem.Type.BOOTS, TitaniumArmorItem::new);

    public static final RegistryHandler<Item> TUNGSTEN_CARBIDE_SWORD = tool("sword", EquipmentTiers.TUNGSTEN_CARBIDE, SWORD, 4, -2.7F);
    public static final RegistryHandler<Item> TUNGSTEN_CARBIDE_PICKAXE = tool("pickaxe", EquipmentTiers.TUNGSTEN_CARBIDE, PICKAXE, 1, -3);
    public static final RegistryHandler<Item> TUNGSTEN_CARBIDE_AXE = tool("axe", EquipmentTiers.TUNGSTEN_CARBIDE, AXE, 6, -3.2F);
    public static final RegistryHandler<Item> TUNGSTEN_CARBIDE_SHOVEL = tool("shovel", EquipmentTiers.TUNGSTEN_CARBIDE, SHOVEL, 1.5F, -3.1F);

    public static final RegistryHandler<Item> PLASMA_CUTTER = item("plasma_cutter", () -> new PlasmaCutterItem(single()));
    public static final RegistryHandler<Item> HYDROGEN_JETPACK = item("hydrogen_jetpack", () -> new HydrogenJetpackItem(SuitMaterial.HYDROGEN_JETPACK, single()));
    public static final RegistryHandler<Item> FERTILIZER = ModItems.register("fertilizer", () -> new FertilizerItem(new Item.Properties()), Tab.MATERIALS);
    public static final RegistryHandler<Item> IODINE_TABLETS = ModItems.register("iodine_tablets", () -> new IodineTabletsItem(new Item.Properties().stacksTo(16)), Tab.MATERIALS);

    private EquipmentContent() {
    }

    public static void init() {
        Tab.FLUIDS.addAll(CanisterItem::allFilled);
        Services.STORAGE.registerFluidContainer(CANISTER, CanisterItem.CAPACITY);
        Services.STORAGE.registerFluidContainer(PLASMA_CUTTER, PlasmaCutterItem.CAPACITY, PlasmaCutterItem::isGas);
        Services.STORAGE.registerFluidContainer(HYDROGEN_JETPACK, HydrogenJetpackItem.CAPACITY, HydrogenJetpackItem::isFuel);
        JetpackFlight.init();
        CommonEvents.SETUP.add(() -> {
            GogglesItem.addIsWearingPredicate(HazmatArmor::hasVisor);
            DispenserBlock.registerBehavior(FERTILIZER.get(), FertilizerItem.DISPENSE);
        });
        EquipmentTests.init();
    }

    private static Item.Properties single() {
        return new Item.Properties().stacksTo(1);
    }

    private static RegistryHandler<Item> tool(String kind, EquipmentTiers tier, ToolFactory factory, float damage, float speed) {
        return item(tier.metal + "_" + kind, () -> factory.create(tier, damage, speed, new Item.Properties()));
    }

    private static RegistryHandler<Item> item(String id, Supplier<Item> item) {
        return ModItems.register(id, item, Tab.MACHINES);
    }

    private interface ArmorFactory {
        Item create(ArmorMaterial material, ArmorItem.Type type, Item.Properties properties);
    }

    private static RegistryHandler<Item> armor(String set, SuitMaterial material, ArmorItem.Type type, ArmorFactory factory) {
        return item(set + "_" + type.getName(), () -> factory.create(material, type, new Item.Properties()));
    }
}

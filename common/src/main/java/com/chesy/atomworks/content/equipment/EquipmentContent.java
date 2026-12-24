package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModItems;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.DispenserBlock;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Canister, tools, armour and gadgets. */
public final class EquipmentContent {
    public static final RegistryHandler<ParticleType<GasParticleOptions>> GAS_PARTICLE = Services.REGISTRY.register(Registries.PARTICLE_TYPE, "gas", () -> new ParticleType<>(false) {
        @Override
        public MapCodec<GasParticleOptions> codec() {
            return GasParticleOptions.CODEC;
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, GasParticleOptions> streamCodec() {
            return GasParticleOptions.STREAM_CODEC;
        }
    });

    public static final RegistryHandler<ArmorMaterial> HAZMAT = material("hazmat", new int[]{2, 4, 3, 1}, 10, SoundEvents.ARMOR_EQUIP_LEATHER, 0,
        () -> Ingredient.of(ModItems.get("polymer_sheet")));
    public static final RegistryHandler<ArmorMaterial> TITANIUM = material("titanium", new int[]{3, 8, 6, 3}, 14, SoundEvents.ARMOR_EQUIP_IRON, 2.5F,
        () -> EquipmentTiers.ingot("titanium"));
    public static final RegistryHandler<ArmorMaterial> JETPACK = material("hydrogen_jetpack", new int[]{0, 4, 0, 0}, 9, SoundEvents.ARMOR_EQUIP_CHAIN, 0,
        () -> EquipmentTiers.ingot("titanium"));

    public static final RegistryHandler<CanisterItem> CANISTER = ModItems.register("canister", () -> new CanisterItem(new Item.Properties().stacksTo(16)), Tab.FLUIDS);
    public static final RegistryHandler<Item> HANDBOOK = item("periodic_handbook", () -> new HandbookItem(single()));
    public static final RegistryHandler<Item> SPECTROMETER = item("spectrometer", () -> new SpectrometerItem(single()));
    public static final RegistryHandler<Item> GEIGER_COUNTER = item("geiger_counter", () -> new GeigerCounterItem(single()));

    public static final RegistryHandler<Item> HAZMAT_HELMET = armor("hazmat", HAZMAT, ArmorItem.Type.HELMET, 18, ArmorItem::new);
    public static final RegistryHandler<Item> HAZMAT_CHESTPLATE = armor("hazmat", HAZMAT, ArmorItem.Type.CHESTPLATE, 18, ArmorItem::new);
    public static final RegistryHandler<Item> HAZMAT_LEGGINGS = armor("hazmat", HAZMAT, ArmorItem.Type.LEGGINGS, 18, ArmorItem::new);
    public static final RegistryHandler<Item> HAZMAT_BOOTS = armor("hazmat", HAZMAT, ArmorItem.Type.BOOTS, 18, ArmorItem::new);

    public static final RegistryHandler<Item> TITANIUM_SWORD = item("titanium_sword", () -> new SwordItem(EquipmentTiers.TITANIUM, tool(SwordItem.createAttributes(EquipmentTiers.TITANIUM, 3, -2.2F))));
    public static final RegistryHandler<Item> TITANIUM_PICKAXE = item("titanium_pickaxe", () -> new PickaxeItem(EquipmentTiers.TITANIUM, digger(EquipmentTiers.TITANIUM, 1, -2.6F)));
    public static final RegistryHandler<Item> TITANIUM_AXE = item("titanium_axe", () -> new AxeItem(EquipmentTiers.TITANIUM, digger(EquipmentTiers.TITANIUM, 5, -2.8F)));
    public static final RegistryHandler<Item> TITANIUM_SHOVEL = item("titanium_shovel", () -> new ShovelItem(EquipmentTiers.TITANIUM, digger(EquipmentTiers.TITANIUM, 1.5F, -2.8F)));
    public static final RegistryHandler<Item> TITANIUM_HOE = item("titanium_hoe", () -> new HoeItem(EquipmentTiers.TITANIUM, digger(EquipmentTiers.TITANIUM, -3.5F, 0)));
    public static final RegistryHandler<Item> TITANIUM_HELMET = armor("titanium", TITANIUM, ArmorItem.Type.HELMET, 35, TitaniumArmorItem::new);
    public static final RegistryHandler<Item> TITANIUM_CHESTPLATE = armor("titanium", TITANIUM, ArmorItem.Type.CHESTPLATE, 35, TitaniumArmorItem::new);
    public static final RegistryHandler<Item> TITANIUM_LEGGINGS = armor("titanium", TITANIUM, ArmorItem.Type.LEGGINGS, 35, TitaniumArmorItem::new);
    public static final RegistryHandler<Item> TITANIUM_BOOTS = armor("titanium", TITANIUM, ArmorItem.Type.BOOTS, 35, TitaniumArmorItem::new);

    public static final RegistryHandler<Item> TUNGSTEN_CARBIDE_PICKAXE = item("tungsten_carbide_pickaxe", () -> new PickaxeItem(EquipmentTiers.TUNGSTEN_CARBIDE, digger(EquipmentTiers.TUNGSTEN_CARBIDE, 1, -3)));
    public static final RegistryHandler<Item> TUNGSTEN_CARBIDE_AXE = item("tungsten_carbide_axe", () -> new AxeItem(EquipmentTiers.TUNGSTEN_CARBIDE, digger(EquipmentTiers.TUNGSTEN_CARBIDE, 6, -3.2F)));
    public static final RegistryHandler<Item> TUNGSTEN_CARBIDE_SHOVEL = item("tungsten_carbide_shovel", () -> new ShovelItem(EquipmentTiers.TUNGSTEN_CARBIDE, digger(EquipmentTiers.TUNGSTEN_CARBIDE, 1.5F, -3.1F)));
    public static final RegistryHandler<Item> TUNGSTEN_CARBIDE_SWORD = item("tungsten_carbide_sword", () -> new SwordItem(EquipmentTiers.TUNGSTEN_CARBIDE, tool(SwordItem.createAttributes(EquipmentTiers.TUNGSTEN_CARBIDE, 4, -2.7F))));

    public static final RegistryHandler<Item> PLASMA_CUTTER = item("plasma_cutter", () -> new PlasmaCutterItem(new Item.Properties().attributes(DiggerItem.createAttributes(EquipmentTiers.TITANIUM, 3.5F, -2.4F))));
    public static final RegistryHandler<Item> HYDROGEN_JETPACK = item("hydrogen_jetpack", () -> new HydrogenJetpackItem(holder(JETPACK), single()));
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

    private static Item.Properties tool(ItemAttributeModifiers attributes) {
        return new Item.Properties().attributes(attributes);
    }

    private static Item.Properties digger(Tier tier, float damage, float speed) {
        return tool(DiggerItem.createAttributes(tier, damage, speed));
    }

    private static RegistryHandler<Item> item(String id, Supplier<Item> item) {
        return ModItems.register(id, item, Tab.MACHINES);
    }

    private interface ArmorFactory {
        Item create(Holder<ArmorMaterial> material, ArmorItem.Type type, Item.Properties properties);
    }

    private static RegistryHandler<Item> armor(String set, RegistryHandler<ArmorMaterial> material, ArmorItem.Type type, int durability, ArmorFactory factory) {
        return item(set + "_" + type.getName(), () -> factory.create(holder(material), type, new Item.Properties().durability(type.getDurability(durability))));
    }

    /** Materials are registered before items on both loaders. */
    private static Holder<ArmorMaterial> holder(RegistryHandler<ArmorMaterial> material) {
        return BuiltInRegistries.ARMOR_MATERIAL.wrapAsHolder(material.get());
    }

    /** Defense in the order helmet, chestplate, leggings, boots. */
    private static RegistryHandler<ArmorMaterial> material(String id, int[] defense, int enchantmentValue, Holder<SoundEvent> sound, float toughness, Supplier<Ingredient> repair) {
        Map<ArmorItem.Type, Integer> points = new EnumMap<>(ArmorItem.Type.class);
        points.put(ArmorItem.Type.HELMET, defense[0]);
        points.put(ArmorItem.Type.CHESTPLATE, defense[1]);
        points.put(ArmorItem.Type.LEGGINGS, defense[2]);
        points.put(ArmorItem.Type.BOOTS, defense[3]);
        points.put(ArmorItem.Type.BODY, defense[1]);
        return Services.REGISTRY.register(Registries.ARMOR_MATERIAL, id, () -> new ArmorMaterial(points, enchantmentValue, sound, repair,
            List.of(new ArmorMaterial.Layer(Constants.id(id))), toughness, 0));
    }
}

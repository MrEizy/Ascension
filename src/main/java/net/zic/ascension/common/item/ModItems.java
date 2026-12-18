package net.zic.ascension.common.item;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.blocks.inheritance.InheritanceSteleBlock;
import net.zic.ascension.common.entities.AscEntities;
import net.zic.ascension.common.fluids.AscFluids;
import net.zic.ascension.common.item.artifacts.QiCompassItem;
import net.zic.ascension.common.item.artifacts.consumable.TabletOfDestructionAscendant;
import net.zic.ascension.common.item.artifacts.consumable.TabletOfDestructionEarth;
import net.zic.ascension.common.item.artifacts.consumable.TabletOfDestructionHeaven;
import net.zic.ascension.common.blocks.ModBlocks;
import net.zic.ascension.common.herbs.ModHerbs;
import net.zic.ascension.common.item.artifacts.consumable.TabletOfDestructionHuman;
import net.zic.ascension.common.item.artifacts.permanent.talisman.*;
import net.zic.ascension.common.item.artifacts.pills.JadeBottleItem;
import net.zic.ascension.common.item.artifacts.pills.PillResidueItem;
import net.zic.ascension.common.item.artifacts.pills.ProceduralPillItem;
import net.zic.ascension.common.item.herbs.HerbItem;
import net.zic.ascension.common.item.qi_holder.SpiritStone;
import net.zic.ascension.common.item.transfer_item.*;
import net.zic.ascension.common.item.weapons.ChakramItem;
import net.zic.ascension.common.item.weapons.ChakramTier;
import net.zic.ascension.common.item.weapons.Chakrams;
import net.zic.ascension.common.util.ModTags;
import net.zic.zenithlib.registry.RegistryHelper;

import java.util.EnumMap;
import java.util.Map;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AscensionCraft.MOD_ID);

    public static final DeferredItem<SpawnEggItem> TREASURE_RAT_SPAWN_EGG =
            ITEMS.registerItem("treasure_rat_spawn_egg",
                    properties -> new SpawnEggItem(properties.spawnEgg(AscEntities.TREASURE_RAT.get())));

    public static final DeferredItem<SpawnEggItem> MALE_CULTIVATOR_SPAWN_EGG = npcEgg("male_cultivator", AscEntities.MALE_CULTIVATOR);
    public static final DeferredItem<SpawnEggItem> FEMALE_CULTIVATOR_SPAWN_EGG = npcEgg("female_cultivator", AscEntities.FEMALE_CULTIVATOR);
    public static final DeferredItem<SpawnEggItem> SECT_ELDER_SPAWN_EGG = npcEgg("sect_elder", AscEntities.SECT_ELDER);
    public static final DeferredItem<SpawnEggItem> SECT_MASTER_SPAWN_EGG = npcEgg("sect_master", AscEntities.SECT_MASTER);
    public static final DeferredItem<SpawnEggItem> YOUNG_MASTER_SPAWN_EGG = npcEgg("young_master", AscEntities.YOUNG_MASTER);

    private static DeferredItem<SpawnEggItem> npcEgg(String name,
            net.neoforged.neoforge.registries.DeferredHolder<EntityType<?>,
                    EntityType<net.zic.ascension.common.entities.npc.CultivatorNpcEntity>> entity) {
        return ITEMS.registerItem(name + "_spawn_egg", properties -> new SpawnEggItem(properties.spawnEgg(entity.get())));
    }





    //Key Items
    public static final DeferredItem<Item> PHYSIQUE_ESSENCE = ITEMS.register("physique_essence",
            () -> new PhysiqueTransferItem(new Item.Properties()
                    .setId(RegistryHelper.key(Registries.ITEM,AscensionCraft.MOD_ID,"physique_essence"))
                    .stacksTo(1)));
    public static final DeferredItem<Item> BLOODLINE_ESSENCE = ITEMS.register("bloodline_essence",
            ()->new BloodlineTransferItem(new Item.Properties()
                    .setId(RegistryHelper.key(Registries.ITEM,AscensionCraft.MOD_ID,"bloodline_essence"))
                    .stacksTo(1)
            ));
    public static final DeferredItem<Item> TECHNIQUE_MANUAL = ITEMS.register("technique_manual",
            ()->new TechniqueTransferItem(new Item.Properties()
                    .setId(RegistryHelper.key(Registries.ITEM,AscensionCraft.MOD_ID,"technique_manual"))
                    .stacksTo(1)
            ));
    public static final DeferredItem<Item> TECHNIQUE_PAGE = ITEMS.register("technique_page",
            () -> new TechniquePageItem(new Item.Properties()
                    .setId(RegistryHelper.key(Registries.ITEM, AscensionCraft.MOD_ID, "technique_page"))
            ));
    public static final DeferredItem<Item> TECHNIQUE_BINDER = ITEMS.register("technique_binder",
            () -> new TechniqueBinderItem(new Item.Properties()
                    .setId(RegistryHelper.key(Registries.ITEM, AscensionCraft.MOD_ID, "technique_binder"))
                    .stacksTo(1)
            ));

    public static final DeferredItem<SteleRecorderItem> JADE_SLIP =
            recorder("jade_slip", InheritanceSteleBlock.Kind.TECHNIQUE);
    public static final DeferredItem<SteleRecorderItem> MARROW_BONE =
            recorder("marrow_bone", InheritanceSteleBlock.Kind.PHYSIQUE);
    public static final DeferredItem<SteleRecorderItem> BLOOD_ESSENCE_VIAL =
            recorder("blood_essence_vial", InheritanceSteleBlock.Kind.BLOODLINE);

    private static DeferredItem<SteleRecorderItem> recorder(String name, InheritanceSteleBlock.Kind kind) {
        return ITEMS.registerItem(name, properties -> new SteleRecorderItem(properties.stacksTo(1), kind));
    }

    public static final DeferredItem<Item> STORM_WIND_SCRIPTURE = ITEMS.registerItem("storm_wind_scripture",
            properties -> new Item(properties.rarity(Rarity.RARE)));

    public static final DeferredItem<Item> STORM_LIGHTNING_SCRIPTURE = ITEMS.registerItem("storm_lightning_scripture",
            properties -> new Item(properties.rarity(Rarity.RARE)
                    .delayedComponent(DataComponents.DAMAGE_RESISTANT,
                            context -> new DamageResistant(
                                    context.getOrThrow(ModTags.DamageTypes.STORM_SCRIPTURE_RESISTANT)))));

    public static final DeferredItem<Item> DESOLATE_BONES = ITEMS.registerItem("desolate_bones",
            properties -> new Item(properties.rarity(Rarity.EPIC)));

    public static final DeferredItem<Item> QI_COMPASS = ITEMS.registerItem("qi_compass",
            properties -> new QiCompassItem(properties, QiCompassItem.BASIC_RADIUS));
    public static final DeferredItem<Item> ADVANCED_QI_COMPASS = ITEMS.registerItem("advanced_qi_compass",
            properties -> new QiCompassItem(properties.rarity(Rarity.UNCOMMON), QiCompassItem.ADVANCED_RADIUS));

    //Spirit Stone stuff

    public static final DeferredItem<Item> SPIRIT_STONE = ITEMS.registerItem("spirit_stone",
            properties -> new SpiritStone(properties.stacksTo(64)));





    public static final DeferredItem<Item> SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE = ITEMS.registerItem("spiritual_stone_upgrade_smithing_template",
            properties -> new Item(properties.rarity(Rarity.EPIC)));



    //Tools & Weapons
    public static final DeferredItem<Item> BLACK_IRON_SWORD = ITEMS.registerItem("black_iron_sword",
            properties -> new Item(properties.sword(AscToolTiers.BLACK_IRON, 3f, -2.5f)));
    public static final DeferredItem<Item> BLACK_IRON_BLADE = ITEMS.registerItem("black_iron_blade",
            properties -> new Item(properties.sword(AscToolTiers.BLACK_IRON, 2.8f, -2f)));
    public static final DeferredItem<Item> BLACK_IRON_AXE = ITEMS.registerItem("black_iron_axe",
            properties -> new AxeItem(AscToolTiers.BLACK_IRON, 5f, -3.2f, properties));
    public static final DeferredItem<Item> BLACK_IRON_PICKAXE = ITEMS.registerItem("black_iron_pickaxe",
            properties -> new Item(properties.pickaxe(AscToolTiers.BLACK_IRON, 1f, -2.8f)));
    public static final DeferredItem<Item> BLACK_IRON_SHOVEL = ITEMS.registerItem("black_iron_shovel",
            properties -> new ShovelItem(AscToolTiers.BLACK_IRON, 1.5f, -3.0f, properties));
    public static final DeferredItem<Item> BLACK_IRON_HOE = ITEMS.registerItem("black_iron_hoe",
            properties -> new HoeItem(AscToolTiers.BLACK_IRON, -4f, -3.0f, properties));
    public static final DeferredItem<Item> BLACK_IRON_SPEAR = ITEMS.registerItem("black_iron_spear",
            properties -> new Item(properties.spear(AscToolTiers.BLACK_IRON, 0.95f, 0.7f, 0.7f,
                    3.5f, 13f, 8.5f, 5.1f, 13.37f, 4.67f)));

    public static final DeferredItem<Item> FROST_SILVER_SWORD = ITEMS.registerItem("frost_silver_sword",
            properties -> new Item(properties.sword(AscToolTiers.FROST_SILVER, 2.9f, -2.5f)));
    public static final DeferredItem<Item> FROST_SILVER_BLADE = ITEMS.registerItem("frost_silver_blade",
            properties -> new Item(properties.sword(AscToolTiers.FROST_SILVER, 2.6f, -1.8f)));
    public static final DeferredItem<Item> FROST_SILVER_AXE = ITEMS.registerItem("frost_silver_axe",
            properties -> new AxeItem(AscToolTiers.FROST_SILVER, 4f, -3.0f, properties));
    public static final DeferredItem<Item> FROST_SILVER_PICKAXE = ITEMS.registerItem("frost_silver_pickaxe",
            properties -> new Item(properties.pickaxe(AscToolTiers.BLACK_IRON, 1f, -2.8f)));
    public static final DeferredItem<Item> FROST_SILVER_SHOVEL = ITEMS.registerItem("frost_silver_shovel",
            properties -> new ShovelItem(AscToolTiers.FROST_SILVER, 1f, -3.0f, properties));
    public static final DeferredItem<Item> FROST_SILVER_HOE = ITEMS.registerItem("frost_silver_hoe",
            properties -> new HoeItem(AscToolTiers.FROST_SILVER, -4f, -3.0f, properties));
    public static final DeferredItem<Item> FROST_SILVER_SPEAR = ITEMS.registerItem("frost_silver_spear",
            properties -> new Item(properties.spear(AscToolTiers.FROST_SILVER, 1.0f, 0.7f, 0.7f,
                    3.5f, 13f, 8.5f, 5.1f, 13.37f, 4.67f)));

    public static final DeferredItem<Item> SPIRITUAL_STONE_SWORD = ITEMS.registerItem("spiritual_stone_sword",
            properties -> new Item(properties.sword(AscToolTiers.SPIRITUAL_STONE, 6f, -2.3f)));
    public static final DeferredItem<Item> SPIRITUAL_STONE_BLADE = ITEMS.registerItem("spiritual_stone_blade",
            properties -> new Item(properties.sword(AscToolTiers.SPIRITUAL_STONE, 5.6f, -1.8f)));
    public static final DeferredItem<Item> SPIRITUAL_STONE_AXE = ITEMS.registerItem("spiritual_stone_axe",
            properties -> new AxeItem(AscToolTiers.SPIRITUAL_STONE, 6f, -2.8f, properties));
    public static final DeferredItem<Item> SPIRITUAL_STONE_PICKAXE = ITEMS.registerItem("spiritual_stone_pickaxe",
            properties -> new Item(properties.pickaxe(AscToolTiers.SPIRITUAL_STONE, 2f, -2.8f)));
    public static final DeferredItem<Item> SPIRITUAL_STONE_SHOVEL = ITEMS.registerItem("spiritual_stone_shovel",
            properties -> new ShovelItem(AscToolTiers.SPIRITUAL_STONE, 2.5f, -3.0f, properties));
    public static final DeferredItem<Item> SPIRITUAL_STONE_HOE = ITEMS.registerItem("spiritual_stone_hoe",
            properties -> new HoeItem(AscToolTiers.SPIRITUAL_STONE, -1.2f, -3.0f, properties));
    public static final DeferredItem<Item> SPIRITUAL_STONE_SPEAR = ITEMS.registerItem("spiritual_stone_spear",
            properties -> new Item(properties.spear(AscToolTiers.SPIRITUAL_STONE, 2.5f, 0.7f, 0.7f,
                    3.5f, 13f, 8.5f, 5.1f, 13.37f, 4.67f)));



    //Vanilla-tier Blades
    public static final DeferredItem<Item> WOODEN_BLADE = ITEMS.registerItem("wooden_blade",
            properties -> new Item(properties.sword(ToolMaterial.WOOD, 2f, -2f)));
    public static final DeferredItem<Item> STONE_BLADE = ITEMS.registerItem("stone_blade",
            properties -> new Item(properties.sword(ToolMaterial.STONE, 2f, -2f)));
    public static final DeferredItem<Item> COPPER_BLADE = ITEMS.registerItem("copper_blade",
            properties -> new Item(properties.sword(ToolMaterial.COPPER, 2f, -2f)));
    public static final DeferredItem<Item> IRON_BLADE = ITEMS.registerItem("iron_blade",
            properties -> new Item(properties.sword(ToolMaterial.IRON, 2f, -2f)));
    public static final DeferredItem<Item> GOLD_BLADE = ITEMS.registerItem("gold_blade",
            properties -> new Item(properties.sword(ToolMaterial.GOLD, 2f, -2f)));
    public static final DeferredItem<Item> DIAMOND_BLADE = ITEMS.registerItem("diamond_blade",
            properties -> new Item(properties.sword(ToolMaterial.DIAMOND, 2f, -2f)));
    public static final DeferredItem<Item> NETHERITE_BLADE = ITEMS.registerItem("netherite_blade",
            properties -> new Item(properties.sword(ToolMaterial.NETHERITE, 2f, -2f)));


    public static final DeferredItem<Item> COPPER_SCYTHE = ITEMS.registerItem("copper_scythe",
            properties -> new Item(properties.sword(ToolMaterial.COPPER, 3.5f, -2.9f)));
    public static final DeferredItem<Item> IRON_SCYTHE = ITEMS.registerItem("iron_scythe",
            properties -> new Item(properties.sword(ToolMaterial.IRON, 4.0f, -2.9f)));
    public static final DeferredItem<Item> GOLDEN_SCYTHE = ITEMS.registerItem("golden_scythe",
            properties -> new Item(properties.sword(ToolMaterial.GOLD, 3.5f, -2.65f)));
    public static final DeferredItem<Item> DIAMOND_SCYTHE = ITEMS.registerItem("diamond_scythe",
            properties -> new Item(properties.sword(ToolMaterial.DIAMOND, 4.5f, -2.9f)));
    public static final DeferredItem<Item> NETHERITE_SCYTHE = ITEMS.registerItem("netherite_scythe",
            properties -> new Item(properties.fireResistant().sword(ToolMaterial.NETHERITE, 5.0f, -2.9f)));
    public static final DeferredItem<Item> BLACK_IRON_SCYTHE = ITEMS.registerItem("black_iron_scythe",
            properties -> new Item(properties.sword(AscToolTiers.BLACK_IRON, 4.3f, -3.0f)));
    public static final DeferredItem<Item> FROST_SILVER_SCYTHE = ITEMS.registerItem("frost_silver_scythe",
            properties -> new Item(properties.sword(AscToolTiers.FROST_SILVER, 4.1f, -2.6f)));
    public static final DeferredItem<Item> JADE_SCYTHE = ITEMS.registerItem("jade_scythe",
            properties -> new Item(properties.sword(AscToolTiers.JADE, 4.3f, -2.7f)));
    public static final DeferredItem<Item> SPIRITUAL_STONE_SCYTHE = ITEMS.registerItem("spiritual_stone_scythe",
            properties -> new Item(properties.sword(AscToolTiers.SPIRITUAL_STONE, 6.6f, -2.7f)));

    public static final DeferredItem<Item> CLOTH_FIST_WRAPS = ITEMS.registerItem("cloth_fist_wraps",
            properties -> new Item(properties.sword(ToolMaterial.WOOD, 2f, -1f)) {
                @Override
                public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
                    return enchantment.is(Enchantments.KNOCKBACK) || super.supportsEnchantment(stack, enchantment);
                }

                @Override
                public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
                    return enchantment.is(Enchantments.KNOCKBACK) || super.isPrimaryItemFor(stack, enchantment);
                }
            });


    //Chakrams
    public static final Map<ChakramTier, DeferredItem<Item>> CHAKRAMS =
            new EnumMap<>(ChakramTier.class);

    public static final DeferredItem<Item> COPPER_CHAKRAM =
            ITEMS.registerItem("copper_chakram",
                    p -> new ChakramItem(ChakramTier.COPPER,
                            ChakramItem.buildProperties(ChakramTier.COPPER)));
    public static final DeferredItem<Item> IRON_CHAKRAM =
            ITEMS.registerItem("iron_chakram",
                    p -> new ChakramItem(ChakramTier.IRON,
                            ChakramItem.buildProperties(ChakramTier.IRON)));
    public static final DeferredItem<Item> GOLDEN_CHAKRAM =
            ITEMS.registerItem("golden_chakram",
                    p -> new ChakramItem(ChakramTier.GOLDEN,
                            ChakramItem.buildProperties(ChakramTier.GOLDEN)));
    public static final DeferredItem<Item> DIAMOND_CHAKRAM =
            ITEMS.registerItem("diamond_chakram",
                    p -> new ChakramItem(ChakramTier.DIAMOND,
                            ChakramItem.buildProperties(ChakramTier.DIAMOND)));
    public static final DeferredItem<Item> NETHERITE_CHAKRAM =
            ITEMS.registerItem("netherite_chakram",
                    p -> new ChakramItem(ChakramTier.NETHERITE,
                            ChakramItem.buildProperties(ChakramTier.NETHERITE)));
    public static final DeferredItem<Item> BLACK_IRON_CHAKRAM =
            ITEMS.registerItem("black_iron_chakram",
                    p -> new ChakramItem(ChakramTier.BLACK_IRON,
                            ChakramItem.buildProperties(ChakramTier.BLACK_IRON)));
    public static final DeferredItem<Item> FROST_SILVER_CHAKRAM =
            ITEMS.registerItem("frost_silver_chakram",
                    p -> new ChakramItem(ChakramTier.FROST_SILVER,
                            ChakramItem.buildProperties(ChakramTier.FROST_SILVER)));
    public static final DeferredItem<Item> SPIRITUAL_STONE_CHAKRAM =
            ITEMS.registerItem("spiritual_stone_chakram",
                    p -> new ChakramItem(ChakramTier.SPIRITUAL_STONE,
                            ChakramItem.buildProperties(ChakramTier.SPIRITUAL_STONE)));

    static {
        CHAKRAMS.put(ChakramTier.COPPER, COPPER_CHAKRAM);
        CHAKRAMS.put(ChakramTier.IRON, IRON_CHAKRAM);
        CHAKRAMS.put(ChakramTier.GOLDEN, GOLDEN_CHAKRAM);
        CHAKRAMS.put(ChakramTier.DIAMOND, DIAMOND_CHAKRAM);
        CHAKRAMS.put(ChakramTier.NETHERITE, NETHERITE_CHAKRAM);
        CHAKRAMS.put(ChakramTier.BLACK_IRON, BLACK_IRON_CHAKRAM);
        CHAKRAMS.put(ChakramTier.FROST_SILVER, FROST_SILVER_CHAKRAM);
        CHAKRAMS.put(ChakramTier.SPIRITUAL_STONE, SPIRITUAL_STONE_CHAKRAM);

        Chakrams.bind(ChakramTier.COPPER, COPPER_CHAKRAM);
        Chakrams.bind(ChakramTier.IRON, IRON_CHAKRAM);
        Chakrams.bind(ChakramTier.GOLDEN, GOLDEN_CHAKRAM);
        Chakrams.bind(ChakramTier.DIAMOND, DIAMOND_CHAKRAM);
        Chakrams.bind(ChakramTier.NETHERITE, NETHERITE_CHAKRAM);
        Chakrams.bind(ChakramTier.BLACK_IRON, BLACK_IRON_CHAKRAM);
        Chakrams.bind(ChakramTier.FROST_SILVER, FROST_SILVER_CHAKRAM);
        Chakrams.bind(ChakramTier.SPIRITUAL_STONE, SPIRITUAL_STONE_CHAKRAM);
    }

    public static DeferredItem<Item> chakram(ChakramTier tier) {
        return CHAKRAMS.get(tier);
    }




    //Fluids
    public static final DeferredItem<Item> LIQUIFIED_SPIRITUAL_QI_BUCKET = ITEMS.registerItem("liquified_spiritual_qi_bucket",
            properties -> new BucketItem(AscFluids.LIQUIFIED_SPIRITUAL_QI_SOURCE.get(), properties.stacksTo(1).craftRemainder(Items.BUCKET)));



    //Artifacts
    public static final DeferredItem<Item> TABLET_OF_DESTRUCTION_HUMAN = ITEMS.register("tablet_of_destruction_human",
            () -> new TabletOfDestructionHuman(new Item.Properties()
                    .setId(RegistryHelper.key(Registries.ITEM, AscensionCraft.MOD_ID, "tablet_of_destruction_human"))));
    public static final DeferredItem<Item> TABLET_OF_DESTRUCTION_EARTH = ITEMS.register("tablet_of_destruction_earth",
            () -> new TabletOfDestructionEarth(new Item.Properties()
                    .setId(RegistryHelper.key(Registries.ITEM, AscensionCraft.MOD_ID, "tablet_of_destruction_earth"))));
    public static final DeferredItem<Item> TABLET_OF_DESTRUCTION_HEAVEN = ITEMS.register("tablet_of_destruction_heaven",
            () -> new TabletOfDestructionHeaven(new Item.Properties()
                    .setId(RegistryHelper.key(Registries.ITEM, AscensionCraft.MOD_ID, "tablet_of_destruction_heaven"))));
    public static final DeferredItem<Item> TABLET_OF_DESTRUCTION_ASCENDANT =
            ITEMS.register("tablet_of_destruction_ascendant",
                    () -> new TabletOfDestructionAscendant(new Item.Properties()
                            .setId(RegistryHelper.key(Registries.ITEM, AscensionCraft.MOD_ID, "tablet_of_destruction_ascendant"))));

    public static final DeferredItem<Item> SPATIAL_RUPTURE_TALISMAN_T1 = ITEMS.registerItem("spatial_rupture_talisman_t1",
            properties -> new SpatialRuptureTalisman(properties, SpatialRuptureTalisman.Tier.T1));
    public static final DeferredItem<Item> SPATIAL_RUPTURE_TALISMAN_T2 = ITEMS.registerItem("spatial_rupture_talisman_t2",
            properties -> new SpatialRuptureTalisman(properties, SpatialRuptureTalisman.Tier.T2));
    public static final DeferredItem<Item> SPATIAL_RUPTURE_TALISMAN_T3 = ITEMS.registerItem("spatial_rupture_talisman_t3",
            properties -> new SpatialRuptureTalisman(properties, SpatialRuptureTalisman.Tier.T3));
    public static final DeferredItem<Item> WORLD_AXIS_TALISMAN = ITEMS.registerItem("world_axis_talisman", WorldAxisTalisman::new);
    public static final DeferredItem<Item> SOULSTEAD_RETURN_TALISMAN = ITEMS.registerItem("soulstead_return_talisman", SoulsteadReturnTalisman::new);
    public static final DeferredItem<Item> VOID_MARKING_TALISMAN = ITEMS.registerItem("void_marking_talisman", VoidMarkingTalisman::new);
    public static final DeferredItem<Item> SOULBOUND_PACT_TALISMAN = ITEMS.registerItem("soulbound_pact_talisman", SoulboundPactTalisman::new);



    public static final DeferredItem<Item> JADE_BOTTLE = ITEMS.register("jade_bottle",
            () -> new JadeBottleItem(new Item.Properties()
                    .setId(RegistryHelper.key(Registries.ITEM, AscensionCraft.MOD_ID, "jade_bottle"))));

    // Pills
    public static final DeferredItem<Item> PROCEDURAL_PILL = ITEMS.registerItem("procedural_pill",
            properties -> new ProceduralPillItem(properties.stacksTo(16)));
    public static final DeferredItem<Item> PILL_RESIDUE = ITEMS.registerItem("pill_residue", PillResidueItem::new);



    //Ores
    public static final DeferredItem<Item> JADE = ITEMS.registerSimpleItem("jade");

    public static final DeferredItem<Item> RAW_BLACK_IRON = ITEMS.registerSimpleItem("raw_black_iron");
    public static final DeferredItem<Item> BLACK_IRON_NUGGET = ITEMS.registerSimpleItem("black_iron_nugget");
    public static final DeferredItem<Item> BLACK_IRON_INGOT = ITEMS.registerSimpleItem("black_iron_ingot");

    public static final DeferredItem<Item> RAW_FROST_SILVER = ITEMS.registerSimpleItem("raw_frost_silver");
    public static final DeferredItem<Item> FROST_SILVER_NUGGET = ITEMS.registerSimpleItem("frost_silver_nugget");
    public static final DeferredItem<Item> FROST_SILVER_INGOT = ITEMS.registerSimpleItem("frost_silver_ingot");


    public static final DeferredItem<Item> SPIRITUAL_STONE = ITEMS.register("spiritual_stone",
            () -> new Item(new Item.Properties().rarity(Rarity.EPIC).setId(RegistryHelper.key(Registries.ITEM, AscensionCraft.MOD_ID, "spiritual_stone"))));


    //Herbs Items
    public static final DeferredItem<Item> JADE_DEW_GRASS = ITEMS.registerItem("jade_dew_grass",
            properties -> new HerbItem(properties, ModHerbs.JADE_DEW_GRASS, () -> ModBlocks.JADE_DEW_GRASS_CROP.get()));
    public static final DeferredItem<Item> JADE_DEW_GRASS_SEEDS = ITEMS.registerItem("jade_dew_grass_seeds",
            properties -> new HerbItem.Seed(properties, () -> ModBlocks.JADE_DEW_GRASS_CROP.get()));


    public static final DeferredItem<Item> GINSENG = ITEMS.registerItem("ginseng",
            properties -> new HerbItem(properties.food(AscFoodProperties.GINSENG), ModHerbs.GINSENG, () -> ModBlocks.GINSENG_CROP.get()));
    public static final DeferredItem<Item> FIRE_GINSENG = ITEMS.registerItem("fire_ginseng",
            properties -> new HerbItem(properties.food(AscFoodProperties.GINSENG), ModHerbs.FIRE_GINSENG, () -> ModBlocks.FIRE_GINSENG_CROP.get()));
    public static final DeferredItem<Item> SNOW_GINSENG = ITEMS.registerItem("snow_ginseng",
            properties -> new HerbItem(properties.food(AscFoodProperties.GINSENG), ModHerbs.SNOW_GINSENG, () -> ModBlocks.SNOW_GINSENG_CROP.get()));
    public static final DeferredItem<Item> NINE_SUN_FIRE_ROOT = ITEMS.registerItem("nine_sun_fire_root",
            properties -> new HerbItem(properties.food(AscFoodProperties.GINSENG), ModHerbs.NINE_SUN_FIRE_ROOT, () -> ModBlocks.NINE_SUN_FIRE_ROOT_CROP.get()));
    public static final DeferredItem<Item> MOONWELL_JADE_LOTUS = ITEMS.registerItem("moonwell_jade_lotus",
            properties -> new HerbItem(properties.food(AscFoodProperties.ORCHID), ModHerbs.MOONWELL_JADE_LOTUS, () -> ModBlocks.MOONWELL_JADE_LOTUS_CROP.get()));
    public static final DeferredItem<Item> FROSTGLASS_LOTUS = ITEMS.registerItem("frostglass_lotus",
            properties -> new HerbItem(properties.food(AscFoodProperties.ORCHID), ModHerbs.FROSTGLASS_LOTUS));
    public static final DeferredItem<Item> WHITE_JADE_ORCHID = ITEMS.registerItem("white_jade_orchid",
            properties -> new HerbItem(properties.food(AscFoodProperties.ORCHID), ModHerbs.WHITE_JADE_ORCHID, () -> ModBlocks.WHITE_JADE_ORCHID_CROP.get()));


    public static final DeferredItem<Item> LINGZHI_MUSHROOM = ITEMS.registerItem("lingzhi_mushroom",
            properties -> new HerbItem(properties.food(AscFoodProperties.MUSHROOM), ModHerbs.LINGZHI_MUSHROOM));
    public static final DeferredItem<Item> BLOOD_LINGZHI_MUSHROOM = ITEMS.registerItem("blood_lingzhi_mushroom",
            properties -> new HerbItem(properties.food(AscFoodProperties.MUSHROOM), ModHerbs.BLOOD_LINGZHI_MUSHROOM));
    public static final DeferredItem<Item> PEACH = ITEMS.registerItem("peach",
            properties -> new HerbItem(properties.food(AscFoodProperties.PEACH), ModHerbs.PEACH));

    public static final DeferredItem<Item> HEAVENLY_THUNDER_PEACH = ITEMS.registerItem("heavenly_thunder_peach",
            properties -> new HerbItem(properties.food(AscFoodProperties.PEACH), ModHerbs.HEAVENLY_THUNDER_PEACH));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}

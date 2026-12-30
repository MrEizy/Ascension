package net.zic.ascension.datagen;

import com.geckolib.renderer.internal.GeckolibItemSpecialRenderer;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.color.item.Dye;
import net.minecraft.client.color.item.Constant;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.*;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.RangeSelectItemModel;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.item.properties.conditional.HasComponent;
import net.zic.ascension.common.item.components.AscensionComponents;
import net.minecraft.client.renderer.item.properties.conditional.IsUsingItem;
import net.minecraft.client.renderer.item.properties.conditional.HasComponent;
import net.zic.ascension.common.item.components.AscensionComponents;
import net.minecraft.client.renderer.item.properties.numeric.Count;
import net.minecraft.client.renderer.item.properties.numeric.UseDuration;
import net.minecraft.client.renderer.item.properties.select.DisplayContext;
import net.minecraft.client.renderer.item.properties.numeric.CompassAngle;
import net.minecraft.client.renderer.item.properties.numeric.CompassAngleState;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.client.alchemy.ProceduralPillTint;
import net.zic.ascension.common.blocks.ModBlocks;
import net.zic.ascension.common.blocks.crops.herbs.HerbCropBlock;
import net.zic.ascension.common.blocks.crops.herbs.LilyPadHerbCropBlock;
import net.zic.ascension.common.blocks.crops.herbs.PodHerbBlock;
import net.zic.ascension.common.blocks.custom.SpiritualStoneClusterBlock;
import net.zic.ascension.common.item.ModItems;
import net.zic.ascension.common.item.geckolibblockitems.AlchemyFurnaceItem;
import net.zic.ascension.common.item.weapons.ChakramTier;
import net.zic.ascension.datagen.model.AscSteleModels;
import org.jspecify.annotations.NullMarked;

import java.util.List;
import java.util.Optional;

@NullMarked
public class AscModelProvider extends ModelProvider {
    public AscModelProvider(PackOutput output) {
        super(output, AscensionCraft.MOD_ID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        AscSteleModels.register(blockModels);
        recorderModel(itemModels, ModItems.JADE_SLIP.get());
        recorderModel(itemModels, ModItems.MARROW_BONE.get());
        recorderModel(itemModels, ModItems.BLOOD_ESSENCE_VIAL.get());



        //Items
        Item tabletTexture = ModItems.TABLET_OF_DESTRUCTION_HUMAN.get();
        itemModels.generateFlatItem(ModItems.TABLET_OF_DESTRUCTION_HUMAN.get(), tabletTexture, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.TABLET_OF_DESTRUCTION_EARTH.get(), tabletTexture, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.TABLET_OF_DESTRUCTION_HEAVEN.get(), tabletTexture, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.TABLET_OF_DESTRUCTION_ASCENDANT.get(), tabletTexture, ModelTemplates.FLAT_ITEM);

        Item talismanTexture = ModItems.SPATIAL_RUPTURE_TALISMAN_T1.get();
        itemModels.generateFlatItem(ModItems.SPATIAL_RUPTURE_TALISMAN_T1.get(), talismanTexture, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.SPATIAL_RUPTURE_TALISMAN_T2.get(), talismanTexture, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.SPATIAL_RUPTURE_TALISMAN_T3.get(), talismanTexture, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.WORLD_AXIS_TALISMAN.get(), talismanTexture, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.SOULSTEAD_RETURN_TALISMAN.get(), talismanTexture, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.VOID_MARKING_TALISMAN.get(), talismanTexture, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.SOULBOUND_PACT_TALISMAN.get(), talismanTexture, ModelTemplates.FLAT_ITEM);





        itemModels.generateFlatItem(ModItems.DESOLATE_BONES.get(), ModelTemplates.FLAT_ITEM);

        itemModels.generateFlatItem(ModItems.JADE_BOTTLE.get(), ModelTemplates.FLAT_ITEM);
        qiCompassModel(itemModels, ModItems.QI_COMPASS.get());
        qiCompassModel(itemModels, ModItems.ADVANCED_QI_COMPASS.get());
        itemModels.generateFlatItem(ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.get(), ModelTemplates.FLAT_ITEM);


        //Items Tools & Weapons
        itemModels.generateFlatItem(ModItems.BLACK_IRON_SWORD.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.BLACK_IRON_BLADE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.BLACK_IRON_PICKAXE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.BLACK_IRON_SHOVEL.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.BLACK_IRON_AXE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.BLACK_IRON_HOE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateSpear(ModItems.BLACK_IRON_SPEAR.get());

        itemModels.generateFlatItem(ModItems.FROST_SILVER_SWORD.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.FROST_SILVER_BLADE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.FROST_SILVER_PICKAXE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.FROST_SILVER_SHOVEL.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.FROST_SILVER_AXE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.FROST_SILVER_HOE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateSpear(ModItems.FROST_SILVER_SPEAR.get());


        itemModels.generateFlatItem(ModItems.SPIRITUAL_STONE_SWORD.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.SPIRITUAL_STONE_BLADE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.SPIRITUAL_STONE_PICKAXE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.SPIRITUAL_STONE_SHOVEL.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.SPIRITUAL_STONE_AXE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.SPIRITUAL_STONE_HOE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateSpear(ModItems.SPIRITUAL_STONE_SPEAR.get());


        itemModels.generateFlatItem(ModItems.WOODEN_BLADE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.STONE_BLADE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.COPPER_BLADE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.IRON_BLADE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.GOLD_BLADE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.DIAMOND_BLADE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.NETHERITE_BLADE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);

        itemModels.itemModelOutput.accept(ModItems.CLOTH_FIST_WRAPS.get(), ItemModelUtils.tintedModel(
                Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "item/cloth_fist_wraps"), new Dye(-1)));

        scytheHandheldModel(itemModels);
        for (Item scythe : new Item[] {
                ModItems.COPPER_SCYTHE.get(),
                ModItems.IRON_SCYTHE.get(),
                ModItems.GOLDEN_SCYTHE.get(),
                ModItems.DIAMOND_SCYTHE.get(),
                ModItems.NETHERITE_SCYTHE.get(),
                ModItems.BLACK_IRON_SCYTHE.get(),
                ModItems.FROST_SILVER_SCYTHE.get(),
                ModItems.JADE_SCYTHE.get(),
                ModItems.SPIRITUAL_STONE_SCYTHE.get()
        }) {
            scytheModel(itemModels, scythe);
        }

        soulImplementModels(itemModels);

        // Chakrams
        itemModels.generateFlatItem(ModItems.COPPER_CHAKRAM.get(), ModelTemplates.FLAT_ITEM);
        chakram3dModel(itemModels, ChakramTier.COPPER);
        itemModels.generateFlatItem(ModItems.IRON_CHAKRAM.get(), ModelTemplates.FLAT_ITEM);
        chakram3dModel(itemModels, ChakramTier.IRON);
        itemModels.generateFlatItem(ModItems.GOLDEN_CHAKRAM.get(), ModelTemplates.FLAT_ITEM);
        chakram3dModel(itemModels, ChakramTier.GOLDEN);
        itemModels.generateFlatItem(ModItems.DIAMOND_CHAKRAM.get(), ModelTemplates.FLAT_ITEM);
        chakram3dModel(itemModels, ChakramTier.DIAMOND);
        itemModels.generateFlatItem(ModItems.NETHERITE_CHAKRAM.get(), ModelTemplates.FLAT_ITEM);
        chakram3dModel(itemModels, ChakramTier.NETHERITE);
        itemModels.generateFlatItem(ModItems.BLACK_IRON_CHAKRAM.get(), ModelTemplates.FLAT_ITEM);
        chakram3dModel(itemModels, ChakramTier.BLACK_IRON);
        itemModels.generateFlatItem(ModItems.FROST_SILVER_CHAKRAM.get(), ModelTemplates.FLAT_ITEM);
        chakram3dModel(itemModels, ChakramTier.FROST_SILVER);
        itemModels.generateFlatItem(ModItems.SPIRITUAL_STONE_CHAKRAM.get(), ModelTemplates.FLAT_ITEM);
        chakram3dModel(itemModels, ChakramTier.SPIRITUAL_STONE);

        // Pills
        proceduralPillModel(itemModels, ModItems.PROCEDURAL_PILL.get());
        pillItemModel(itemModels, ModItems.PILL_RESIDUE.get(), "pill_residue");

        //Key Items
        itemModels.generateFlatItem(ModItems.BLOODLINE_ESSENCE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.PHYSIQUE_ESSENCE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.TECHNIQUE_MANUAL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.STORM_WIND_SCRIPTURE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.STORM_LIGHTNING_SCRIPTURE.get(), ModelTemplates.FLAT_ITEM);

        itemModels.generateFlatItem(ModItems.TECHNIQUE_BINDER.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.TECHNIQUE_PAGE.get(), ModelTemplates.FLAT_ITEM);


        //Herb Items
        herbItemModel(itemModels, ModItems.JADE_DEW_GRASS.get());
        itemModels.generateFlatItem(ModItems.JADE_DEW_GRASS_SEEDS.get(), ModelTemplates.FLAT_ITEM);
        herbItemModel(itemModels, ModItems.GINSENG.get(), "ginseng");
        herbItemModel(itemModels, ModItems.FIRE_GINSENG.get(), "fire_ginseng");
        herbItemModel(itemModels, ModItems.SNOW_GINSENG.get(), "snow_ginseng");
        herbItemModel(itemModels, ModItems.MOONWELL_JADE_LOTUS.get());
        herbItemModel(itemModels, ModItems.FROSTGLASS_LOTUS.get());
        herbItemModel(itemModels, ModItems.LINGZHI_MUSHROOM.get());
        herbItemModel(itemModels, ModItems.BLOOD_LINGZHI_MUSHROOM.get());
        herbItemModel(itemModels, ModItems.WHITE_JADE_ORCHID.get());
        herbItemModel(itemModels, ModItems.PEACH.get());
        herbItemModel(itemModels, ModItems.HEAVENLY_THUNDER_PEACH.get());
        herbItemModel(itemModels, ModItems.NINE_SUN_FIRE_ROOT.get());


        //Herb Blocks
        herbBlockModelRotated(blockModels, ModBlocks.LINGZHI_MUSHROOM_B.get());
        herbBlockModelRotated(blockModels, ModBlocks.BLOOD_LINGZHI_MUSHROOM_B.get());
        cultivationSoilModel(blockModels);
        lotusPadSupportModel(blockModels);
        herbCutoutCropModel(blockModels, ModBlocks.JADE_DEW_GRASS_CROP.get());
        herbCutoutCropModel(blockModels, ModBlocks.GINSENG_CROP.get(), "ginseng");
        herbCutoutCropModel(blockModels, ModBlocks.FIRE_GINSENG_CROP.get(), "hundred_year_fire_ginseng");
        herbCutoutCropModel(blockModels, ModBlocks.SNOW_GINSENG_CROP.get(), "hundred_year_snow_ginseng");
        lilyPadHerbCropModel(blockModels, ModBlocks.MOONWELL_JADE_LOTUS_CROP.get(), "moonwell_jade_lotus", "frostglass_lotus");

        herbCutoutCropModel(blockModels, ModBlocks.NINE_SUN_FIRE_ROOT_CROP.get(), "nine_sun_root");
        herbCutoutCropModel(blockModels, ModBlocks.WHITE_JADE_ORCHID_CROP.get(), "white_jade_orchid");


        podHerbModel(blockModels, ModBlocks.PEACH_POD.get(), "peach");
        podHerbModel(blockModels, ModBlocks.HEAVENLY_THUNDER_PEACH_POD.get(), "heavenly_thunder_peach");

        //Ore Models
        itemModels.generateFlatItem(ModItems.JADE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.RAW_FROST_SILVER.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.FROST_SILVER_NUGGET.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.FROST_SILVER_INGOT.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.RAW_BLACK_IRON.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.BLACK_IRON_INGOT.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.BLACK_IRON_NUGGET.get(), ModelTemplates.FLAT_ITEM);

        //Stack sized item models
        stackCountItemModel(itemModels, ModItems.SPIRITUAL_STONE.get(), "_small",
                new StackTier(16, "_medium"),
                new StackTier(32, "_large"));

        stackCountItemModel(itemModels, ModItems.SPIRIT_STONE.get(), "_small",
                new StackTier(16, "_medium"),
                new StackTier(32, "_large"));



        //Fluids
        itemModels.generateFlatItem(ModItems.LIQUIFIED_SPIRITUAL_QI_BUCKET.get(), ModelTemplates.FLAT_ITEM);




        //Trees
        blockModels.family(ModBlocks.PEACH_PLANKS.get()).generateFor(AscBlockFamilies.PEACH_PLANKS);
        blockModels.woodProvider(ModBlocks.PEACH_LOG.get()).logWithHorizontal(ModBlocks.PEACH_LOG.get()).wood(ModBlocks.PEACH_WOOD.get());
        blockModels.woodProvider(ModBlocks.STRIPPED_PEACH_LOG.get()).logWithHorizontal(ModBlocks.STRIPPED_PEACH_LOG.get()).wood(ModBlocks.STRIPPED_PEACH_WOOD.get());

        blockModels.createTintedLeaves(ModBlocks.PEACH_LEAVES.get(), TexturedModel.LEAVES, -12012255);
        blockModels.createPlantWithDefaultItem(ModBlocks.PEACH_SAPLING.get(), ModBlocks.POTTED_PEACH_SAPLING.get(), BlockModelGenerators.PlantType.TINTED);

        blockModels.family(ModBlocks.IRONWOOD_PLANKS.get()).generateFor(AscBlockFamilies.IRONWOOD_PLANKS);
        blockModels.woodProvider(ModBlocks.IRONWOOD_LOG.get()).logWithHorizontal(ModBlocks.IRONWOOD_LOG.get()).wood(ModBlocks.IRONWOOD_WOOD.get());
        blockModels.woodProvider(ModBlocks.STRIPPED_IRONWOOD_LOG.get()).logWithHorizontal(ModBlocks.STRIPPED_IRONWOOD_LOG.get()).wood(ModBlocks.STRIPPED_IRONWOOD_WOOD.get());
        blockModels.createTrivialBlock(ModBlocks.IRONWOOD_LEAVES.get(), TexturedModel.LEAVES);
        blockModels.createCrossBlockWithDefaultItem(ModBlocks.IRONWOOD_SAPLING.get(), BlockModelGenerators.PlantType.NOT_TINTED);






        //Blocks
        blockModels.createTrivialCube(ModBlocks.JADE_ORE.get());
        blockModels.createTrivialCube(ModBlocks.JADE_BLOCK.get());
        blockModels.createTrivialCube(ModBlocks.FROST_SILVER_ORE.get());
        blockModels.createTrivialCube(ModBlocks.FROST_SILVER_BLOCK.get());
        blockModels.createTrivialCube(ModBlocks.BLACK_IRON_ORE.get());
        blockModels.createTrivialCube(ModBlocks.BLACK_IRON_BLOCK.get());
        vanillaBlockModel(blockModels, ModBlocks.AUCTION_HOUSE_CORE.get(), "block/chiseled_deepslate");
        vanillaBlockModel(blockModels, ModBlocks.AUCTION_BIDDER.get(), "block/polished_blackstone_bricks");
        blockModels.createTrivialCube(ModBlocks.SPIRIT_VEIN.get());

        //Cushions
        ModBlocks.CUSHIONS.forEach(cushion -> blockModels.createNonTemplateModelBlock(cushion.get()));


        itemModels.itemModelOutput.accept(ModBlocks.ALCHEMY_FURNACE.get().asItem(),
                new SpecialModelWrapper.Unbaked(
                        AscensionCraft.prefix("item/alchemy_furnace"),
                        Optional.empty(),
                        new GeckolibItemSpecialRenderer.Unbaked<AlchemyFurnaceItem>()
                ));


        itemModels.itemModelOutput.accept(ModBlocks.INSIGHT_ALCHEMY_FURNACE.get().asItem(),
                new SpecialModelWrapper.Unbaked(
                        AscensionCraft.prefix("item/alchemy_furnace"),
                        Optional.empty(),
                        new GeckolibItemSpecialRenderer.Unbaked<AlchemyFurnaceItem>()
                ));

        //Block Entities
        fermentingBarrelModel(blockModels);
        spiritualStoneClusterModel(blockModels);
        spiritualStoneClusterModel2(blockModels);
        blockModels.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(ModBlocks.ALCHEMY_FURNACE.get(),
                        BlockModelGenerators.plainVariant(AscensionCraft.prefix("block/alchemy_furnace")))
                        .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(ModBlocks.INSIGHT_ALCHEMY_FURNACE.get(),
                        BlockModelGenerators.plainVariant(AscensionCraft.prefix("block/alchemy_furnace")))
                        .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));

        //Fluids
        blockModels.createNonTemplateModelBlock(ModBlocks.LIQUIFIED_SPIRITUAL_QI_BLOCK.get());

        //Spawn Eggs
        itemModels.generateFlatItem(ModItems.TREASURE_RAT_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.MALE_CULTIVATOR_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.FEMALE_CULTIVATOR_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.SECT_ELDER_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.SECT_MASTER_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.YOUNG_MASTER_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
    }



    private void qiCompassModel(ItemModelGenerators itemModels, Item item) {
        String itemPath = BuiltInRegistries.ITEM.getKey(item).getPath();
        Material face = new Material(AscensionCraft.prefix("item/compass/" + itemPath));
        ItemModel.Unbaked[] frames = new ItemModel.Unbaked[32];
        for (int frame = 0; frame < frames.length; frame++) {
            String suffix = frame < 10 ? "0" + frame : Integer.toString(frame);
            Identifier model = ModelTemplates.TWO_LAYERED_ITEM.create(
                    AscensionCraft.prefix("item/" + itemPath + "_" + suffix),
                    new TextureMapping().put(TextureSlot.LAYER0, face)
                            .put(TextureSlot.LAYER1, new Material(AscensionCraft.prefix("item/compass/needle_" + suffix))),
                    itemModels.modelOutput);
            frames[frame] = ItemModelUtils.plainModel(model);
        }

        RangeSelectItemModel.Entry[] entries = new RangeSelectItemModel.Entry[33];
        entries[0] = ItemModelUtils.override(frames[16], 0.0f);
        for (int i = 1; i <= 32; i++) {
            entries[i] = ItemModelUtils.override(frames[(16 + i) % 32], i - 0.5f);
        }
        itemModels.itemModelOutput.accept(item, ItemModelUtils.rangeSelect(
                new CompassAngle(true, CompassAngleState.CompassTarget.LODESTONE),
                32.0f, frames[16], entries));
    }

    private void recorderModel(ItemModelGenerators itemModels, Item item) {
        String itemPath = BuiltInRegistries.ITEM.getKey(item).getPath();
        itemModels.itemModelOutput.accept(item, ItemModelUtils.conditional(
                new HasComponent(AscensionComponents.REGISTRY_ID_HOLDER.get(), false),
                flatTierModel(itemModels, itemPath, "_recorded"),
                flatTierModel(itemModels, itemPath, "")));
    }

    @SuppressWarnings("SameParameterValue")
    private void stackCountItemModel(ItemModelGenerators itemModels, Item item, String fallbackSuffix, StackTier... tiers) {
        String itemPath = BuiltInRegistries.ITEM.getKey(item).getPath();
        ItemModel.Unbaked fallback = flatTierModel(itemModels, itemPath, fallbackSuffix);

        RangeSelectItemModel.Entry[] overrides = new RangeSelectItemModel.Entry[tiers.length];
        for (int i = 0; i < tiers.length; i++) {
            ItemModel.Unbaked tierModel = flatTierModel(itemModels, itemPath, tiers[i].suffix());
            overrides[i] = ItemModelUtils.override(tierModel, tiers[i].threshold());
        }

        itemModels.itemModelOutput.accept(item,
                ItemModelUtils.rangeSelect(new Count(false), 1.0f, fallback, overrides));
    }


    private ItemModel.Unbaked flatTierModel(ItemModelGenerators itemModels, String itemPath, String suffix) {
        Identifier model = ModelTemplates.FLAT_ITEM.create(
                Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "item/" + itemPath + suffix),
                TextureMapping.layer0(new Material(Identifier.fromNamespaceAndPath(
                        AscensionCraft.MOD_ID, "item/" + itemPath + suffix))),
                itemModels.modelOutput);
        return ItemModelUtils.plainModel(model);
    }


    private record StackTier(float threshold, String suffix) {}

    private void spiritualStoneClusterModel(BlockModelGenerators blockModels) {
        Block block = ModBlocks.SPIRITUAL_STONE_CLUSTER.get();
        Identifier model = Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "block/spiritual_stone_cluster");
        MultiVariant base = BlockModelGenerators.plainVariant(model);

        blockModels.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(block, base)
                        .with(PropertyDispatch.modify(SpiritualStoneClusterBlock.FACING)
                                .select(Direction.UP, BlockModelGenerators.NOP)
                                .select(Direction.DOWN, BlockModelGenerators.X_ROT_180)
                                .select(Direction.NORTH, BlockModelGenerators.X_ROT_90)
                                .select(Direction.SOUTH, BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_180))
                                .select(Direction.EAST, BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_90))
                                .select(Direction.WEST, BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_270))));

        blockModels.registerSimpleItemModel(block, model);
    }

    private void spiritualStoneClusterModel2(BlockModelGenerators blockModels) {
        Block block = ModBlocks.SPIRIT_STONE_CLUSTER.get();
        Identifier model = Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "block/spiritual_stone_cluster");
        MultiVariant base = BlockModelGenerators.plainVariant(model);

        blockModels.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(block, base)
                        .with(PropertyDispatch.modify(SpiritualStoneClusterBlock.FACING)
                                .select(Direction.UP, BlockModelGenerators.NOP)
                                .select(Direction.DOWN, BlockModelGenerators.X_ROT_180)
                                .select(Direction.NORTH, BlockModelGenerators.X_ROT_90)
                                .select(Direction.SOUTH, BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_180))
                                .select(Direction.EAST, BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_90))
                                .select(Direction.WEST, BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_270))));

        blockModels.registerSimpleItemModel(block, model);
    }

    private void podHerbModel(BlockModelGenerators blockModels, PodHerbBlock block, String texturePath) {
        int growthStages = block.definition().growthStages();
        Identifier[] stageModels = new Identifier[growthStages];

        for (int visualStage = 0; visualStage < growthStages; visualStage++) {
            stageModels[visualStage] = Identifier.fromNamespaceAndPath(
                    AscensionCraft.MOD_ID,
                    "block/herbs/" + texturePath + "_stage_" + visualStage
            );
        }

        MultiPartGenerator blockState = MultiPartGenerator.multiPart(block);

        for (int stage = 0; stage <= PodHerbBlock.MAX_STAGE; stage++) {
            int visualStage = Math.min(stage, block.definition().maxGrowthStage());
            MultiVariant base = BlockModelGenerators.plainVariant(stageModels[visualStage]);

            blockState.with(
                    BlockModelGenerators.condition()
                            .term(PodHerbBlock.STAGE, stage)
                            .term(PodHerbBlock.FACING, Direction.NORTH),
                    base);
            blockState.with(
                    BlockModelGenerators.condition()
                            .term(PodHerbBlock.STAGE, stage)
                            .term(PodHerbBlock.FACING, Direction.EAST),
                    base.with(BlockModelGenerators.Y_ROT_90));
            blockState.with(
                    BlockModelGenerators.condition()
                            .term(PodHerbBlock.STAGE, stage)
                            .term(PodHerbBlock.FACING, Direction.SOUTH),
                    base.with(BlockModelGenerators.Y_ROT_180));
            blockState.with(
                    BlockModelGenerators.condition()
                            .term(PodHerbBlock.STAGE, stage)
                            .term(PodHerbBlock.FACING, Direction.WEST),
                    base.with(BlockModelGenerators.Y_ROT_270));
        }

        blockModels.blockStateOutput.accept(blockState);

        blockModels.registerSimpleItemModel(block, stageModels[3]);
    }

    private void fermentingBarrelModel(BlockModelGenerators blockModels) {
        Block block = ModBlocks.FERMENTING_BARREL.get();
        String path = "block/fermenting_barrel";

        Material top = new Material(Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, path + "_top"));
        Material bottom = new Material(Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, path + "_bottom"));
        Material side = new Material(Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, path + "_side"));

        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, top)
                .put(TextureSlot.BOTTOM, bottom);

        Identifier model = ModelTemplates.CUBE_BOTTOM_TOP.create(
                ModelLocationUtils.getModelLocation(block),
                textures,
                blockModels.modelOutput);

        MultiVariant baseVariant = BlockModelGenerators.plainVariant(model);

        blockModels.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(block, baseVariant)
                        .with(PropertyDispatch.modify(DirectionalBlock.FACING)
                                .select(Direction.UP, BlockModelGenerators.NOP)
                                .select(Direction.DOWN, BlockModelGenerators.X_ROT_180)
                                .select(Direction.NORTH, BlockModelGenerators.X_ROT_90)
                                .select(Direction.SOUTH, BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_180))
                                .select(Direction.EAST, BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_90))
                                .select(Direction.WEST, BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_270))));

        blockModels.registerSimpleItemModel(block, model);
    }


    private void vanillaBlockModel(BlockModelGenerators blockModels, Block block, String vanillaModelPath) {
        Identifier model = Identifier.fromNamespaceAndPath("minecraft", vanillaModelPath);
        blockModels.blockStateOutput.accept(
                BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model))
        );
        blockModels.registerSimpleItemModel(block, model);
    }

    private void cultivationSoilModel(BlockModelGenerators blockModels) {
        Block block = ModBlocks.CULTIVATION_SOIL.get();
        Identifier farmlandModel = Identifier.fromNamespaceAndPath("minecraft", "block/farmland");
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(farmlandModel)));
        blockModels.registerSimpleItemModel(block, farmlandModel);
    }

    private void lotusPadSupportModel(BlockModelGenerators blockModels) {
        Block block = ModBlocks.LOTUS_PAD_SUPPORT.get();
        Material lilyPadTexture = new Material(Identifier.fromNamespaceAndPath("minecraft", "block/lily_pad"));

        ModelTemplate template = ExtendedModelTemplateBuilder.builder()
                .requiredTextureSlot(TextureSlot.ALL)
                .ambientOcclusion(false)
                .element(element -> element
                        .from(1.0F, 15.0F, 1.0F)
                        .to(15.0F, 15.75F, 15.0F)
                        .face(Direction.DOWN, face -> face
                                .texture(TextureSlot.ALL)
                                .uvs(1.0F, 1.0F, 15.0F, 15.0F)
                                .tintindex(0))
                        .face(Direction.UP, face -> face
                                .texture(TextureSlot.ALL)
                                .uvs(1.0F, 1.0F, 15.0F, 15.0F)
                                .tintindex(0))
                        .face(Direction.NORTH, face -> face
                                .texture(TextureSlot.ALL)
                                .uvs(1.0F, 15.0F, 15.0F, 15.75F)
                                .tintindex(0))
                        .face(Direction.SOUTH, face -> face
                                .texture(TextureSlot.ALL)
                                .uvs(1.0F, 15.0F, 15.0F, 15.75F)
                                .tintindex(0))
                        .face(Direction.WEST, face -> face
                                .texture(TextureSlot.ALL)
                                .uvs(1.0F, 15.0F, 15.0F, 15.75F)
                                .tintindex(0))
                        .face(Direction.EAST, face -> face
                                .texture(TextureSlot.ALL)
                                .uvs(1.0F, 15.0F, 15.0F, 15.75F)
                                .tintindex(0)))
                .build();

        Identifier model = template.create(ModelLocationUtils.getModelLocation(block), TextureMapping.cube(lilyPadTexture), blockModels.modelOutput);
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
    }


    private void herbCutoutCropModel(BlockModelGenerators blockModels, HerbCropBlock block) {
        herbCutoutCropModel(blockModels, block, block.definition().id().getPath());
    }

    private void herbCutoutCropModel(BlockModelGenerators blockModels, HerbCropBlock block, String texturePath) {
        int growthStages = block.definition().growthStages();
        Identifier[] stageModels = new Identifier[growthStages];
        String herbPath = block.definition().id().getPath();

        for (int visualStage = 0; visualStage < growthStages; visualStage++) {
            Identifier model = Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "block/herbs/" + herbPath + "_stage" + visualStage);
            Material texture = new Material(Identifier.fromNamespaceAndPath(
                    AscensionCraft.MOD_ID,
                    "block/herbs/" + texturePath + "_stage" + visualStage
            ));
            stageModels[visualStage] = ModelTemplates.CROP.create(
                    model,
                    TextureMapping.crop(texture),
                    blockModels.modelOutput
            );
        }

        MultiPartGenerator blockState = MultiPartGenerator.multiPart(block);

        for (int stage = 0; stage <= HerbCropBlock.MAX_STAGE; stage++) {
            int visualStage = Math.min(stage, block.definition().maxGrowthStage());
            blockState.with(
                    BlockModelGenerators.condition().term(HerbCropBlock.STAGE, stage),
                    BlockModelGenerators.plainVariant(stageModels[visualStage])
            );
        }

        blockModels.blockStateOutput.accept(blockState);
    }

    @SuppressWarnings("SameParameterValue")
    private void lilyPadHerbCropModel(BlockModelGenerators blockModels, LilyPadHerbCropBlock block, String texturePath, String rareTexturePath) {
        int growthStages = block.definition().growthStages();
        Identifier[] stageModels = new Identifier[growthStages];
        String herbPath = block.definition().id().getPath();

        for (int visualStage = 0; visualStage < growthStages; visualStage++) {
            Identifier model = Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "block/herbs/" + herbPath + "_stage" + visualStage);
            Material texture = new Material(Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "block/herbs/" + texturePath + "_stage" + visualStage));
            stageModels[visualStage] = ModelTemplates.CROSS.create(model, TextureMapping.cross(texture), blockModels.modelOutput);
        }

        int matureStage = block.definition().maxGrowthStage();
        Identifier rareModel = Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "block/herbs/" + rareTexturePath + "_stage" + matureStage);
        Material rareTexture = new Material(Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "block/herbs/" + rareTexturePath + "_stage" + matureStage));
        ModelTemplates.CROSS.create(rareModel, TextureMapping.cross(rareTexture), blockModels.modelOutput);

        MultiPartGenerator blockState = MultiPartGenerator.multiPart(block);

        for (int stage = 0; stage <= HerbCropBlock.MAX_STAGE; stage++) {
            int visualStage = Math.min(stage, matureStage);

            blockState.with(
                    BlockModelGenerators.condition().term(HerbCropBlock.STAGE, stage).term(LilyPadHerbCropBlock.RARE_VARIANT, false),
                    BlockModelGenerators.plainVariant(stageModels[visualStage])
            );
            blockState.with(
                    BlockModelGenerators.condition().term(HerbCropBlock.STAGE, stage).term(LilyPadHerbCropBlock.RARE_VARIANT, true),
                    BlockModelGenerators.plainVariant(stage >= matureStage ? rareModel : stageModels[visualStage])
            );
        }

        blockModels.blockStateOutput.accept(blockState);
    }

    // Imma be fr, this took a while to find 'cause I got lost in the neoforge documentation...
    private void soulImplementModels(ItemModelGenerators itemModels) {
        for (String form : List.of("sword", "blade", "axe", "mace", "fist")) {
            soulImplementItem(itemModels, form, soulImplementModel(itemModels, form, ModelTemplates.FLAT_HANDHELD_ITEM));
        }

        ModelTemplate scytheTemplate = ExtendedModelTemplateBuilder.builder()
                .parent(AscensionCraft.prefix("item/handheld_scythe"))
                .requiredTextureSlot(TextureSlot.LAYER0)
                .build();
        soulImplementItem(itemModels, "scythe", soulImplementModel(itemModels, "scythe", scytheTemplate));

        ModelTemplate spearTemplate = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.fromNamespaceAndPath("minecraft", "item/spear_in_hand"))
                .requiredTextureSlot(TextureSlot.LAYER0)
                .build();
        ItemModel.Unbaked spear = soulImplementModel(itemModels, "spear", ModelTemplates.FLAT_ITEM);
        ItemModel.Unbaked spearInHand = soulImplementModel(itemModels, "spear_in_hand", spearTemplate);
        soulImplementItem(itemModels, "spear", ItemModelUtils.select(new DisplayContext(), spearInHand,
                List.of(ItemModelUtils.when(List.of(ItemDisplayContext.GUI, ItemDisplayContext.GROUND,
                        ItemDisplayContext.FIXED, ItemDisplayContext.ON_SHELF), spear))));

        ModelTemplate bowTemplate = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.fromNamespaceAndPath("minecraft", "item/bow"))
                .requiredTextureSlot(TextureSlot.LAYER0)
                .build();
        ItemModel.Unbaked bow = soulImplementModel(itemModels, "bow", bowTemplate);
        ItemModel.Unbaked pulling0 = soulImplementModel(itemModels, "bow_pulling_0", bowTemplate);
        ItemModel.Unbaked pulling1 = soulImplementModel(itemModels, "bow_pulling_1", bowTemplate);
        ItemModel.Unbaked pulling2 = soulImplementModel(itemModels, "bow_pulling_2", bowTemplate);
        soulImplementItem(itemModels, "bow", ItemModelUtils.conditional(new IsUsingItem(),
                ItemModelUtils.rangeSelect(new UseDuration(false), 0.05F, pulling0,
                        ItemModelUtils.override(pulling1, 0.65F), ItemModelUtils.override(pulling2, 0.9F)), bow));
    }

    private ItemModel.Unbaked soulImplementModel(ItemModelGenerators itemModels, String form, ModelTemplate template) {
        Identifier model = AscensionCraft.prefix("item/soul_implement/" + form);
        return ItemModelUtils.plainModel(template.create(model,
                TextureMapping.layer0(new Material(model)), itemModels.modelOutput));
    }

    private void soulImplementItem(ItemModelGenerators itemModels, String form, ItemModel.Unbaked model) {
        itemModels.itemModelOutput.register(AscensionCraft.prefix("soul_implement/" + form),
                new ClientItem(model, ClientItem.Properties.DEFAULT, null));
    }

    private void scytheHandheldModel(ItemModelGenerators itemModels) {
        ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.fromNamespaceAndPath("minecraft", "item/generated"))
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, transform -> transform
                        .rotation(0, -90, -3)
                        .translation(0, 5.71F, 9.61F)
                        .scale(1.2F, 1.2F, 1))
                .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND, transform -> transform
                        .rotation(0, 90, 3)
                        .translation(0, 5.71F, 9.61F)
                        .scale(1.2F, 1.2F, 1))
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, transform -> transform
                        .rotation(-8, -65, 30)
                        .translation(1.52F, 3.39F, -3.38F)
                        .scale(1.1F, 1.1F, 0.68F))
                .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND, transform -> transform
                        .rotation(-8, 115, -30)
                        .translation(1.52F, 3.39F, -3.38F)
                        .scale(1.1F, 1.1F, 0.68F))
                .build()
                .create(Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "item/handheld_scythe"),
                        new TextureMapping(), itemModels.modelOutput);
    }

    private void scytheModel(ItemModelGenerators itemModels, Item item) {
        String name = BuiltInRegistries.ITEM.getKey(item).getPath();
        Identifier model = Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "item/" + name);
        ModelTemplate template = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "item/handheld_scythe"))
                .requiredTextureSlot(TextureSlot.LAYER0)
                .build();
        template.create(model, new TextureMapping().put(TextureSlot.LAYER0,
                new Material(Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "item/scythes/" + name))),
                itemModels.modelOutput);
        itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(model),
                new ClientItem.Properties(true, false, 1.95F));
    }

    private void chakram3dModel(ItemModelGenerators itemModels, ChakramTier tier) {
        String itemPath = tier.itemName();          // e.g. "copper_chakram"
        Identifier modelId = Identifier.fromNamespaceAndPath(
                AscensionCraft.MOD_ID, "item/" + itemPath + "_3d");
        Identifier parentId = Identifier.fromNamespaceAndPath(
                AscensionCraft.MOD_ID, "item/chakram_3d");
        Material discTexture = new Material(Identifier.fromNamespaceAndPath(
                AscensionCraft.MOD_ID, "item/" + itemPath));

        ModelTemplate template = ExtendedModelTemplateBuilder.builder()
                .parent(parentId)
                .requiredTextureSlot(TextureSlot.LAYER0)
                .build();

        template.create(
                modelId,
                new TextureMapping().put(TextureSlot.LAYER0, discTexture),
                itemModels.modelOutput);
    }


    private void proceduralPillModel(ItemModelGenerators itemModels, Item item) {
        Identifier model = ModelTemplates.TWO_LAYERED_ITEM.create(
                ModelLocationUtils.getModelLocation(item),
                new TextureMapping()
                        .put(TextureSlot.LAYER0, new Material(AscensionCraft.prefix("item/pills/procedural_pill_paper")))
                        .put(TextureSlot.LAYER1, new Material(AscensionCraft.prefix("item/pills/procedural_pill_overlay"))),
                itemModels.modelOutput);
        itemModels.itemModelOutput.accept(item, ItemModelUtils.tintedModel(model,
                new Constant(0xFFFFFF), new ProceduralPillTint()));
    }

    private void pillItemModel(ItemModelGenerators itemModels, Item item, String texturePath) {
        Identifier model = ModelTemplates.FLAT_ITEM.create(
                ModelLocationUtils.getModelLocation(item),
                TextureMapping.layer0(new Material(Identifier.fromNamespaceAndPath(
                        AscensionCraft.MOD_ID,
                        "item/pills/" + texturePath
                ))),
                itemModels.modelOutput);
        itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
    }

    private void herbItemModel(ItemModelGenerators itemModels, Item item) {
        herbItemModel(itemModels, item, BuiltInRegistries.ITEM.getKey(item).getPath());
    }

    private void herbItemModel(ItemModelGenerators itemModels, Item item, String texturePath) {
        Identifier model = ModelTemplates.FLAT_ITEM.create(
                ModelLocationUtils.getModelLocation(item),
                TextureMapping.layer0(new Material(Identifier.fromNamespaceAndPath(
                        AscensionCraft.MOD_ID,
                        "item/herbs/" + texturePath
                ))),
                itemModels.modelOutput);
        itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
    }

    private void herbBlockModelRotated(BlockModelGenerators blockModels, Block block) {
        Identifier model = herbBlockLocation(block);
        blockModels.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
                        .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(block, model);
    }

    private Identifier herbBlockLocation(Block block) {
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        return Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "block/herbs/" + name);
    }
}
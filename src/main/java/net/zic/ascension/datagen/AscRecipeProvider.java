package net.zic.ascension.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.zic.ascension.common.item.components.AscensionComponents;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.DyeRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.blocks.ModBlocks;
import net.zic.ascension.common.item.ModItems;
import org.jspecify.annotations.NullMarked;

import java.util.List;
import java.util.concurrent.CompletableFuture;


@NullMarked
public class AscRecipeProvider extends RecipeProvider {
    public AscRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    public static class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
            super(packOutput, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new AscRecipeProvider(registries, output);
        }

        @Override
        public String getName() {
            return "Ascension Recipes";
        }
    }

    @Override
    protected void buildRecipes() {


        shapeless(RecipeCategory.MISC, new ItemStackTemplate(ModItems.TECHNIQUE_MANUAL.get(),
                DataComponentPatch.builder().set(AscensionComponents.REGISTRY_ID_HOLDER.get(),
                        AscensionCraft.prefix("3_heaven/storm_gods_dance")).build()))
                .requires(ModItems.STORM_WIND_SCRIPTURE.get())
                .requires(ModItems.STORM_LIGHTNING_SCRIPTURE.get())
                .unlockedBy(getHasName(ModItems.STORM_WIND_SCRIPTURE.get()), has(ModItems.STORM_WIND_SCRIPTURE.get()))
                .unlockedBy(getHasName(ModItems.STORM_LIGHTNING_SCRIPTURE.get()), has(ModItems.STORM_LIGHTNING_SCRIPTURE.get()))
                .save(output, "ascension:shapeless/storm_gods_dance");

        //Trees
        generateRecipes(AscBlockFamilies.IRONWOOD_PLANKS, FeatureFlags.VANILLA_SET);
        woodFromLogs(ModBlocks.IRONWOOD_WOOD.get(), ModBlocks.IRONWOOD_LOG.get());
        woodFromLogs(ModBlocks.STRIPPED_IRONWOOD_WOOD.get(), ModBlocks.STRIPPED_IRONWOOD_LOG.get());
        for (ItemLike log : List.of(ModBlocks.IRONWOOD_LOG.get(), ModBlocks.IRONWOOD_WOOD.get(),
                ModBlocks.STRIPPED_IRONWOOD_LOG.get(), ModBlocks.STRIPPED_IRONWOOD_WOOD.get())) {
            shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.IRONWOOD_PLANKS.get(), 4)
                    .requires(log)
                    .unlockedBy(getHasName(log), has(log))
                    .group("planks")
                    .save(output, "ascension:shapeless/ironwood_planks_from_" + getItemName(log));
        }
        generateRecipes(AscBlockFamilies.PEACH_PLANKS, FeatureFlags.VANILLA_SET);
        woodFromLogs(ModBlocks.PEACH_WOOD.get(), ModBlocks.PEACH_LOG.get());
        woodFromLogs(ModBlocks.STRIPPED_PEACH_WOOD.get(), ModBlocks.STRIPPED_PEACH_LOG.get());
        for (ItemLike log : List.of(ModBlocks.PEACH_LOG.get(), ModBlocks.PEACH_WOOD.get(),
                ModBlocks.STRIPPED_PEACH_LOG.get(), ModBlocks.STRIPPED_PEACH_WOOD.get())) {
            shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.PEACH_PLANKS.get(), 4)
                    .requires(log)
                    .unlockedBy(getHasName(log), has(log))
                    .group("planks")
                    .save(output, "ascension:shapeless/peach_planks_from_" + getItemName(log));
        }


        //Cushions
        List<ItemLike> cushionWools = List.of(Blocks.WHITE_WOOL, Blocks.LIGHT_GRAY_WOOL, Blocks.GRAY_WOOL,
                Blocks.BLACK_WOOL, Blocks.BROWN_WOOL, Blocks.RED_WOOL, Blocks.ORANGE_WOOL, Blocks.YELLOW_WOOL,
                Blocks.LIME_WOOL, Blocks.GREEN_WOOL, Blocks.CYAN_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.BLUE_WOOL,
                Blocks.PURPLE_WOOL, Blocks.MAGENTA_WOOL, Blocks.PINK_WOOL);
        for (int i = 0; i < ModBlocks.CUSHIONS.size(); i++) {
            ItemLike cushion = ModBlocks.CUSHIONS.get(i).get();
            ItemLike wool = cushionWools.get(i);
            shaped(RecipeCategory.DECORATIONS, cushion)
                    .pattern("EEE")
                    .pattern("EWE")
                    .define('W', ItemTags.PLANKS)
                    .define('E', wool)
                    .unlockedBy(getHasName(wool), has(wool))
                    .group("cushion")
                    .save(output, "ascension:shaped/" + getItemName(cushion));
        }


        //Ores
        List<ItemLike> JADE_SMELTABLES = List.of(ModBlocks.JADE_ORE.get());
        oreSmelting(JADE_SMELTABLES, RecipeCategory.MISC, CookingBookCategory.MISC, ModItems.JADE.get(), 0.25f, 200, "jade");
        oreBlasting(JADE_SMELTABLES, RecipeCategory.MISC, CookingBookCategory.MISC, ModItems.JADE.get(), 0.25f, 100, "jade");
        shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.JADE_BLOCK.get())
                .pattern("AAA")
                .pattern("AAA")
                .pattern("AAA")
                .define('A', ModItems.JADE.get())
                .unlockedBy(getHasName(ModItems.JADE.get()), has(ModItems.JADE))
                .group("jade_block")
                .save(output, "ascension:shaped/jade_block_from_jade");
        shapeless(RecipeCategory.MISC, ModItems.JADE.get(), 9)
                .requires(ModBlocks.JADE_BLOCK)
                .unlockedBy(getHasName(ModBlocks.JADE_BLOCK.get()), has(ModBlocks.JADE_BLOCK))
                .group("jade")
                .save(output, "ascension:shapeless/jade_from_block");
        List<ItemLike> FROST_SILVER_SMELTABLES = List.of(ModBlocks.FROST_SILVER_ORE.get(), ModItems.RAW_FROST_SILVER.get());
        oreSmelting(FROST_SILVER_SMELTABLES, RecipeCategory.MISC, CookingBookCategory.MISC, ModItems.FROST_SILVER_INGOT.get(), 0.25f, 200, "frost_silver");
        oreBlasting(FROST_SILVER_SMELTABLES, RecipeCategory.MISC, CookingBookCategory.MISC, ModItems.FROST_SILVER_INGOT.get(), 0.25f, 100, "frost_silver");
        shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.FROST_SILVER_BLOCK.get())
                .pattern("AAA")
                .pattern("AAA")
                .pattern("AAA")
                .define('A', ModItems.FROST_SILVER_INGOT.get())
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT))
                .group("frost_silver_block")
                .save(output, "ascension:shaped/frost_silver_block_from_ingot");
        shapeless(RecipeCategory.MISC, ModItems.FROST_SILVER_INGOT.get(), 9)
                .requires(ModBlocks.FROST_SILVER_BLOCK)
                .unlockedBy(getHasName(ModBlocks.FROST_SILVER_BLOCK.get()), has(ModBlocks.FROST_SILVER_BLOCK))
                .group("frost_silver_ingot")
                .save(output, "ascension:shapeless/frost_silver_ingot_from_block");
        shaped(RecipeCategory.BUILDING_BLOCKS, ModItems.FROST_SILVER_INGOT.get())
                .pattern("AAA")
                .pattern("AAA")
                .pattern("AAA")
                .define('A', ModItems.FROST_SILVER_NUGGET.get())
                .unlockedBy(getHasName(ModItems.FROST_SILVER_NUGGET.get()), has(ModItems.FROST_SILVER_NUGGET))
                .group("frost_silver_ingot")
                .save(output, "ascension:shaped/frost_silver_ingot_from_nugget");
        shapeless(RecipeCategory.MISC, ModItems.FROST_SILVER_NUGGET.get(), 9)
                .requires(ModItems.FROST_SILVER_INGOT)
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT))
                .group("frost_silver_nugget")
                .save(output, "ascension:shapeless/frost_silver_nugget_from_ingot");
        List<ItemLike> BLACK_IRON_SMELTABLES = List.of(ModBlocks.BLACK_IRON_ORE.get(), ModItems.RAW_BLACK_IRON.get());
        oreSmelting(BLACK_IRON_SMELTABLES, RecipeCategory.MISC, CookingBookCategory.MISC, ModItems.BLACK_IRON_INGOT.get(), 0.25f, 200, "black_iron");
        oreBlasting(BLACK_IRON_SMELTABLES, RecipeCategory.MISC, CookingBookCategory.MISC, ModItems.BLACK_IRON_INGOT.get(), 0.25f, 100, "black_iron");
        shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.BLACK_IRON_BLOCK.get())
                .pattern("AAA")
                .pattern("AAA")
                .pattern("AAA")
                .define('A', ModItems.BLACK_IRON_INGOT.get())
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron_block")
                .save(output, "ascension:shaped/black_iron_block_from_ingot");
        shapeless(RecipeCategory.MISC, ModItems.BLACK_IRON_INGOT.get(), 9)
                .requires(ModBlocks.BLACK_IRON_BLOCK)
                .unlockedBy(getHasName(ModBlocks.BLACK_IRON_BLOCK.get()), has(ModBlocks.BLACK_IRON_BLOCK))
                .group("black_iron_ingot")
                .save(output, "ascension:shapeless/black_iron_ingot_from_block");
        shaped(RecipeCategory.BUILDING_BLOCKS, ModItems.BLACK_IRON_INGOT.get())
                .pattern("AAA")
                .pattern("AAA")
                .pattern("AAA")
                .define('A', ModItems.BLACK_IRON_NUGGET.get())
                .unlockedBy(getHasName(ModItems.BLACK_IRON_NUGGET.get()), has(ModItems.BLACK_IRON_NUGGET))
                .group("black_iron_ingot")
                .save(output, "ascension:shaped/black_iron_ingot_from_nugget");
        shapeless(RecipeCategory.MISC, ModItems.BLACK_IRON_NUGGET.get(), 9)
                .requires(ModItems.BLACK_IRON_INGOT)
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron_nugget")
                .save(output, "ascension:shapeless/black_iron_nugget_from_ingot");


        shaped(RecipeCategory.TOOLS, ModItems.QI_COMPASS.get())
                .pattern(" B ")
                .pattern("JCJ")
                .pattern(" B ")
                .define('J', ModItems.JADE.get())
                .define('C', Items.COMPASS)
                .define('B', ModBlocks.JADE_BLOCK.get())
                .unlockedBy(getHasName(ModItems.JADE.get()), has(ModItems.JADE))
                .save(output, "ascension:shaped/qi_compass");

        shaped(RecipeCategory.TOOLS, ModItems.ADVANCED_QI_COMPASS.get())
                .pattern("SSS")
                .pattern("SCS")
                .pattern("SSS")
                .define('S', ModItems.SPIRITUAL_STONE.get())
                .define('C', ModItems.QI_COMPASS.get())
                .unlockedBy(getHasName(ModItems.QI_COMPASS.get()), has(ModItems.QI_COMPASS))
                .save(output, "ascension:shaped/advanced_qi_compass");

        shaped(RecipeCategory.MISC, ModItems.JADE_BOTTLE.get())
                .pattern(" J ")
                .pattern("JBJ")
                .pattern(" J ")
                .define('J', ModItems.JADE.get())
                .define('B', Items.GLASS_BOTTLE)
                .unlockedBy(getHasName(ModItems.JADE.get()), has(ModItems.JADE))
                .group("alchemy")
                .save(output, "ascension:shaped/jade_bottle");

        shaped(RecipeCategory.MISC, ModBlocks.ALCHEMY_FURNACE.get())
                .pattern("B B")
                .pattern("B B")
                .pattern("BBB")
                .define('B', ModItems.BLACK_IRON_INGOT.get())
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/alchemy_furnace");
        shaped(RecipeCategory.MISC, ModBlocks.INSIGHT_ALCHEMY_FURNACE.get())
                .pattern("FSF")
                .pattern("SAS")
                .pattern("FSF")
                .define('F', ModBlocks.FROST_SILVER_BLOCK.get())
                .define('S', ModItems.JADE.get())
                .define('A', ModBlocks.ALCHEMY_FURNACE.get())
                .unlockedBy(getHasName(ModBlocks.ALCHEMY_FURNACE.get()), has(ModBlocks.ALCHEMY_FURNACE.get()))
                .group("alchemy")
                .save(output, "ascension:shaped/insight_alchemy_furnace");
        shapeless(RecipeCategory.MISC, ModBlocks.CULTIVATION_SOIL.get(), 2)
                .requires(ModItems.SPIRITUAL_STONE, 2)
                .requires(Items.DIRT, 2)
                .unlockedBy(getHasName(ModItems.SPIRITUAL_STONE.get()), has(ModItems.SPIRITUAL_STONE))
                .group("cultivation_soil")
                .save(output, "ascension:shapeless/cultivation_soil");



        shaped(RecipeCategory.MISC, ModItems.SOULBOUND_PACT_TALISMAN.get())
                .pattern("EHE")
                .pattern("WTW")
                .pattern("EHE")
                .define('T', Items.PAPER)
                .define('E', Items.ENDER_EYE)
                .define('H', Items.ENDER_PEARL)
                .define('W', ItemTags.WOOL)
                .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                .group("talisman")
                .save(output, "ascension:shaped/soul_pact_talisman");

        shaped(RecipeCategory.MISC, ModItems.SOULSTEAD_RETURN_TALISMAN.get())
                .pattern("DED")
                .pattern("ETE")
                .pattern("DED")
                .define('T', Items.PAPER)
                .define('E', Items.ENDER_PEARL)
                .define('D', ItemTags.WOOL) // keep tag; or swap to ItemTags.WOOL if preferred
                .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                .group("talisman")
                .save(output, "ascension:shaped/soulstead_return_talisman");

        shaped(RecipeCategory.MISC, ModItems.WORLD_AXIS_TALISMAN.get())
                .pattern("DED")
                .pattern("ETE")
                .pattern("DED")
                .define('T', Items.PAPER)
                .define('E', Items.ENDER_PEARL)
                .define('D', Items.FEATHER)
                .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                .group("talisman")
                .save(output, "ascension:shaped/world_axis_talisman");

        shaped(RecipeCategory.MISC, ModItems.VOID_MARKING_TALISMAN.get())
                .pattern("DED")
                .pattern("ETE")
                .pattern("DED")
                .define('T', ModItems.SPATIAL_RUPTURE_TALISMAN_T3.get())
                .define('E', Items.REDSTONE_TORCH)
                .define('D', Items.FEATHER)
                .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                .group("talisman")
                .save(output, "ascension:shaped/void_marking_talisman");

        shaped(RecipeCategory.MISC, ModItems.SPATIAL_RUPTURE_TALISMAN_T1.get())
                .pattern("DED")
                .pattern("ETE")
                .pattern("DED")
                .define('T', Items.PAPER)
                .define('D', Items.ENDER_PEARL)
                .define('E', Items.ENDER_EYE)
                .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                .group("talisman")
                .save(output, "ascension:shaped/spatial_rupture_talisman_t1");

        shaped(RecipeCategory.MISC, ModItems.SPATIAL_RUPTURE_TALISMAN_T2.get())
                .pattern("DED")
                .pattern("ETE")
                .pattern("DED")
                .define('T', ModItems.SPATIAL_RUPTURE_TALISMAN_T1.get())
                .define('D', Items.ENDER_PEARL)
                .define('E', Items.ENDER_EYE)
                .unlockedBy(getHasName(ModItems.SPATIAL_RUPTURE_TALISMAN_T1.get()), has(ModItems.SPATIAL_RUPTURE_TALISMAN_T1))
                .group("talisman")
                .save(output, "ascension:shaped/spatial_rupture_talisman_t2");

        shaped(RecipeCategory.MISC, ModItems.SPATIAL_RUPTURE_TALISMAN_T3.get())
                .pattern("DED")
                .pattern("ETE")
                .pattern("DED")
                .define('T', ModItems.SPATIAL_RUPTURE_TALISMAN_T2.get())
                .define('D', Items.ENDER_PEARL)
                .define('E', Items.ENDER_EYE)
                .unlockedBy(getHasName(ModItems.SPATIAL_RUPTURE_TALISMAN_T2.get()), has(ModItems.SPATIAL_RUPTURE_TALISMAN_T2))
                .group("talisman")
                .save(output, "ascension:shaped/spatial_rupture_talisman_t3");



        //Auction
        shaped(RecipeCategory.MISC, ModBlocks.AUCTION_HOUSE_CORE.get())
                .pattern("B B")
                .pattern("BBB")
                .pattern("B B")
                .define('B', ModItems.BLACK_IRON_INGOT.get())
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/auction_house");
        shaped(RecipeCategory.MISC, ModBlocks.AUCTION_BIDDER.get())
                .pattern("BBB")
                .pattern("B B")
                .pattern("B B")
                .define('B', ModItems.BLACK_IRON_INGOT.get())
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/auction_bid");


        //Artifacts
        shaped(RecipeCategory.MISC, ModItems.TABLET_OF_DESTRUCTION_HUMAN.get(), 8)
                .pattern("GBG")
                .pattern("BGB")
                .pattern("GBG")
                .define('G', Items.IRON_INGOT)
                .define('B', ModItems.BLACK_IRON_INGOT.get())
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("TODH")
                .save(output, "ascension:shapeless/tablet_of_destruction_human");
        shaped(RecipeCategory.MISC, ModItems.TABLET_OF_DESTRUCTION_EARTH.get(), 4)
                .pattern("TTT")
                .pattern("THT")
                .pattern("TTT")
                .define('T', Items.GUNPOWDER)
                .define('H', ModItems.TABLET_OF_DESTRUCTION_HUMAN.get())
                .unlockedBy(getHasName(ModItems.TABLET_OF_DESTRUCTION_HUMAN.get()), has(ModItems.TABLET_OF_DESTRUCTION_HUMAN))
                .group("TODE")
                .save(output, "ascension:shapeless/tablet_of_destruction_earth");
        shaped(RecipeCategory.MISC, ModItems.TABLET_OF_DESTRUCTION_HEAVEN.get(), 4)
                .pattern("TTT")
                .pattern("THT")
                .pattern("TTT")
                .define('T', Items.GUNPOWDER)
                .define('H', ModItems.TABLET_OF_DESTRUCTION_EARTH.get())
                .unlockedBy(getHasName(ModItems.TABLET_OF_DESTRUCTION_EARTH.get()), has(ModItems.TABLET_OF_DESTRUCTION_EARTH))
                .group("TODHE")
                .save(output, "ascension:shapeless/tablet_of_destruction_heaven");
        shaped(RecipeCategory.MISC, ModItems.TABLET_OF_DESTRUCTION_ASCENDANT.get(), 4)
                .pattern("TTT")
                .pattern("THT")
                .pattern("TTT")
                .define('T', Items.GUNPOWDER)
                .define('H', ModItems.TABLET_OF_DESTRUCTION_HEAVEN.get())
                .unlockedBy(getHasName(ModItems.TABLET_OF_DESTRUCTION_HEAVEN.get()), has(ModItems.TABLET_OF_DESTRUCTION_HEAVEN))
                .group("TODA")
                .save(output, "ascension:shapeless/tablet_of_destruction_ascendant");


        //Items
        smithingTransform(
                ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.asItem(),
                Items.NETHERITE_AXE,
                Ingredient.of(ModItems.SPIRITUAL_STONE),
                RecipeCategory.COMBAT,
                ModItems.SPIRITUAL_STONE_AXE.get()
        );
        smithingTransform(
                ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.asItem(),
                Items.NETHERITE_SWORD,
                Ingredient.of(ModItems.SPIRITUAL_STONE),
                RecipeCategory.COMBAT,
                ModItems.SPIRITUAL_STONE_SWORD.get()
        );
        smithingTransform(
                ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.asItem(),
                Items.NETHERITE_PICKAXE,
                Ingredient.of(ModItems.SPIRITUAL_STONE),
                RecipeCategory.COMBAT,
                ModItems.SPIRITUAL_STONE_PICKAXE.get()
        );
        smithingTransform(
                ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.asItem(),
                Items.NETHERITE_HOE,
                Ingredient.of(ModItems.SPIRITUAL_STONE),
                RecipeCategory.COMBAT,
                ModItems.SPIRITUAL_STONE_HOE.get()
        );
        smithingTransform(
                ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.asItem(),
                Items.NETHERITE_SHOVEL,
                Ingredient.of(ModItems.SPIRITUAL_STONE),
                RecipeCategory.COMBAT,
                ModItems.SPIRITUAL_STONE_SHOVEL.get()
        );
        smithingTransform(
                ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.asItem(),
                Items.NETHERITE_SPEAR,
                Ingredient.of(ModItems.SPIRITUAL_STONE),
                RecipeCategory.COMBAT,
                ModItems.SPIRITUAL_STONE_SPEAR.get()
        );
        smithingTransform(
                ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.asItem(),
                ModItems.NETHERITE_BLADE.get(),
                Ingredient.of(ModItems.SPIRITUAL_STONE),
                RecipeCategory.COMBAT,
                ModItems.SPIRITUAL_STONE_BLADE.get()
        );
        smithingTransform(
                ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.asItem(),
                ModItems.NETHERITE_CHAKRAM.get(),
                Ingredient.of(ModItems.SPIRITUAL_STONE),
                RecipeCategory.COMBAT,
                ModItems.SPIRITUAL_STONE_CHAKRAM.get()
        );
        smithingTransform(
                Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE,
                ModItems.DIAMOND_BLADE.get(),
                Ingredient.of(Items.NETHERITE_INGOT),
                RecipeCategory.COMBAT,
                ModItems.NETHERITE_BLADE.get()
        );
        smithingTransform(
                Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE,
                ModItems.DIAMOND_CHAKRAM.get(),
                Ingredient.of(Items.NETHERITE_INGOT),
                RecipeCategory.COMBAT,
                ModItems.NETHERITE_CHAKRAM.get()
        );


        smithingTransform(
                Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE,
                ModItems.DIAMOND_SCYTHE.get(),
                Ingredient.of(Items.NETHERITE_INGOT),
                RecipeCategory.COMBAT,
                ModItems.NETHERITE_SCYTHE.get()
        );
        smithingTransform(
                ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.asItem(),
                ModItems.NETHERITE_SCYTHE.get(),
                Ingredient.of(ModItems.SPIRITUAL_STONE),
                RecipeCategory.COMBAT,
                ModItems.SPIRITUAL_STONE_SCYTHE.get()
        );

        shaped(RecipeCategory.MISC, ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.get(), 2)
                .pattern("STS")
                .pattern("SES")
                .pattern("SSS")
                .define('T', ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE.get())
                .define('S', ModItems.SPIRITUAL_STONE.get())
                .define('E', Blocks.END_STONE)
                .unlockedBy(getHasName(ModItems.SPIRITUAL_STONE.get()), has(ModItems.SPIRITUAL_STONE))
                .group("spiritual_stone")
                .save(output, "ascension:shaped/spiritual_template");


        shaped(RecipeCategory.COMBAT, ModItems.BLACK_IRON_SWORD.get())
                .pattern("T")
                .pattern("T")
                .pattern("S")
                .define('T', ModItems.BLACK_IRON_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/black_iron_sword");
        shaped(RecipeCategory.COMBAT, ModItems.BLACK_IRON_BLADE.get())
                .pattern(" T ")
                .pattern("TT ")
                .pattern(" S ")
                .define('T', ModItems.BLACK_IRON_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/black_iron_blade");
        shaped(RecipeCategory.COMBAT, ModItems.BLACK_IRON_CHAKRAM.get())
                .pattern("TTT")
                .pattern("T T")
                .pattern("TTT")
                .define('T', ModItems.BLACK_IRON_INGOT.get())
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/black_iron_chakram");
        shaped(RecipeCategory.COMBAT, ModItems.BLACK_IRON_AXE.get())
                .pattern("TT ")
                .pattern("TS ")
                .pattern(" S ")
                .define('T', ModItems.BLACK_IRON_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/black_iron_axe");
        shaped(RecipeCategory.TOOLS, ModItems.BLACK_IRON_PICKAXE.get())
                .pattern("TTT")
                .pattern(" S ")
                .pattern(" S ")
                .define('T', ModItems.BLACK_IRON_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/black_iron_pickaxe");
        shaped(RecipeCategory.TOOLS, ModItems.BLACK_IRON_SHOVEL.get())
                .pattern("T")
                .pattern("S")
                .pattern("S")
                .define('T', ModItems.BLACK_IRON_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/black_iron_shovel");
        shaped(RecipeCategory.TOOLS, ModItems.BLACK_IRON_HOE.get())
                .pattern("TT")
                .pattern(" S")
                .pattern(" S")
                .define('T', ModItems.BLACK_IRON_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/black_iron_hoe");
        shaped(RecipeCategory.COMBAT, ModItems.BLACK_IRON_SPEAR.get())
                .pattern("  T")
                .pattern(" S ")
                .pattern("S  ")
                .define('T', ModItems.BLACK_IRON_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT))
                .group("black_iron")
                .save(output, "ascension:shaped/black_iron_spear");
        shaped(RecipeCategory.COMBAT, ModItems.FROST_SILVER_SWORD.get())
                .pattern("T")
                .pattern("T")
                .pattern("S")
                .define('T', ModItems.FROST_SILVER_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT))
                .group("frost_silver")
                .save(output, "ascension:shaped/frost_silver_sword");
        shaped(RecipeCategory.COMBAT, ModItems.FROST_SILVER_BLADE.get())
                .pattern(" T ")
                .pattern("TT ")
                .pattern(" S ")
                .define('T', ModItems.FROST_SILVER_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT))
                .group("frost_silver")
                .save(output, "ascension:shaped/frost_silver_blade");
        shaped(RecipeCategory.COMBAT, ModItems.FROST_SILVER_CHAKRAM.get())
                .pattern("TTT")
                .pattern("T T")
                .pattern("TTT")
                .define('T', ModItems.FROST_SILVER_INGOT.get())
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT))
                .group("frost_silver")
                .save(output, "ascension:shaped/frost_silver_chakram");
        shaped(RecipeCategory.COMBAT, ModItems.FROST_SILVER_AXE.get())
                .pattern("TT ")
                .pattern("TS ")
                .pattern(" S ")
                .define('T', ModItems.FROST_SILVER_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT))
                .group("frost_silver")
                .save(output, "ascension:shaped/frost_silver_axe");
        shaped(RecipeCategory.TOOLS, ModItems.FROST_SILVER_PICKAXE.get())
                .pattern("TTT")
                .pattern(" S ")
                .pattern(" S ")
                .define('T', ModItems.FROST_SILVER_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT))
                .group("frost_silver")
                .save(output, "ascension:shaped/frost_silver_pickaxe");
        shaped(RecipeCategory.TOOLS, ModItems.FROST_SILVER_SHOVEL.get())
                .pattern("T")
                .pattern("S")
                .pattern("S")
                .define('T', ModItems.FROST_SILVER_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT))
                .group("frost_silver")
                .save(output, "ascension:shaped/frost_silver_shovel");
        shaped(RecipeCategory.TOOLS, ModItems.FROST_SILVER_HOE.get())
                .pattern("TT")
                .pattern(" S")
                .pattern(" S")
                .define('T', ModItems.FROST_SILVER_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT))
                .group("frost_silver")
                .save(output, "ascension:shaped/frost_silver_hoe");
        shaped(RecipeCategory.COMBAT, ModItems.FROST_SILVER_SPEAR.get())
                .pattern("  T")
                .pattern(" S ")
                .pattern("S  ")
                .define('T', ModItems.FROST_SILVER_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT))
                .group("frost_silver")
                .save(output, "ascension:shaped/frost_silver_spear");
        shaped(RecipeCategory.COMBAT, ModItems.WOODEN_BLADE.get())
                .pattern(" T ")
                .pattern("TT ")
                .pattern(" S ")
                .define('T', ItemTags.PLANKS)
                .define('S', Items.STICK)
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .group("blade")
                .save(output, "ascension:shaped/wooden_blade");
        shaped(RecipeCategory.COMBAT, ModItems.STONE_BLADE.get())
                .pattern(" T ")
                .pattern("TT ")
                .pattern(" S ")
                .define('T', Items.COBBLESTONE)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.COBBLESTONE), has(Items.COBBLESTONE))
                .group("blade")
                .save(output, "ascension:shaped/stone_blade");
        shaped(RecipeCategory.COMBAT, ModItems.COPPER_BLADE.get())
                .pattern(" T ")
                .pattern("TT ")
                .pattern(" S ")
                .define('T', Items.COPPER_INGOT)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.COPPER_INGOT), has(Items.COPPER_INGOT))
                .group("blade")
                .save(output, "ascension:shaped/copper_blade");
        shaped(RecipeCategory.COMBAT, ModItems.CLOTH_FIST_WRAPS.get())
                .pattern("WWW")
                .pattern("WSW")
                .pattern("WW ")
                .define('W', Items.WHITE_WOOL)
                .define('S', Items.STRING)
                .unlockedBy(getHasName(Items.STRING), has(Items.STRING))
                .group("fist_weapon")
                .save(output, "ascension:shaped/cloth_fist_wraps");
        CustomCraftingRecipeBuilder.customCrafting(RecipeCategory.MISC, (common, book) -> new DyeRecipe(common, book,
                        Ingredient.of(ModItems.CLOTH_FIST_WRAPS.get()), tag(ItemTags.DYES),
                        new ItemStackTemplate(ModItems.CLOTH_FIST_WRAPS.get())))
                .unlockedBy(getHasName(ModItems.CLOTH_FIST_WRAPS.get()), has(ModItems.CLOTH_FIST_WRAPS.get()))
                .group("dyed_fist_weapon")
                .save(output, "ascension:cloth_fist_wraps_dyed");
        shaped(RecipeCategory.COMBAT, ModItems.IRON_BLADE.get())
                .pattern(" T ")
                .pattern("TT ")
                .pattern(" S ")
                .define('T', Items.IRON_INGOT)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .group("blade")
                .save(output, "ascension:shaped/iron_blade");
        shaped(RecipeCategory.COMBAT, ModItems.GOLD_BLADE.get())
                .pattern(" T ")
                .pattern("TT ")
                .pattern(" S ")
                .define('T', Items.GOLD_INGOT)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.GOLD_INGOT), has(Items.GOLD_INGOT))
                .group("blade")
                .save(output, "ascension:shaped/gold_blade");
        shaped(RecipeCategory.COMBAT, ModItems.DIAMOND_BLADE.get())
                .pattern(" T ")
                .pattern("TT ")
                .pattern(" S ")
                .define('T', Items.DIAMOND)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.DIAMOND), has(Items.DIAMOND))
                .group("blade")
                .save(output, "ascension:shaped/diamond_blade");

        shaped(RecipeCategory.COMBAT, ModItems.COPPER_SCYTHE.get())
                .pattern("TTT")
                .pattern("T S")
                .pattern("  S")
                .define('T', Items.COPPER_INGOT)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.COPPER_INGOT), has(Items.COPPER_INGOT))
                .group("scythe")
                .save(output, "ascension:shaped/copper_scythe");
        shaped(RecipeCategory.COMBAT, ModItems.IRON_SCYTHE.get())
                .pattern("TTT")
                .pattern("T S")
                .pattern("  S")
                .define('T', Items.IRON_INGOT)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .group("scythe")
                .save(output, "ascension:shaped/iron_scythe");
        shaped(RecipeCategory.COMBAT, ModItems.GOLDEN_SCYTHE.get())
                .pattern("TTT")
                .pattern("T S")
                .pattern("  S")
                .define('T', Items.GOLD_INGOT)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.GOLD_INGOT), has(Items.GOLD_INGOT))
                .group("scythe")
                .save(output, "ascension:shaped/golden_scythe");
        shaped(RecipeCategory.COMBAT, ModItems.DIAMOND_SCYTHE.get())
                .pattern("TTT")
                .pattern("T S")
                .pattern("  S")
                .define('T', Items.DIAMOND)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.DIAMOND), has(Items.DIAMOND))
                .group("scythe")
                .save(output, "ascension:shaped/diamond_scythe");
        shaped(RecipeCategory.COMBAT, ModItems.BLACK_IRON_SCYTHE.get())
                .pattern("TTT")
                .pattern("T S")
                .pattern("  S")
                .define('T', ModItems.BLACK_IRON_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.BLACK_IRON_INGOT.get()), has(ModItems.BLACK_IRON_INGOT.get()))
                .group("scythe")
                .save(output, "ascension:shaped/black_iron_scythe");
        shaped(RecipeCategory.COMBAT, ModItems.FROST_SILVER_SCYTHE.get())
                .pattern("TTT")
                .pattern("T S")
                .pattern("  S")
                .define('T', ModItems.FROST_SILVER_INGOT.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.FROST_SILVER_INGOT.get()), has(ModItems.FROST_SILVER_INGOT.get()))
                .group("scythe")
                .save(output, "ascension:shaped/frost_silver_scythe");
        shaped(RecipeCategory.COMBAT, ModItems.JADE_SCYTHE.get())
                .pattern("TTT")
                .pattern("T S")
                .pattern("  S")
                .define('T', ModItems.JADE.get())
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.JADE.get()), has(ModItems.JADE.get()))
                .group("scythe")
                .save(output, "ascension:shaped/jade_scythe");

        shaped(RecipeCategory.COMBAT, ModItems.COPPER_CHAKRAM.get())
                .pattern("TTT")
                .pattern("T T")
                .pattern("TTT")
                .define('T', Items.COPPER_INGOT)
                .unlockedBy(getHasName(Items.COPPER_INGOT), has(Items.COPPER_INGOT))
                .group("chakram")
                .save(output, "ascension:shaped/copper_chakram");
        shaped(RecipeCategory.COMBAT, ModItems.IRON_CHAKRAM.get())
                .pattern("TTT")
                .pattern("T T")
                .pattern("TTT")
                .define('T', Items.IRON_INGOT)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .group("chakram")
                .save(output, "ascension:shaped/iron_chakram");
        shaped(RecipeCategory.COMBAT, ModItems.GOLDEN_CHAKRAM.get())
                .pattern("TTT")
                .pattern("T T")
                .pattern("TTT")
                .define('T', Items.GOLD_INGOT)
                .unlockedBy(getHasName(Items.GOLD_INGOT), has(Items.GOLD_INGOT))
                .group("chakram")
                .save(output, "ascension:shaped/gold_chakram");
        shaped(RecipeCategory.COMBAT, ModItems.DIAMOND_CHAKRAM.get())
                .pattern("TTT")
                .pattern("T T")
                .pattern("TTT")
                .define('T', Items.DIAMOND)
                .unlockedBy(getHasName(Items.DIAMOND), has(Items.DIAMOND))
                .group("chakram")
                .save(output, "ascension:shaped/diamond_chakram");

    }


    @SuppressWarnings("SameParameterValue")
    protected void smithingTransform(Item template, Item base, Ingredient addition,
                                     RecipeCategory category, Item result) {
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(template),
                Ingredient.of(base),
                addition,
                category,
                result
        ).unlocks(getHasName(base), this.has(base)).save(this.output, getItemName(result) + "_smithing");
    }

    @Override
    protected <T extends AbstractCookingRecipe> void oreCooking(AbstractCookingRecipe.Factory<T> factory, List<ItemLike> smeltables,
                                                                RecipeCategory craftingCategory, CookingBookCategory cookingCategory, ItemLike result,
                                                                float experience, int cookingTime, String group, String fromDesc) {
        String folder = fromDesc.contains("blasting") ? "blasting" : "smelting";
        for(ItemLike itemlike : smeltables) {
            SimpleCookingRecipeBuilder.generic(Ingredient.of(itemlike), craftingCategory, cookingCategory, result, experience, cookingTime, factory).group(group).unlockedBy(getHasName(itemlike), has(itemlike))
                    .save(output, AscensionCraft.MOD_ID + ":" + folder + "/" + getItemName(result) + "_from_" + getItemName(itemlike));
        }
    }
}
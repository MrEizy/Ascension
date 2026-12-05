package net.zic.ascension.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.blocks.ModBlocks;
import net.zic.ascension.common.util.ModTags;
import org.jspecify.annotations.NullMarked;

import java.util.concurrent.CompletableFuture;

@NullMarked
public class AscBlockTagProvider extends BlockTagsProvider {
    public AscBlockTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, AscensionCraft.MOD_ID);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {



        tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(ModBlocks.JADE_BLOCK.get())
                .add(ModBlocks.JADE_ORE.get())
                .add(ModBlocks.FROST_SILVER_BLOCK.get())
                .add(ModBlocks.FROST_SILVER_ORE.get())
                .add(ModBlocks.BLACK_IRON_BLOCK.get())
                .add(ModBlocks.BLACK_IRON_ORE.get())
                .add(ModBlocks.AUCTION_HOUSE_CORE.get())
                .add(ModBlocks.AUCTION_BIDDER.get())
                .add(ModBlocks.ALCHEMY_FURNACE.get())
                .add(ModBlocks.INSIGHT_ALCHEMY_FURNACE.get())
                .add(ModBlocks.SPIRITUAL_STONE_CLUSTER.get());




        tag(BlockTags.MINEABLE_WITH_AXE)
                .add(ModBlocks.PEACH_LOG.get())
                .add(ModBlocks.PEACH_WOOD.get())
                .add(ModBlocks.STRIPPED_PEACH_LOG.get())
                .add(ModBlocks.STRIPPED_PEACH_WOOD.get())
                .add(ModBlocks.PEACH_PLANKS.get())
                .add(ModBlocks.IRONWOOD_LOG.get())
                .add(ModBlocks.IRONWOOD_WOOD.get())
                .add(ModBlocks.STRIPPED_IRONWOOD_LOG.get())
                .add(ModBlocks.STRIPPED_IRONWOOD_WOOD.get())
                .add(ModBlocks.IRONWOOD_PLANKS.get())
                .add(ModBlocks.IRONWOOD_STAIRS.get())
                .add(ModBlocks.IRONWOOD_SLAB.get())
                .add(ModBlocks.IRONWOOD_FENCE.get())
                .add(ModBlocks.IRONWOOD_FENCE_GATE.get())
                .add(ModBlocks.IRONWOOD_DOOR.get())
                .add(ModBlocks.IRONWOOD_TRAPDOOR.get())
                .add(ModBlocks.IRONWOOD_PRESSURE_PLATE.get())
                .add(ModBlocks.IRONWOOD_BUTTON.get());

        tag(BlockTags.MINEABLE_WITH_HOE)
                .add(ModBlocks.LINGZHI_MUSHROOM_B.get())
                .add(ModBlocks.CULTIVATION_SOIL.get());

        tag(ModTags.Blocks.HERB_SOILS)
                .add(ModBlocks.CULTIVATION_SOIL.get());

        tag(ModTags.Blocks.EARTH_QI_COATING_MINEABLE)
                .addTag(BlockTags.BASE_STONE_OVERWORLD)
                .addTag(BlockTags.BASE_STONE_NETHER)
                .addTag(BlockTags.DIRT)
                .addTag(BlockTags.SAND)
                .addTag(BlockTags.TERRACOTTA)
                .add(Blocks.COBBLESTONE)
                .add(Blocks.COBBLED_DEEPSLATE)
                .add(Blocks.GRAVEL)
                .add(Blocks.CLAY)
                .add(Blocks.SANDSTONE)
                .add(Blocks.RED_SANDSTONE);

        tag(BlockTags.LOGS_THAT_BURN)
                .add(ModBlocks.PEACH_LOG.get())
                .add(ModBlocks.PEACH_WOOD.get())
                .add(ModBlocks.STRIPPED_PEACH_LOG.get())
                .add(ModBlocks.STRIPPED_PEACH_WOOD.get())
                .add(ModBlocks.IRONWOOD_LOG.get())
                .add(ModBlocks.IRONWOOD_WOOD.get())
                .add(ModBlocks.STRIPPED_IRONWOOD_LOG.get())
                .add(ModBlocks.STRIPPED_IRONWOOD_WOOD.get());

        tag(BlockTags.LEAVES)
                .add(ModBlocks.PEACH_LEAVES.get())
                .add(ModBlocks.IRONWOOD_LEAVES.get());

        tag(BlockTags.SAPLINGS)
                .add(ModBlocks.PEACH_SAPLING.get())
                .add(ModBlocks.IRONWOOD_SAPLING.get());

        tag(BlockTags.PLANKS)
                .add(ModBlocks.PEACH_PLANKS.get())
                .add(ModBlocks.IRONWOOD_PLANKS.get());

        tag(BlockTags.WOODEN_STAIRS).add(ModBlocks.IRONWOOD_STAIRS.get());
        tag(BlockTags.WOODEN_SLABS).add(ModBlocks.IRONWOOD_SLAB.get());
        tag(BlockTags.WOODEN_FENCES).add(ModBlocks.IRONWOOD_FENCE.get());
        tag(BlockTags.FENCE_GATES).add(ModBlocks.IRONWOOD_FENCE_GATE.get());
        tag(BlockTags.WOODEN_DOORS).add(ModBlocks.IRONWOOD_DOOR.get());
        tag(BlockTags.WOODEN_TRAPDOORS).add(ModBlocks.IRONWOOD_TRAPDOOR.get());
        tag(BlockTags.WOODEN_PRESSURE_PLATES).add(ModBlocks.IRONWOOD_PRESSURE_PLATE.get());
        tag(BlockTags.WOODEN_BUTTONS).add(ModBlocks.IRONWOOD_BUTTON.get());


        tag(BlockTags.NEEDS_IRON_TOOL)
                .add(ModBlocks.JADE_BLOCK.get())
                .add(ModBlocks.JADE_ORE.get())
                .add(ModBlocks.FROST_SILVER_BLOCK.get())
                .add(ModBlocks.FROST_SILVER_ORE.get())
                .add(ModBlocks.BLACK_IRON_BLOCK.get())
                .add(ModBlocks.BLACK_IRON_ORE.get());

        tag(BlockTags.NEEDS_DIAMOND_TOOL)
                .add(ModBlocks.SPIRITUAL_STONE_CLUSTER.get())
                .add(ModBlocks.ALCHEMY_FURNACE.get())
                .add(ModBlocks.INSIGHT_ALCHEMY_FURNACE.get());

        tag(ModTags.Blocks.NEEDS_BLACK_IRON_TOOL)
                .addTag(BlockTags.NEEDS_IRON_TOOL);

        tag(ModTags.Blocks.INCORRECT_FOR_BLACK_IRON_TOOL)
                .addTag(BlockTags.INCORRECT_FOR_IRON_TOOL)
                .remove(ModTags.Blocks.NEEDS_BLACK_IRON_TOOL);

        tag(ModTags.Blocks.NEEDS_FROST_SILVER_TOOL)
                .addTag(BlockTags.NEEDS_IRON_TOOL);

        tag(ModTags.Blocks.INCORRECT_FOR_FROST_SILVER_TOOL)
                .addTag(BlockTags.INCORRECT_FOR_IRON_TOOL)
                .remove(ModTags.Blocks.NEEDS_FROST_SILVER_TOOL);


        tag(ModTags.Blocks.NEEDS_SPIRITUAL_STONE_TOOL)
                .addTag(BlockTags.NEEDS_DIAMOND_TOOL);

        tag(ModTags.Blocks.INCORRECT_FOR_SPIRITUAL_STONE_TOOL)
                .addTag(BlockTags.INCORRECT_FOR_IRON_TOOL)
                .remove(ModTags.Blocks.NEEDS_SPIRITUAL_STONE_TOOL);



        tag(ModTags.Blocks.DESTRUCTIBLE_BLOCKS)
                .add(Blocks.STONE)
                .add(Blocks.GRANITE)
                .add(Blocks.ANDESITE)
                .add(Blocks.DIORITE)
                .add(Blocks.DEEPSLATE)
                .add(Blocks.GRAVEL)
                .add(Blocks.SAND)
                .add(Blocks.TUFF)
                .add(Blocks.DIRT)
                .add(Blocks.NETHERRACK)
                .add(Blocks.BLACKSTONE)
                .add(Blocks.BASALT);

        tag(ModTags.Blocks.LINKABLE_CONTAINERS)
                .add(Blocks.CHEST)
                .add(Blocks.BARREL);

        tag(ModTags.Blocks.PROJECTION_UNBREAKABLE)
                .addOptionalTag(BlockTags.DRAGON_IMMUNE)
                .addOptionalTag(BlockTags.WITHER_IMMUNE)
                .add(
                        Blocks.BEDROCK,
                        Blocks.BARRIER,
                        Blocks.END_PORTAL,
                        Blocks.END_PORTAL_FRAME,
                        Blocks.NETHER_PORTAL,
                        Blocks.COMMAND_BLOCK,
                        Blocks.CHAIN_COMMAND_BLOCK,
                        Blocks.REPEATING_COMMAND_BLOCK,
                        Blocks.STRUCTURE_BLOCK,
                        Blocks.JIGSAW
                );



        tag(ModTags.Blocks.BOUNCY)
                .add(Blocks.SLIME_BLOCK);

        tag(ModTags.Blocks.NO_RICOCHET)
                .addTag(BlockTags.WOOL)
                .addTag(BlockTags.WOOL_CARPETS)
                .addTag(BlockTags.LEAVES)
                .addTag(BlockTags.BEDS)
                .add(Blocks.HAY_BLOCK)
                .add(Blocks.SNOW_BLOCK)
                .add(Blocks.SNOW)
                .add(Blocks.POWDER_SNOW)
                .add(Blocks.HONEY_BLOCK)
                .add(Blocks.SPONGE)
                .add(Blocks.WET_SPONGE)
                .add(Blocks.COBWEB)
                .add(Blocks.MUD)
                .add(Blocks.MOSS_BLOCK)
                .add(Blocks.MOSS_CARPET)
                .add(Blocks.TARGET)
                .add(Blocks.DRIED_KELP_BLOCK);

        tag(ModTags.Blocks.CHAKRAM_DESTRUCTION)
                .addTag(BlockTags.FLOWER_POTS)
                .add(Blocks.DECORATED_POT);

        tag(ModTags.Blocks.ACCELERATABLE_PLANTS)
                .add(
                        Blocks.MELON_STEM,
                        Blocks.PUMPKIN_STEM,
                        Blocks.SWEET_BERRY_BUSH,
                        Blocks.NETHER_WART,
                        Blocks.COCOA,
                        Blocks.TORCHFLOWER_CROP,
                        Blocks.PITCHER_CROP,
                        Blocks.KELP,
                        Blocks.TWISTING_VINES,
                        Blocks.WEEPING_VINES,
                        Blocks.CAVE_VINES
                );

    }
}

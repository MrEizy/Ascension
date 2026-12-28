package net.zic.ascension.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.blocks.alchemy.AlchemyFurnaceBlock;
import net.zic.ascension.common.blocks.custom.CushionBlockBase;
import net.zic.ascension.common.blocks.custom.SpiritVeinBlock;
import net.zic.ascension.common.blocks.custom.SpiritualStoneClusterBlock;
import net.zic.ascension.common.blocks.entity.FermentingBarrelBlock;
import net.zic.ascension.common.blocks.auction.AuctionBidderBlock;
import net.zic.ascension.common.blocks.auction.AuctionHouseCoreBlock;
import net.zic.ascension.common.blocks.crops.herbs.HerbCropBlock;
import net.zic.ascension.common.blocks.crops.herbs.HerbStemCropBlock;
import net.zic.ascension.common.blocks.crops.herbs.LilyPadHerbCropBlock;
import net.zic.ascension.common.blocks.crops.herbs.LotusPadSupportBlock;
import net.zic.ascension.common.blocks.crops.herbs.PodHerbBlock;
import net.zic.ascension.common.blocks.crops.mushrooms.LingzhiMushroomBlock;
import net.zic.ascension.common.blocks.inheritance.InheritanceSteleBlock;
import net.zic.ascension.common.fluids.AscFluids;
import net.zic.ascension.common.herbs.ModHerbs;
import net.zic.ascension.common.item.ModItems;
import net.zic.ascension.common.item.geckolibblockitems.AlchemyFurnaceItem;
import net.zic.ascension.worldgen.tree.AscTreeGrowers;
import org.jspecify.annotations.NullMarked;

import java.util.List;
import java.util.function.Function;

@NullMarked
@SuppressWarnings({"Convert2MethodRef", "FunctionalExpressionCanBeFolded"})
public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AscensionCraft.MOD_ID);

    //Ores

    public static final DeferredBlock<Block> BLACK_IRON_ORE = registerBlock("black_iron_ore",
            properties -> new Block(properties.strength(4.5f).explosionResistance(6.0f)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final DeferredBlock<Block> FROST_SILVER_ORE = registerBlock("frost_silver_ore",
            properties -> new Block(properties.strength(4.5f).explosionResistance(6.0f)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final DeferredBlock<Block> JADE_ORE = registerBlock("jade_ore",
            properties -> new DropExperienceBlock(UniformInt.of(2, 4), properties.strength(4.5f).explosionResistance(3.5f)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE)));




    public static final DeferredBlock<Block> JADE_BLOCK = registerBlock("jade_block",
            properties -> new Block(properties.strength(5.5f).explosionResistance(4.5f)
                    .requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredBlock<Block> BLACK_IRON_BLOCK = registerBlock("black_iron_block",
            properties -> new Block(properties.strength(5.5f).explosionResistance(4.5f)
                    .requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredBlock<Block> FROST_SILVER_BLOCK = registerBlock("frost_silver_block",
            properties -> new Block(properties.strength(5.5f).explosionResistance(4.5f)
                    .requiresCorrectToolForDrops().sound(SoundType.METAL)));

    //Energy
    public static final DeferredBlock<Block> SPIRIT_STONE_CLUSTER  = registerBlock("spirit_stone_cluster",
            properties -> new SpiritualStoneClusterBlock(properties.strength(6.5f, 5.5f)
                    .requiresCorrectToolForDrops().sound(SoundType.AMETHYST).noOcclusion(), UniformInt.of(2, 4)));

    public static final DeferredBlock<Block> SPIRITUAL_STONE_CLUSTER = registerBlock("spiritual_stone_cluster",
            properties -> new SpiritualStoneClusterBlock(properties.strength(6.5f, 5.5f)
                    .requiresCorrectToolForDrops().sound(SoundType.AMETHYST).noOcclusion(), UniformInt.of(2, 4)));

    public static final DeferredBlock<Block> SPIRIT_VEIN = registerBlock("spirit_vein",
            SpiritVeinBlock::new);





    //Auction Blocks
    public static final DeferredBlock<AuctionHouseCoreBlock> AUCTION_HOUSE_CORE = registerBlock("auction_house_core",
            properties -> new AuctionHouseCoreBlock(properties
                    .strength(5.0f)
                    .explosionResistance(1200.0f)
                    .pushReaction(PushReaction.BLOCK)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<AuctionBidderBlock> AUCTION_BIDDER = registerBlock("auction_bidder",
            properties -> new AuctionBidderBlock(properties
                    .strength(3.5f)
                    .explosionResistance(6.0f)
                    .pushReaction(PushReaction.BLOCK)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)));


    //Fluids

    public static final DeferredBlock<LiquidBlock> LIQUIFIED_SPIRITUAL_QI_BLOCK = BLOCKS.registerBlock("liquified_spiritual_qi_block",
            properties -> new LiquidBlock(AscFluids.LIQUIFIED_SPIRITUAL_QI_SOURCE.get(), properties
                    .mapColor(MapColor.WATER).replaceable().noCollision().strength(100.0F)
                    .pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY)));



    //Herb Blocks
    public static final DeferredBlock<Block> CULTIVATION_SOIL = registerBlock("cultivation_soil",
            properties -> new CultivationSoilBlock(properties
                    .strength(0.6f)
                    .sound(SoundType.WET_GRASS)));

    public static final DeferredBlock<HerbCropBlock> JADE_DEW_GRASS_CROP = BLOCKS.registerBlock("jade_dew_grass_crop",
            properties -> new HerbCropBlock(
                    properties
                            .strength(0.0f)
                            .sound(SoundType.GRASS)
                            .noCollision()
                            .randomTicks()
                            .pushReaction(PushReaction.DESTROY),
                    ModHerbs.JADE_DEW_GRASS,
                    () -> ModItems.JADE_DEW_GRASS.get()
            ));

    public static final DeferredBlock<HerbCropBlock> GINSENG_CROP = BLOCKS.registerBlock("ginseng_crop",
            properties -> new HerbCropBlock(
                    properties
                            .strength(0.0f)
                            .sound(SoundType.GRASS)
                            .noCollision()
                            .randomTicks()
                            .pushReaction(PushReaction.DESTROY),
                    ModHerbs.GINSENG,
                    () -> ModItems.GINSENG.get()
            ));

    public static final DeferredBlock<HerbCropBlock> FIRE_GINSENG_CROP = BLOCKS.registerBlock("fire_ginseng_crop",
            properties -> new HerbCropBlock(
                    properties
                            .strength(0.0f)
                            .sound(SoundType.GRASS)
                            .noCollision()
                            .randomTicks()
                            .pushReaction(PushReaction.DESTROY),
                    ModHerbs.FIRE_GINSENG,
                    () -> ModItems.FIRE_GINSENG.get()
            ));

    public static final DeferredBlock<HerbCropBlock> SNOW_GINSENG_CROP = BLOCKS.registerBlock("snow_ginseng_crop",
            properties -> new HerbCropBlock(
                    properties
                            .strength(0.0f)
                            .sound(SoundType.GRASS)
                            .noCollision()
                            .randomTicks()
                            .pushReaction(PushReaction.DESTROY),
                    ModHerbs.SNOW_GINSENG,
                    () -> ModItems.SNOW_GINSENG.get()
            ));
    public static final DeferredBlock<HerbCropBlock> NINE_SUN_FIRE_ROOT_CROP = BLOCKS.registerBlock("nine_sun_fire_root_crop",
            properties -> new HerbCropBlock(
                    properties
                            .strength(0.0f)
                            .sound(SoundType.GRASS)
                            .noCollision()
                            .randomTicks()
                            .pushReaction(PushReaction.DESTROY),
                    ModHerbs.NINE_SUN_FIRE_ROOT,
                    () -> ModItems.NINE_SUN_FIRE_ROOT.get()
            ));

    public static final DeferredBlock<LotusPadSupportBlock> LOTUS_PAD_SUPPORT = BLOCKS.registerBlock("lotus_pad_support",
            properties -> new LotusPadSupportBlock(
                    properties
                            .strength(0.0f)
                            .sound(SoundType.GRASS)
                            .noCollision()
                            .noOcclusion()
                            .pushReaction(PushReaction.DESTROY)
                            .mapColor(MapColor.PLANT)
            ));

    public static final DeferredBlock<LilyPadHerbCropBlock> MOONWELL_JADE_LOTUS_CROP = BLOCKS.registerBlock("moonwell_jade_lotus_crop",
            properties -> new LilyPadHerbCropBlock(
                    properties
                            .strength(0.0f)
                            .sound(SoundType.GRASS)
                            .noCollision()
                            .randomTicks()
                            .pushReaction(PushReaction.DESTROY),
                    ModHerbs.MOONWELL_JADE_LOTUS,
                    () -> ModItems.MOONWELL_JADE_LOTUS.get(),
                    () -> ModItems.FROSTGLASS_LOTUS.get(),
                    64
            ));

    public static final DeferredBlock<HerbCropBlock> WHITE_JADE_ORCHID_CROP = BLOCKS.registerBlock("white_jade_orchid_crop",
            properties -> new HerbStemCropBlock(
                    properties
                            .strength(0.0f)
                            .sound(SoundType.GRASS)
                            .noCollision()
                            .randomTicks()
                            .pushReaction(PushReaction.DESTROY),
                    ModHerbs.WHITE_JADE_ORCHID,
                    () -> ModItems.WHITE_JADE_ORCHID.get()
            ));

    public static final DeferredBlock<LingzhiMushroomBlock> LINGZHI_MUSHROOM_B = registerBlock("lingzhi_mushroom_b",
            properties -> new LingzhiMushroomBlock(
                    properties
                            .strength(0.2f)
                            .sound(SoundType.STEM)
                            .randomTicks()
                            .pushReaction(PushReaction.DESTROY),
                    ModHerbs.LINGZHI_MUSHROOM,
                    () -> ModItems.LINGZHI_MUSHROOM.get()
            ));

    public static final DeferredBlock<LingzhiMushroomBlock> BLOOD_LINGZHI_MUSHROOM_B = registerBlock("blood_lingzhi_mushroom_b",
            properties -> new LingzhiMushroomBlock(
                    properties
                            .strength(0.2f)
                            .sound(SoundType.STEM)
                            .randomTicks()
                            .pushReaction(PushReaction.DESTROY),
                    ModHerbs.BLOOD_LINGZHI_MUSHROOM,
                    () -> ModItems.BLOOD_LINGZHI_MUSHROOM.get()
            ));

    public static final DeferredBlock<PodHerbBlock> PEACH_POD = registerBlock("peach_pod",
            properties -> new PodHerbBlock(properties
                    .strength(0.2f, 3.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .randomTicks()
                    .pushReaction(PushReaction.DESTROY)
                    .mapColor(MapColor.PLANT),
                    ModHerbs.PEACH,
                    () -> ModItems.PEACH.get()));


    public static final DeferredBlock<PodHerbBlock> HEAVENLY_THUNDER_PEACH_POD = registerBlock("heavenly_thunder_peach_pod",
            properties -> new PodHerbBlock(properties
                    .strength(0.2f, 3.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .randomTicks()
                    .pushReaction(PushReaction.DESTROY)
                    .mapColor(MapColor.PLANT),
                    ModHerbs.HEAVENLY_THUNDER_PEACH,
                    () -> ModItems.HEAVENLY_THUNDER_PEACH.get()));


    //Trees
    public static final DeferredBlock<Block> PEACH_LOG = registerBlock("peach_log",
            properties -> new AscFlammableRotatedPillarBlock(properties.sound(SoundType.WOOD).strength(2f)
                    .ignitedByLava(), ModBlocks.STRIPPED_PEACH_LOG));
    public static final DeferredBlock<Block> PEACH_WOOD = registerBlock("peach_wood",
            properties -> new AscFlammableRotatedPillarBlock(properties.sound(SoundType.WOOD).strength(2f)
                    .ignitedByLava(), ModBlocks.STRIPPED_PEACH_WOOD));
    public static final DeferredBlock<Block> STRIPPED_PEACH_LOG = registerBlock("stripped_peach_log",
            properties -> new AscFlammableRotatedPillarBlock(properties.sound(SoundType.WOOD).strength(2f)
                    .ignitedByLava()));
    public static final DeferredBlock<Block> STRIPPED_PEACH_WOOD = registerBlock("stripped_peach_wood",
            properties -> new AscFlammableRotatedPillarBlock(properties.sound(SoundType.WOOD).strength(2f)
                    .ignitedByLava()));

    public static final DeferredBlock<Block> PEACH_PLANKS = registerBlock("peach_planks",
            properties -> new Block(properties.sound(SoundType.WOOD).strength(2f).ignitedByLava()) {
                @Override
                public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return true;
                }

                @Override
                public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 20;
                }

                @Override
                public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 5;
                }
            });

    public static final DeferredBlock<Block> PEACH_LEAVES = registerBlock("peach_leaves",
            properties -> new UntintedParticleLeavesBlock(0f, ParticleTypes.CHERRY_LEAVES,
                    properties.mapColor(MapColor.PLANT).strength(0.2F)
                            .randomTicks().sound(SoundType.CHERRY_LEAVES)
                            .noOcclusion().isValidSpawn(Blocks::ocelotOrParrot)
                            .isSuffocating((_, _, _) -> false)
                            .isViewBlocking((_, _, _) -> false)
                            .ignitedByLava().pushReaction(PushReaction.DESTROY)
                            .isRedstoneConductor((_, _, _) -> false)) {
                @Override
                public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return true;
                }

                @Override
                public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 60;
                }

                @Override
                public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 30;
                }
            });

    public static final DeferredBlock<StairBlock> PEACH_STAIRS = registerBlock("peach_stairs",
            properties -> new StairBlock(ModBlocks.PEACH_PLANKS.get().defaultBlockState(),
                    properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2f, 3f).ignitedByLava()));
    public static final DeferredBlock<SlabBlock> PEACH_SLAB = registerBlock("peach_slab",
            properties -> new SlabBlock(properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2f, 3f).ignitedByLava()));

    public static final DeferredBlock<FenceBlock> PEACH_FENCE = registerBlock("peach_fence",
            properties -> new FenceBlock(properties.mapColor(MapColor.WOOD).forceSolidOn().sound(SoundType.WOOD)
                    .strength(2f, 3f).ignitedByLava()));
    public static final DeferredBlock<FenceGateBlock> PEACH_FENCE_GATE = registerBlock("peach_fence_gate",
            properties -> new FenceGateBlock(WoodType.OAK, properties.mapColor(MapColor.WOOD).forceSolidOn()
                    .strength(2f, 3f).ignitedByLava()));

    public static final DeferredBlock<DoorBlock> PEACH_DOOR = registerBlock("peach_door",
            properties -> new DoorBlock(BlockSetType.OAK, properties.mapColor(MapColor.WOOD).strength(3f)
                    .noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<TrapDoorBlock> PEACH_TRAPDOOR = registerBlock("peach_trapdoor",
            properties -> new TrapDoorBlock(BlockSetType.OAK, properties.mapColor(MapColor.WOOD).strength(3f)
                    .noOcclusion().isValidSpawn(Blocks::never).ignitedByLava()));

    public static final DeferredBlock<PressurePlateBlock> PEACH_PRESSURE_PLATE = registerBlock("peach_pressure_plate",
            properties -> new PressurePlateBlock(BlockSetType.OAK, properties.mapColor(MapColor.WOOD).forceSolidOn()
                    .noCollision().strength(0.5f).ignitedByLava().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<ButtonBlock> PEACH_BUTTON = registerBlock("peach_button",
            properties -> new ButtonBlock(BlockSetType.OAK, 30, properties.noCollision().strength(0.5f)
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<Block> PEACH_SAPLING = registerBlock("peach_sapling",
            properties -> new SaplingBlock(AscTreeGrowers.PEACH, properties.mapColor(MapColor.PLANT).noCollision()
                    .randomTicks().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));


    public static final DeferredBlock<Block> POTTED_PEACH_SAPLING = BLOCKS.registerBlock("potted_peach_sapling",
            properties -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, PEACH_SAPLING,
                    properties.noOcclusion().instabreak().pushReaction(PushReaction.DESTROY)));

    //Ironwood
    public static final DeferredBlock<Block> IRONWOOD_LOG = registerBlock("ironwood_log",
            properties -> new AscFlammableRotatedPillarBlock(properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2f)
                    .ignitedByLava(), ModBlocks.STRIPPED_IRONWOOD_LOG));
    public static final DeferredBlock<Block> IRONWOOD_WOOD = registerBlock("ironwood_wood",
            properties -> new AscFlammableRotatedPillarBlock(properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2f)
                    .ignitedByLava(), ModBlocks.STRIPPED_IRONWOOD_WOOD));
    public static final DeferredBlock<Block> STRIPPED_IRONWOOD_LOG = registerBlock("stripped_ironwood_log",
            properties -> new AscFlammableRotatedPillarBlock(properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2f)
                    .ignitedByLava()));
    public static final DeferredBlock<Block> STRIPPED_IRONWOOD_WOOD = registerBlock("stripped_ironwood_wood",
            properties -> new AscFlammableRotatedPillarBlock(properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2f)
                    .ignitedByLava()));

    public static final DeferredBlock<Block> IRONWOOD_PLANKS = registerBlock("ironwood_planks",
            properties -> new Block(properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2f, 3f).ignitedByLava()) {
                @Override
                public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return true;
                }

                @Override
                public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 20;
                }

                @Override
                public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 5;
                }
            });

    public static final DeferredBlock<StairBlock> IRONWOOD_STAIRS = registerBlock("ironwood_stairs",
            properties -> new StairBlock(ModBlocks.IRONWOOD_PLANKS.get().defaultBlockState(),
                    properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2f, 3f).ignitedByLava()));
    public static final DeferredBlock<SlabBlock> IRONWOOD_SLAB = registerBlock("ironwood_slab",
            properties -> new SlabBlock(properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2f, 3f).ignitedByLava()));

    public static final DeferredBlock<FenceBlock> IRONWOOD_FENCE = registerBlock("ironwood_fence",
            properties -> new FenceBlock(properties.mapColor(MapColor.WOOD).forceSolidOn().sound(SoundType.WOOD)
                    .strength(2f, 3f).ignitedByLava()));
    public static final DeferredBlock<FenceGateBlock> IRONWOOD_FENCE_GATE = registerBlock("ironwood_fence_gate",
            properties -> new FenceGateBlock(WoodType.OAK, properties.mapColor(MapColor.WOOD).forceSolidOn()
                    .strength(2f, 3f).ignitedByLava()));

    public static final DeferredBlock<DoorBlock> IRONWOOD_DOOR = registerBlock("ironwood_door",
            properties -> new DoorBlock(BlockSetType.OAK, properties.mapColor(MapColor.WOOD).strength(3f)
                    .noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<TrapDoorBlock> IRONWOOD_TRAPDOOR = registerBlock("ironwood_trapdoor",
            properties -> new TrapDoorBlock(BlockSetType.OAK, properties.mapColor(MapColor.WOOD).strength(3f)
                    .noOcclusion().isValidSpawn(Blocks::never).ignitedByLava()));

    public static final DeferredBlock<PressurePlateBlock> IRONWOOD_PRESSURE_PLATE = registerBlock("ironwood_pressure_plate",
            properties -> new PressurePlateBlock(BlockSetType.OAK, properties.mapColor(MapColor.WOOD).forceSolidOn()
                    .noCollision().strength(0.5f).ignitedByLava().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<ButtonBlock> IRONWOOD_BUTTON = registerBlock("ironwood_button",
            properties -> new ButtonBlock(BlockSetType.OAK, 30, properties.noCollision().strength(0.5f)
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<Block> IRONWOOD_LEAVES = registerBlock("ironwood_leaves",
            properties -> new TintedParticleLeavesBlock(0.01f,
                    properties.mapColor(MapColor.PLANT).strength(0.2F)
                            .randomTicks().sound(SoundType.GRASS)
                            .noOcclusion().isValidSpawn(Blocks::ocelotOrParrot)
                            .isSuffocating((_, _, _) -> false)
                            .isViewBlocking((_, _, _) -> false)
                            .ignitedByLava().pushReaction(PushReaction.DESTROY)
                            .isRedstoneConductor((_, _, _) -> false)) {
                @Override
                public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return true;
                }

                @Override
                public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 60;
                }

                @Override
                public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 30;
                }
            });

    public static final DeferredBlock<Block> IRONWOOD_SAPLING = registerBlock("ironwood_sapling",
            properties -> new SaplingBlock(AscTreeGrowers.IRONWOOD, properties.mapColor(MapColor.PLANT).noCollision()
                    .randomTicks().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));




    //Block Entities
    public static final DeferredBlock<FermentingBarrelBlock> FERMENTING_BARREL = registerBlock("fermenting_barrel",
            properties -> new FermentingBarrelBlock(properties.strength(2).explosionResistance(3.5f)
                    .requiresCorrectToolForDrops().sound(SoundType.WOOD)));

    public static final DeferredBlock<AlchemyFurnaceBlock> ALCHEMY_FURNACE = BLOCKS.registerBlock("alchemy_furnace",
            properties -> new AlchemyFurnaceBlock(properties.strength(3.0F).explosionResistance(6.0F)
                    .sound(SoundType.STONE).noOcclusion()));
    static {
        ModItems.ITEMS.registerItem("alchemy_furnace",
                properties -> new AlchemyFurnaceItem(ALCHEMY_FURNACE.get(), properties.useBlockDescriptionPrefix()));
    }

    public static final DeferredBlock<AlchemyFurnaceBlock> INSIGHT_ALCHEMY_FURNACE = BLOCKS.registerBlock("insight_alchemy_furnace",
            properties -> new AlchemyFurnaceBlock(properties.strength(3.5F).explosionResistance(7.0F)
                    .sound(SoundType.STONE).noOcclusion()));
    static {
        ModItems.ITEMS.registerItem("insight_alchemy_furnace",
                properties -> new AlchemyFurnaceItem(INSIGHT_ALCHEMY_FURNACE.get(), properties.useBlockDescriptionPrefix()));
    }

    //Cushions
    public static final DeferredBlock<CushionBlockBase> CUSHION_WHITE = registerCushion("cushion_white");
    public static final DeferredBlock<CushionBlockBase> CUSHION_LIGHT_GRAY = registerCushion("cushion_light_gray");
    public static final DeferredBlock<CushionBlockBase> CUSHION_GRAY = registerCushion("cushion_gray");
    public static final DeferredBlock<CushionBlockBase> CUSHION_BLACK = registerCushion("cushion_black");
    public static final DeferredBlock<CushionBlockBase> CUSHION_BROWN = registerCushion("cushion_brown");
    public static final DeferredBlock<CushionBlockBase> CUSHION_RED = registerCushion("cushion_red");
    public static final DeferredBlock<CushionBlockBase> CUSHION_ORANGE = registerCushion("cushion_orange");
    public static final DeferredBlock<CushionBlockBase> CUSHION_YELLOW = registerCushion("cushion_yellow");
    public static final DeferredBlock<CushionBlockBase> CUSHION_LIME = registerCushion("cushion_lime");
    public static final DeferredBlock<CushionBlockBase> CUSHION_GREEN = registerCushion("cushion_green");
    public static final DeferredBlock<CushionBlockBase> CUSHION_CYAN = registerCushion("cushion_cyan");
    public static final DeferredBlock<CushionBlockBase> CUSHION_LIGHT_BLUE = registerCushion("cushion_light_blue");
    public static final DeferredBlock<CushionBlockBase> CUSHION_BLUE = registerCushion("cushion_blue");
    public static final DeferredBlock<CushionBlockBase> CUSHION_PURPLE = registerCushion("cushion_purple");
    public static final DeferredBlock<CushionBlockBase> CUSHION_MAGENTA = registerCushion("cushion_magenta");
    public static final DeferredBlock<CushionBlockBase> CUSHION_PINK = registerCushion("cushion_pink");

    public static final List<DeferredBlock<CushionBlockBase>> CUSHIONS = List.of(
            CUSHION_WHITE, CUSHION_LIGHT_GRAY, CUSHION_GRAY, CUSHION_BLACK,
            CUSHION_BROWN, CUSHION_RED, CUSHION_ORANGE, CUSHION_YELLOW,
            CUSHION_LIME, CUSHION_GREEN, CUSHION_CYAN, CUSHION_LIGHT_BLUE,
            CUSHION_BLUE, CUSHION_PURPLE, CUSHION_MAGENTA, CUSHION_PINK);




    private static DeferredBlock<CushionBlockBase> registerCushion(String name) {
        return registerBlock(name, properties -> new CushionBlockBase(properties.strength(0.8f)
                .sound(SoundType.WOOL).ignitedByLava().noOcclusion()));
    }


    public static final DeferredBlock<InheritanceSteleBlock> TECHNIQUE_STELE = registerStele("technique_stele", InheritanceSteleBlock.Kind.TECHNIQUE);
    public static final DeferredBlock<InheritanceSteleBlock> PHYSIQUE_STELE = registerStele("physique_stele", InheritanceSteleBlock.Kind.PHYSIQUE);
    public static final DeferredBlock<InheritanceSteleBlock> BLOODLINE_STELE = registerStele("bloodline_stele", InheritanceSteleBlock.Kind.BLOODLINE);

    private static DeferredBlock<InheritanceSteleBlock> registerStele(String name, InheritanceSteleBlock.Kind kind) {
        return registerBlock(name, properties -> new InheritanceSteleBlock(properties.strength(5.0f, 6.0f)
                .sound(SoundType.DEEPSLATE).noOcclusion()
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                .lightLevel(state -> state.getValue(InheritanceSteleBlock.ACTIVE) ? 7 : 0), kind));
    }

    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> function) {
        DeferredBlock<T> toReturn = BLOCKS.registerBlock(name, function);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> void registerBlockItem(String name, DeferredBlock<T> block) {
        ModItems.ITEMS.registerItem(name, properties -> new BlockItem(block.get(), properties.useBlockDescriptionPrefix()));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}

package net.zic.ascension.common;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.item.transfer_item.TechniquePageItems;
import net.zic.ascension.impl.core.technique.AlchemyTechnique;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.common.blocks.ModBlocks;
import net.zic.ascension.common.item.ModItems;
import net.zic.ascension.common.item.components.AscensionComponents;
import net.zic.ascension.common.util.ModTags;
import net.zic.ascension.impl.core.technique.Paged;

import java.util.function.Supplier;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AscensionCraft.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ASCENSION_ITEMS_TAB = CREATIVE_MODE_TABS.register("ascension_items_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.TABLET_OF_DESTRUCTION_EARTH.get()))
                    .title(Component.translatable("creativetab.ascension.items"))
                    .displayItems((_, output) -> {
                        output.accept(ModItems.TABLET_OF_DESTRUCTION_HUMAN);
                        output.accept(ModItems.TABLET_OF_DESTRUCTION_EARTH);
                        output.accept(ModItems.TABLET_OF_DESTRUCTION_HEAVEN);
                        output.accept(ModItems.TABLET_OF_DESTRUCTION_ASCENDANT);

                        output.accept(ModItems.SPATIAL_RUPTURE_TALISMAN_T1);
                        output.accept(ModItems.SPATIAL_RUPTURE_TALISMAN_T2);
                        output.accept(ModItems.SPATIAL_RUPTURE_TALISMAN_T3);
                        output.accept(ModItems.WORLD_AXIS_TALISMAN);
                        output.accept(ModItems.SOULSTEAD_RETURN_TALISMAN);
                        output.accept(ModItems.VOID_MARKING_TALISMAN);
                        output.accept(ModItems.SOULBOUND_PACT_TALISMAN);

                        output.accept(ModItems.MARROW_BONE);
                        output.accept(ModItems.BLOOD_ESSENCE_VIAL);
                        output.accept(ModItems.JADE_SLIP);

                        output.accept(ModItems.JADE_BOTTLE);
                        output.accept(ModItems.QI_COMPASS);
                        output.accept(ModItems.ADVANCED_QI_COMPASS);
                        output.accept(ModItems.DESOLATE_BONES);
                        output.accept(ModItems.STORM_WIND_SCRIPTURE);
                        output.accept(ModItems.STORM_LIGHTNING_SCRIPTURE);

                        output.accept(ModItems.SPIRITUAL_STONE_UPGRADE_SMITHING_TEMPLATE);
                        output.accept(ModItems.SPIRITUAL_STONE);
                        output.accept(ModItems.JADE);
                        output.accept(ModItems.RAW_FROST_SILVER);
                        output.accept(ModItems.FROST_SILVER_INGOT);
                        output.accept(ModItems.FROST_SILVER_NUGGET);
                        output.accept(ModItems.RAW_BLACK_IRON);
                        output.accept(ModItems.BLACK_IRON_INGOT);
                        output.accept(ModItems.BLACK_IRON_NUGGET);

                        output.accept(ModItems.LIQUIFIED_SPIRITUAL_QI_BUCKET);

                        output.accept(ModItems.CLOTH_FIST_WRAPS);

                        output.accept(ModItems.BLACK_IRON_SWORD);
                        output.accept(ModItems.BLACK_IRON_BLADE);
                        output.accept(ModItems.BLACK_IRON_CHAKRAM);
                        output.accept(ModItems.BLACK_IRON_SCYTHE);
                        output.accept(ModItems.BLACK_IRON_PICKAXE);
                        output.accept(ModItems.BLACK_IRON_SHOVEL);
                        output.accept(ModItems.BLACK_IRON_AXE);
                        output.accept(ModItems.BLACK_IRON_HOE);
                        output.accept(ModItems.BLACK_IRON_SPEAR);

                        output.accept(ModItems.FROST_SILVER_SWORD);
                        output.accept(ModItems.FROST_SILVER_BLADE);
                        output.accept(ModItems.FROST_SILVER_CHAKRAM);
                        output.accept(ModItems.FROST_SILVER_SCYTHE);
                        output.accept(ModItems.FROST_SILVER_PICKAXE);
                        output.accept(ModItems.FROST_SILVER_SHOVEL);
                        output.accept(ModItems.FROST_SILVER_AXE);
                        output.accept(ModItems.FROST_SILVER_HOE);
                        output.accept(ModItems.FROST_SILVER_SPEAR);


                        output.accept(ModItems.SPIRITUAL_STONE_SWORD);
                        output.accept(ModItems.SPIRITUAL_STONE_BLADE);
                        output.accept(ModItems.SPIRITUAL_STONE_CHAKRAM);
                        output.accept(ModItems.SPIRITUAL_STONE_SCYTHE);
                        output.accept(ModItems.SPIRITUAL_STONE_PICKAXE);
                        output.accept(ModItems.SPIRITUAL_STONE_SHOVEL);
                        output.accept(ModItems.SPIRITUAL_STONE_AXE);
                        output.accept(ModItems.SPIRITUAL_STONE_HOE);
                        output.accept(ModItems.SPIRITUAL_STONE_SPEAR);

                        output.accept(ModItems.JADE_SCYTHE);



                    }).build());

    @SuppressWarnings("unused")
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ASCENSION_BLOCKS_TAB = CREATIVE_MODE_TABS.register("ascension_blocks_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModBlocks.BLACK_IRON_BLOCK.get()))
                    .title(Component.translatable("creativetab.ascension.blocks"))
                    .displayItems((_, output) -> {
                        output.accept(ModBlocks.BLOODLINE_STELE);
                        output.accept(ModBlocks.PHYSIQUE_STELE);
                        output.accept(ModBlocks.TECHNIQUE_STELE);


                        output.accept(ModBlocks.SPIRITUAL_STONE_CLUSTER);
                        output.accept(ModBlocks.SPIRIT_VEIN);
                        output.accept(ModBlocks.JADE_BLOCK);
                        output.accept(ModBlocks.JADE_ORE);
                        output.accept(ModBlocks.BLACK_IRON_BLOCK);
                        output.accept(ModBlocks.BLACK_IRON_ORE);
                        output.accept(ModBlocks.FROST_SILVER_BLOCK);
                        output.accept(ModBlocks.FROST_SILVER_ORE);
                        output.accept(ModBlocks.AUCTION_HOUSE_CORE);
                        output.accept(ModBlocks.AUCTION_BIDDER);

                        output.accept(ModBlocks.PEACH_LOG);
                        output.accept(ModBlocks.PEACH_WOOD);
                        output.accept(ModBlocks.STRIPPED_PEACH_LOG);
                        output.accept(ModBlocks.STRIPPED_PEACH_WOOD);
                        output.accept(ModBlocks.PEACH_PLANKS);
                        output.accept(ModBlocks.PEACH_STAIRS);
                        output.accept(ModBlocks.PEACH_SLAB);
                        output.accept(ModBlocks.PEACH_FENCE);
                        output.accept(ModBlocks.PEACH_FENCE_GATE);
                        output.accept(ModBlocks.PEACH_DOOR);
                        output.accept(ModBlocks.PEACH_TRAPDOOR);
                        output.accept(ModBlocks.PEACH_PRESSURE_PLATE);
                        output.accept(ModBlocks.PEACH_BUTTON);
                        output.accept(ModBlocks.PEACH_LEAVES);

                        output.accept(ModBlocks.PEACH_SAPLING);

                        output.accept(ModBlocks.IRONWOOD_LOG);
                        output.accept(ModBlocks.IRONWOOD_WOOD);
                        output.accept(ModBlocks.STRIPPED_IRONWOOD_LOG);
                        output.accept(ModBlocks.STRIPPED_IRONWOOD_WOOD);

                        output.accept(ModBlocks.IRONWOOD_PLANKS);
                        output.accept(ModBlocks.IRONWOOD_STAIRS);
                        output.accept(ModBlocks.IRONWOOD_SLAB);
                        output.accept(ModBlocks.IRONWOOD_FENCE);
                        output.accept(ModBlocks.IRONWOOD_FENCE_GATE);
                        output.accept(ModBlocks.IRONWOOD_DOOR);
                        output.accept(ModBlocks.IRONWOOD_TRAPDOOR);
                        output.accept(ModBlocks.IRONWOOD_PRESSURE_PLATE);
                        output.accept(ModBlocks.IRONWOOD_BUTTON);
                        output.accept(ModBlocks.IRONWOOD_LEAVES);

                        output.accept(ModBlocks.IRONWOOD_SAPLING);

                        output.accept(ModBlocks.FERMENTING_BARREL);

                        ModBlocks.CUSHIONS.forEach(output::accept);


                    }).build());

    @SuppressWarnings("unused")
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ASCENSION_ALCHEMY_TAB = CREATIVE_MODE_TABS.register("ascension_alchemy_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.LINGZHI_MUSHROOM.get()))
                    .title(Component.translatable("creativetab.ascension.alchemy"))
                    .displayItems((_, output) -> {
                        output.accept(ModBlocks.CULTIVATION_SOIL);
                        output.accept(ModBlocks.ALCHEMY_FURNACE);
                        output.accept(ModBlocks.INSIGHT_ALCHEMY_FURNACE);
                        output.accept(ModItems.JADE_DEW_GRASS);
                        output.accept(ModItems.JADE_DEW_GRASS_SEEDS);
                        output.accept(ModItems.GINSENG);
                        output.accept(ModItems.FIRE_GINSENG);
                        output.accept(ModItems.SNOW_GINSENG);
                        output.accept(ModItems.NINE_SUN_FIRE_ROOT);
                        output.accept(ModItems.MOONWELL_JADE_LOTUS);
                        output.accept(ModItems.FROSTGLASS_LOTUS);
                        output.accept(ModItems.HEAVENLY_THUNDER_PEACH);
                        output.accept(ModBlocks.LINGZHI_MUSHROOM_B);
                        output.accept(ModItems.LINGZHI_MUSHROOM);
                        output.accept(ModBlocks.BLOOD_LINGZHI_MUSHROOM_B);
                        output.accept(ModItems.BLOOD_LINGZHI_MUSHROOM);
                        output.accept(ModItems.WHITE_JADE_ORCHID);
                        output.accept(ModItems.PEACH);
                        output.accept(ModItems.PILL_RESIDUE);


                    }).build());

























    @SubscribeEvent
    public static void buildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.insertAfter(Items.WOODEN_SWORD.getDefaultInstance(), ModItems.WOODEN_BLADE.get().asItem().getDefaultInstance(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(Items.STONE_SWORD.getDefaultInstance(), ModItems.STONE_BLADE.get().asItem().getDefaultInstance(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(Items.COPPER_SWORD.getDefaultInstance(), ModItems.COPPER_BLADE.get().asItem().getDefaultInstance(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(Items.IRON_SWORD.getDefaultInstance(), ModItems.IRON_BLADE.get().asItem().getDefaultInstance(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(Items.GOLDEN_SWORD.getDefaultInstance(), ModItems.GOLD_BLADE.get().asItem().getDefaultInstance(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(Items.DIAMOND_SWORD.getDefaultInstance(), ModItems.DIAMOND_BLADE.get().asItem().getDefaultInstance(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(Items.NETHERITE_SWORD.getDefaultInstance(), ModItems.NETHERITE_BLADE.get().asItem().getDefaultInstance(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);

            event.insertAfter(ModItems.COPPER_BLADE.get().asItem().getDefaultInstance(),
                    ModItems.COPPER_CHAKRAM.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(ModItems.IRON_BLADE.get().asItem().getDefaultInstance(),
                    ModItems.IRON_CHAKRAM.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(ModItems.GOLD_BLADE.get().asItem().getDefaultInstance(),
                    ModItems.GOLDEN_CHAKRAM.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(ModItems.DIAMOND_BLADE.get().asItem().getDefaultInstance(),
                    ModItems.DIAMOND_CHAKRAM.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(ModItems.NETHERITE_BLADE.get().asItem().getDefaultInstance(),
                    ModItems.NETHERITE_CHAKRAM.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);

            event.insertAfter(ModItems.COPPER_CHAKRAM.get().asItem().getDefaultInstance(),
                    ModItems.COPPER_SCYTHE.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(ModItems.IRON_CHAKRAM.get().asItem().getDefaultInstance(),
                    ModItems.IRON_SCYTHE.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(ModItems.GOLDEN_CHAKRAM.get().asItem().getDefaultInstance(),
                    ModItems.GOLDEN_SCYTHE.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(ModItems.DIAMOND_CHAKRAM.get().asItem().getDefaultInstance(),
                    ModItems.DIAMOND_SCYTHE.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.insertAfter(ModItems.NETHERITE_CHAKRAM.get().asItem().getDefaultInstance(),
                    ModItems.NETHERITE_SCYTHE.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }

        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.TREASURE_RAT_SPAWN_EGG);
            event.accept(ModItems.MALE_CULTIVATOR_SPAWN_EGG);
            event.accept(ModItems.FEMALE_CULTIVATOR_SPAWN_EGG);
            event.accept(ModItems.SECT_ELDER_SPAWN_EGG);
            event.accept(ModItems.SECT_MASTER_SPAWN_EGG);

            event.accept(ModItems.YOUNG_MASTER_SPAWN_EGG);
        }
    }












    @SuppressWarnings("unused")
    public static final Supplier<CreativeModeTab> PHYSIQUE_TRANSFERS_TAB = CREATIVE_MODE_TABS.register("physique_transfers_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.PHYSIQUE_ESSENCE.get()))
                    .title(Component.translatable("creativetab.ascension.physique_transfers"))
                    .displayItems((itemDisplayParameters, output) ->
                            itemDisplayParameters.holders()
                                    .lookupOrThrow(CoreRegistries.PHYSIQUE_REGISTRY.key())
                                    .listElements()
                                    .filter(holder -> !holder.is(ModTags.Physiques.HIDDEN))
                                    .forEach(holder -> {
                                        Identifier physiqueId = holder.key().identifier();
                                        ItemStack stack = new ItemStack(ModItems.PHYSIQUE_ESSENCE.get());
                                        stack.set(AscensionComponents.REGISTRY_ID_HOLDER.get(), physiqueId);
                                        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.ascension.physique_essence.named", holder.value().getName(null)));
                                        output.accept(stack);
                                    }))
                    .build());

    @SuppressWarnings("unused")
    public static final Supplier<CreativeModeTab> BLOODLINE_TRANSFERS_TAB = CREATIVE_MODE_TABS.register("bloodline_transfers_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.BLOODLINE_ESSENCE.get()))
                    .title(Component.translatable("creativetab.ascension.bloodline_transfers"))
                    .displayItems((itemDisplayParameters, output) ->
                            itemDisplayParameters.holders()
                                    .lookupOrThrow(CoreRegistries.BLOODLINE_REGISTRY.key())
                                    .listElements()
                                    .filter(holder -> !holder.is(ModTags.Bloodlines.HIDDEN))
                                    .forEach(holder -> {
                                        Identifier bloodlineId = holder.key().identifier();
                                        ItemStack stack = new ItemStack(ModItems.BLOODLINE_ESSENCE.get());
                                        stack.set(AscensionComponents.REGISTRY_ID_HOLDER.get(), bloodlineId);
                                        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.ascension.bloodline_essence.named", holder.value().getName(null)));
                                        stack.set(AscensionComponents.PURITY.get(), 100);
                                        output.accept(stack);
                                    }))
                    .build());

    @SuppressWarnings("unused")
    public static final Supplier<CreativeModeTab> TECHNIQUE_TRANSFERS_TAB = CREATIVE_MODE_TABS.register("technique_transfers_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.TECHNIQUE_MANUAL.get()))
                    .title(Component.translatable("creativetab.ascension.technique_transfers"))
                    .displayItems((itemDisplayParameters, output) ->
                            itemDisplayParameters.holders()
                                    .lookupOrThrow(CoreRegistries.TECHNIQUE_REGISTRY.key())
                                    .listElements()
                                    .filter(holder -> !holder.is(ModTags.Techniques.HIDDEN))
                                    .forEach(holder -> {
                                        Identifier techniqueId = holder.key().identifier();
                                        ItemStack stack = new ItemStack(ModItems.TECHNIQUE_MANUAL.get());
                                        stack.set(AscensionComponents.REGISTRY_ID_HOLDER.get(), techniqueId);
                                        stack.set(DataComponents.ITEM_NAME, holder.value() instanceof AlchemyTechnique ? holder.value().getName(null)
                                                : Component.translatable("item.ascension.technique_manual.named", holder.value().getName(null)));
                                        output.accept(stack);
                                    }))
                    .build());

    @SuppressWarnings("unused")
    public static final Supplier<CreativeModeTab> TECHNIQUE_PAGES_TAB = CREATIVE_MODE_TABS.register("technique_pages_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.TECHNIQUE_PAGE.get()))
                    .title(Component.translatable("creativetab.ascension.technique_pages"))
                    .displayItems((itemDisplayParameters, output) -> {
                        // the binder comes first, then every page of every lost technique
                        output.accept(ModItems.TECHNIQUE_BINDER);
                        itemDisplayParameters.holders()
                                .lookupOrThrow(CoreRegistries.TECHNIQUE_REGISTRY.key())
                                .listElements()
                                .filter(holder -> !holder.is(ModTags.Techniques.HIDDEN))
                                .forEach(holder -> {
                                    if (holder.value() instanceof Paged paged) {
                                        Identifier techniqueId = holder.key().identifier();
                                        for (int index = 0; index < paged.pages().amount(); index++) {
                                            output.accept(TechniquePageItems.page(techniqueId, holder.value(), index));
                                        }
                                    }
                                });
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);

        eventBus.addListener(ModCreativeModeTabs::buildCreativeModeTabContents);
    }
}

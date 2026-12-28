package net.zic.ascension.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.blocks.ModBlocks;
import net.zic.ascension.common.blocks.inheritance.InheritanceSteleBlock;
import net.zic.ascension.worldgen.dimension.inheritance.InheritanceTier;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

public final class AscSteleLootProvider {
    private AscSteleLootProvider() {
    }

    public static final class Blocks extends BlockLootSubProvider {
        public Blocks(HolderLookup.Provider registries) {
            super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
        }

        @Override
        protected void generate() {
            for (Block block : steles()) {
                add(block, createSinglePropConditionTable(block, InheritanceSteleBlock.HALF, DoubleBlockHalf.LOWER));
            }
        }

        @Override
        protected Iterable<Block> getKnownBlocks() {
            return steles();
        }

        private static List<Block> steles() {
            return List.of(ModBlocks.TECHNIQUE_STELE.get(), ModBlocks.PHYSIQUE_STELE.get(), ModBlocks.BLOODLINE_STELE.get());
        }
    }

    public static final class Tiers implements LootTableSubProvider {
        private record Drop(Item item, int weight, int min, int max) {
        }

        private record TierLoot(int minRolls, int maxRolls, List<Drop> drops) {
        }

        private static final Map<InheritanceTier, TierLoot> LOOT = Map.of(
                InheritanceTier.ORDINARY, new TierLoot(2, 4, List.of(
                        new Drop(Items.IRON_INGOT, 10, 4, 10),
                        new Drop(Items.GOLD_INGOT, 6, 2, 6),
                        new Drop(Items.EMERALD, 5, 2, 6),
                        new Drop(Items.EXPERIENCE_BOTTLE, 8, 4, 10),
                        new Drop(Items.GOLDEN_APPLE, 2, 1, 1))),
                InheritanceTier.PROFOUND, new TierLoot(3, 5, List.of(
                        new Drop(Items.GOLD_INGOT, 8, 6, 14),
                        new Drop(Items.DIAMOND, 6, 1, 3),
                        new Drop(Items.EXPERIENCE_BOTTLE, 8, 8, 16),
                        new Drop(Items.GOLDEN_APPLE, 3, 1, 2),
                        new Drop(Items.NETHERITE_SCRAP, 1, 1, 1))),
                InheritanceTier.HEAVEN, new TierLoot(3, 5, List.of(
                        new Drop(Items.DIAMOND, 8, 3, 6),
                        new Drop(Items.EXPERIENCE_BOTTLE, 8, 16, 32),
                        new Drop(Items.GOLDEN_APPLE, 4, 2, 4),
                        new Drop(Items.NETHERITE_SCRAP, 3, 1, 2),
                        new Drop(Items.ENCHANTED_GOLDEN_APPLE, 1, 1, 1))),
                InheritanceTier.SAINT, new TierLoot(4, 6, List.of(
                        new Drop(Items.DIAMOND, 6, 6, 12),
                        new Drop(Items.NETHERITE_SCRAP, 5, 2, 4),
                        new Drop(Items.EXPERIENCE_BOTTLE, 8, 32, 48),
                        new Drop(Items.ENCHANTED_GOLDEN_APPLE, 3, 1, 2),
                        new Drop(Items.NETHERITE_INGOT, 1, 1, 1))),
                InheritanceTier.GOD, new TierLoot(4, 6, List.of(
                        new Drop(Items.DIAMOND_BLOCK, 5, 2, 4),
                        new Drop(Items.NETHERITE_INGOT, 5, 1, 3),
                        new Drop(Items.EXPERIENCE_BOTTLE, 8, 48, 64),
                        new Drop(Items.ENCHANTED_GOLDEN_APPLE, 4, 2, 3),
                        new Drop(Items.NETHER_STAR, 1, 1, 1))),
                InheritanceTier.HEAVENS_PATH, new TierLoot(5, 7, List.of(
                        new Drop(Items.NETHERITE_BLOCK, 4, 1, 2),
                        new Drop(Items.NETHER_STAR, 4, 1, 2),
                        new Drop(Items.ENCHANTED_GOLDEN_APPLE, 5, 3, 5),
                        new Drop(Items.EXPERIENCE_BOTTLE, 8, 64, 64),
                        new Drop(Items.TOTEM_OF_UNDYING, 2, 1, 1),
                        new Drop(Items.BEACON, 1, 1, 1))));

        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            for (InheritanceTier tier : InheritanceTier.values()) {
                TierLoot loot = LOOT.get(tier);
                LootPool.Builder pool = LootPool.lootPool().setRolls(UniformGenerator.between(loot.minRolls(), loot.maxRolls()));
                for (Drop drop : loot.drops()) {
                    LootItem.Builder<?> entry = LootItem.lootTableItem(drop.item()).setWeight(drop.weight());
                    if (drop.max() > 1) {
                        entry.apply(SetItemCountFunction.setCount(UniformGenerator.between(drop.min(), drop.max())));
                    }
                    pool.add(entry);
                }
                output.accept(ResourceKey.create(Registries.LOOT_TABLE,
                                Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, tier.lootTablePath())),
                        LootTable.lootTable().withPool(pool));
            }
        }
    }
}
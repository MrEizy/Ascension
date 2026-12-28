package net.zic.ascension.datagen;

import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.datagen.mob_cultivation.MobCultivationLootDataProvider;
import net.zic.ascension.datagen.mob_cultivation.MobCultivationProfileDataProvider;
import net.zic.ascension.datagen.tooltips.AscClassificationDataProvider;
import net.zic.ascension.datagen.tooltips.AscTooltipDataProvider;
import net.zic.ascension.datagen.villager.AscVillagerTradeTags;

import java.util.Collections;
import java.util.List;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public class AscDataGen {
    @SubscribeEvent
    public static void gatherClientData(GatherDataEvent.Client event) {
        DataGenerator generator = event.getGenerator();
        PackOutput packOutput = generator.getPackOutput();
        var lookupProvider = event.getLookupProvider();
        AscDatapackProvider datapackProvider = new AscDatapackProvider(packOutput, lookupProvider);

        generator.addProvider(true, new AscLangProvider(packOutput));
        generator.addProvider(true, new LootTableProvider(packOutput, Collections.emptySet(),
                List.of(
                        new LootTableProvider.SubProviderEntry(AscBlockLootTableProvider::new, LootContextParamSets.BLOCK),
                        new LootTableProvider.SubProviderEntry(AscSteleLootProvider.Blocks::new, LootContextParamSets.BLOCK),
                        new LootTableProvider.SubProviderEntry(_ -> new AscSteleLootProvider.Tiers(), LootContextParamSets.CHEST),
                        new LootTableProvider.SubProviderEntry(AscEntityLootTableProvider::new, LootContextParamSets.ENTITY),
                        new LootTableProvider.SubProviderEntry(AscChestLootTableProvider::new, LootContextParamSets.CHEST),
                        new LootTableProvider.SubProviderEntry(_ -> new AscAddedLootTableProvider(), LootContextParamSets.ENTITY)),
                datapackProvider.getRegistryProvider()));
        generator.addProvider(true, new AscGlobalLootModifierProvider(packOutput, lookupProvider));

        generator.addProvider(true, new AscRecipeProvider.Runner(packOutput, lookupProvider));

        generator.addProvider(true, datapackProvider);

        generator.addProvider(true, new AscModelProvider(packOutput));
        generator.addProvider(true, new AscBlockTagProvider(packOutput, lookupProvider));
        generator.addProvider(true, new AscItemTagProvider(packOutput, lookupProvider));
        generator.addProvider(true, new AscEntityTypeTagProvider(packOutput, lookupProvider));
        generator.addProvider(true, new AscBiomeTagProvider(packOutput, datapackProvider.getRegistryProvider()));
        generator.addProvider(true, new AscStructureTagProvider(packOutput, datapackProvider.getRegistryProvider()));
        generator.addProvider(true, new AscWorldPresetTagProvider(packOutput));
        generator.addProvider(true, new MobCultivationProfileDataProvider(packOutput));
        generator.addProvider(true, new MobCultivationLootDataProvider(packOutput));
        generator.addProvider(true, new AscTooltipDataProvider(packOutput, AscensionCraft.MOD_ID));
        generator.addProvider(true, new AscClassificationDataProvider(packOutput, AscensionCraft.MOD_ID));
        generator.addProvider(true, new AscVillagerTradeTags(packOutput, lookupProvider));
    }



}
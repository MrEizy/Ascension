package net.zic.ascension;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zic.ascension.api.ascension.core.CoreAttachments;
import net.zic.ascension.api.ascension.core.CoreDataSources;
import net.zic.ascension.common.ModCreativeModeTabs;
import net.zic.ascension.common.blocks.ModBlocks;
import net.zic.ascension.common.blocks.entity.AscBlockEntities;
import net.zic.ascension.common.entities.AscEntities;
import net.zic.ascension.common.fluids.AscFluidTypes;
import net.zic.ascension.common.fluids.AscFluids;
import net.zic.ascension.common.gui.menus.AscMenuTypes;
import net.zic.ascension.common.item.ModItems;
import net.zic.ascension.common.particle.AscensionParticles;
import net.zic.ascension.common.data_attachements.AscensionAttachments;
import net.zic.ascension.common.command.AscensionCommand;
import net.zic.ascension.common.command.commands.StatDisplayCommand;
import net.zic.ascension.common.command.commands.AuctionCommand;
import net.zic.ascension.common.item.components.AscensionComponents;
import net.zic.ascension.common.sounds.AscSounds;
import net.zic.ascension.common.util.AscensionAttributes;
import net.zic.ascension.datagen.loot.ModLootModifiers;
import net.zic.ascension.configuration.mob_traits.traits.AscensionTraitTypes;
import net.zic.ascension.impl.datapack.tribulation.AscensionTribulationResolutionActionTypes;
import net.zic.ascension.impl.datapack.tribulation.AscensionTribulationTypes;
import net.zic.ascension.network.auction.AuctionActionPacket;
import net.zic.ascension.network.auction.AuctionInboxActionPacket;
import net.zic.ascension.network.auction.AuctionScreenPacket;
import net.zic.ascension.network.auction.BidAuctionPacket;
import net.zic.ascension.network.auction.CreateAuctionPacket;
import net.zic.ascension.network.alchemy.ClientboundMedicinalCultivationProgressPacket;
import net.zic.ascension.network.alchemy.ServerboundStabilizationHitPacket;
import net.zic.ascension.network.alchemy.ClientboundStabilizationHitResultPacket;
import net.zic.ascension.network.render.ClientboundRenderEffectPacket;
import net.zic.ascension.network.tribulation.ClientboundTribulationAddPacket;
import net.zic.ascension.network.tribulation.ClientboundTribulationRemovePacket;
import net.zic.ascension.network.tribulation.ClientboundTribulationUpdatePacket;
import net.zic.ascension.impl.datapack.alchemy.AlchemyMaterialProviders;
import net.zic.ascension.network.*;
import net.zic.ascension.network.npc.NpcDialoguePacket;
import net.zic.ascension.network.npc.NpcActionPacket;
import net.zic.ascension.impl.core.entity.AscensionStats;

import net.zic.ascension.impl.datapack.bloodline.AscensionBloodlineTypes;
import net.zic.ascension.impl.datapack.path.AscensionPathTypes;
import net.zic.ascension.impl.datapack.golden_core.AscensionGoldenCoreTypes;
import net.zic.ascension.impl.datapack.physique.AscensionPhysiqueTypes;
import net.zic.ascension.impl.datapack.progression.AscensionProgressActionConditionTypes;
import net.zic.ascension.impl.datapack.requirement.AscensionRequirementTypes;
import net.zic.ascension.impl.datapack.progression.AscensionProgressActionTypes;
import net.zic.ascension.impl.datapack.skill.AscensionSkillTypes;
import net.zic.ascension.impl.datapack.technique.AscensionTechniqueTypes;
import net.zic.ascension.impl.value.source.AscensionScaledValueSourceTypes;
import net.zic.ascension.impl.resource.AscensionResourceTypes;
import net.zic.ascension.impl.datapack.skill.AscensionSkillActionTypes;
import net.zic.ascension.impl.datapack.targeting.AscensionTargetingTypes;
import net.zic.ascension.impl.datapack.effect.AscensionSkillEffectModuleTypes;
import net.zic.ascension.common.effects.ModEffects;
import net.zic.ascension.impl.datapack.projectile.AscensionProjectileBehaviorTypes;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;
import net.zic.ascension.world_protection.storage.WorldProtectionStorage;
import net.zic.ascension.worldgen.AscFeatures;
import net.zic.ascension.worldgen.density.AscDensityFunctionTypes;
import net.zic.ascension.worldgen.AscTreeDecoratorTypes;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import java.util.HashMap;
import java.util.Map;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
@Mod(AscensionCraft.MOD_ID)
public class AscensionCraft {

    public static float hue;
    public static final String MOD_ID = "ascension";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final Map<String, String> SECT_DATA = new HashMap<>();

    public static Identifier prefix(String name){
        return Identifier.fromNamespaceAndPath(MOD_ID, name);
    }


    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.

    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, MOD_ID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(BuiltInRegistries.DATA_COMPONENT_TYPE, MOD_ID);

    public void register(IEventBus modEventBus){
        COMPONENTS.register(modEventBus);
        RECIPES.register(modEventBus);
        CoreDataSources.register(modEventBus);
        CoreAttachments.register(modEventBus);
        WorldProtectionStorage.register(modEventBus);

        AscensionPhysiqueTypes.register(modEventBus);
        AlchemyMaterialProviders.register(modEventBus);
        AscensionAttachments.register(modEventBus);
        AscensionComponents.register(modEventBus);
        AscensionParticles.register(modEventBus);

        AscMenuTypes.register(modEventBus);

        AscSounds.register(modEventBus);



        AscFluidTypes.register(modEventBus);
        AscFluids.register(modEventBus);


        AscEntities.register(modEventBus);

        ModItems.register(modEventBus);
        ModBlocks.register(modEventBus);
        AscBlockEntities.register(modEventBus);

        AscDensityFunctionTypes.register(modEventBus);
        AscFeatures.register(modEventBus);
        AscTreeDecoratorTypes.register(modEventBus);

        ModCreativeModeTabs.register(modEventBus);


        AscensionStats.register(modEventBus);

        AscensionBloodlineTypes.register(modEventBus);
        AscensionProgressActionTypes.register(modEventBus);
        AscensionProgressActionConditionTypes.register(modEventBus);
        AscensionRequirementTypes.register(modEventBus);
        AscensionSkillTypes.register(modEventBus);
        AscensionTechniqueTypes.register(modEventBus);
        AscensionPathTypes.register(modEventBus);
        AscensionGoldenCoreTypes.register(modEventBus);
        AscensionTribulationTypes.register(modEventBus);
        AscensionTribulationResolutionActionTypes.register(modEventBus);

        AscensionScaledValueSourceTypes.register(modEventBus);
        AscensionResourceTypes.register(modEventBus);
        AscensionSkillActionTypes.register(modEventBus);
        AscensionTargetingTypes.register(modEventBus);
        AscensionSkillEffectModuleTypes.register(modEventBus);
        ModEffects.register(modEventBus);
        AscensionProjectileBehaviorTypes.register(modEventBus);

        AscensionAttributes.register(modEventBus);

        ModLootModifiers.register(modEventBus);





        AscensionTraitTypes.register(modEventBus);
    }

    public AscensionCraft(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::onLoadComplete);




        register(modEventBus);
        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC, "ascension/Ascension-Common.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.CULTIVATION_SPEC, "ascension/Ascension-Cultivation.toml");
        modContainer.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC, "ascension/Ascension-Client.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, Config.ALCHEMY_SERVER_SPEC, "ascension/Ascension-Alchemy.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, Config.MOB_CULTIVATION_SERVER_SPEC, "ascension/Ascension-Mob-Cultivation.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, WorldProtectionConfig.SPEC, "ascension/Ascension-World-Protection.toml");

        modContainer.registerConfig(ModConfig.Type.COMMON, AscCommonConfig.SPEC, "ascension/AscCommonConfig.toml");


    }


    public void onLoadComplete(FMLLoadCompleteEvent event) {

        // Subject to change
        /*
        EntityAttributeManager.changeAttributeRange(1.0, Double.MAX_VALUE, (RangedAttribute) Attributes.MAX_HEALTH.value());
        EntityAttributeManager.changeAttributeRange(0.0, Double.MAX_VALUE, (RangedAttribute) Attributes.ATTACK_DAMAGE.value());
        EntityAttributeManager.changeAttributeRange(0.0, Double.MAX_VALUE, (RangedAttribute) Attributes.ARMOR.value());
        EntityAttributeManager.changeAttributeRange(0.0, Double.MAX_VALUE, (RangedAttribute) Attributes.ARMOR_TOUGHNESS.value());
        EntityAttributeManager.changeAttributeRange(0.0, Double.MAX_VALUE, (RangedAttribute) Attributes.SAFE_FALL_DISTANCE.value());

        EntityAttributeManager.changeAttributeRange(0.0, 100.0, (RangedAttribute) Attributes.MOVEMENT_SPEED.value());
        EntityAttributeManager.changeAttributeRange(0.0, 100.0, (RangedAttribute) Attributes.JUMP_STRENGTH.value());


         */
    }

    private void commonSetup(final FMLCommonSetupEvent event) {

    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event) {

    }


    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event){
        StatDisplayCommand.register(event.getDispatcher());
        AscensionCommand.register(event.getDispatcher());
        AuctionCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerLaunch(ServerStartedEvent event){





    }






    @EventBusSubscriber(modid = AscensionCraft.MOD_ID)
    public static class ModEvents {

        @SubscribeEvent
        public static void onEntityAttributeModificationEvent(final EntityAttributeModificationEvent event) {
            for (EntityType<? extends LivingEntity> type : event.getTypes()) {
                if (type == EntityType.PLAYER) continue;
                if (!event.has(type, AscensionAttributes.MAX_QI)) {
                    event.add(type, AscensionAttributes.MAX_QI);
                }
                if (!event.has(type, AscensionAttributes.QI_REGEN_RATE)) {
                    event.add(type, AscensionAttributes.QI_REGEN_RATE);
                }
            }

            event.add(
                    EntityType.PLAYER,
                    AscensionAttributes.MAX_QI
            );
            event.add(
                    EntityType.PLAYER,
                    AscensionAttributes.QI_REGEN_RATE
            );
            event.add(
                    EntityType.PLAYER,
                    AscensionAttributes.HEALTH_REGEN_RATE
            );
            event.add(
                    EntityType.PLAYER,
                    AscensionAttributes.STAMINA_REGEN_RATE
            );
            event.add(
                    EntityType.PLAYER,
                    AscensionAttributes.STAMINA_REGEN_DELAY
            );
            event.add(
                    EntityType.PLAYER,
                    AscensionAttributes.MAX_STAMINA
            );
        }




        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar(AscensionCraft.MOD_ID);
            registrar.playToServer(NpcActionPacket.TYPE, NpcActionPacket.STREAM_CODEC, NpcActionPacket::handle);
            registrar.playToClient(NpcDialoguePacket.TYPE, NpcDialoguePacket.STREAM_CODEC, NpcDialoguePacket::handle);

            registrar.playToClient(
                    AuctionScreenPacket.TYPE,
                    AuctionScreenPacket.STREAM_CODEC,
                    AuctionScreenPacket::handle
            );
            registrar.playToServer(
                    CreateAuctionPacket.TYPE,
                    CreateAuctionPacket.STREAM_CODEC,
                    CreateAuctionPacket::handle
            );
            registrar.playToServer(
                    BidAuctionPacket.TYPE,
                    BidAuctionPacket.STREAM_CODEC,
                    BidAuctionPacket::handle
            );
            registrar.playToServer(
                    AuctionActionPacket.TYPE,
                    AuctionActionPacket.STREAM_CODEC,
                    AuctionActionPacket::handle
            );
            registrar.playToServer(
                    AuctionInboxActionPacket.TYPE,
                    AuctionInboxActionPacket.STREAM_CODEC,
                    AuctionInboxActionPacket::handle
            );

            registrar.playToServer(
                    CycleDropModePacket.TYPE,
                    CycleDropModePacket.STREAM_CODEC,
                    CycleDropModePacket::handle
            );
            registrar.playToServer(
                    CycleShapePacket.TYPE,
                    CycleShapePacket.STREAM_CODEC,
                    CycleShapePacket::handle
            );
            registrar.playToServer(
                    UpdateSkillSlotPacket.TYPE,
                    UpdateSkillSlotPacket.STREAM_CODEC,
                    UpdateSkillSlotPacket::handle
            );
            registrar.playToServer(
                    SelectSkillSlotPacket.TYPE,
                    SelectSkillSlotPacket.STREAM_CODEC,
                    SelectSkillSlotPacket::handle
            );            registrar.playToServer(
                    ServerboundSelectManualModePacket.TYPE,
                    ServerboundSelectManualModePacket.STREAM_CODEC,
                    ServerboundSelectManualModePacket::handle
            );
            registrar.playToServer(
                    ServerboundCastManualModePacket.TYPE,
                    ServerboundCastManualModePacket.STREAM_CODEC,
                    ServerboundCastManualModePacket::handle
            );
            registrar.playToServer(
                    TogglePassiveSkillPacket.TYPE,
                    TogglePassiveSkillPacket.STREAM_CODEC,
                    TogglePassiveSkillPacket::handle
            );
            registrar.playToServer(
                    WeaponSwingRequestPacket.TYPE,
                    WeaponSwingRequestPacket.STREAM_CODEC,
                    WeaponSwingRequestPacket::handle
            );

            registrar.playToServer(
                    UpdateAttributeSuppressionPacket.TYPE,
                    UpdateAttributeSuppressionPacket.STREAM_CODEC,
                    UpdateAttributeSuppressionPacket::handle
            );

            registrar.playToClient(
                    OpenStarterSelectionPacket.TYPE,
                    OpenStarterSelectionPacket.STREAM_CODEC,
                    OpenStarterSelectionPacket::handle
            );

            registrar.playToClient(
                    RuntimeVisualPacket.TYPE,
                    RuntimeVisualPacket.STREAM_CODEC,
                    RuntimeVisualPacket::handle
            );
            registrar.playToServer(
                    ServerboundStabilizationHitPacket.TYPE,
                    ServerboundStabilizationHitPacket.STREAM_CODEC,
                    ServerboundStabilizationHitPacket::handle
            );
            registrar.playToClient(
                    ClientboundStabilizationHitResultPacket.TYPE,
                    ClientboundStabilizationHitResultPacket.STREAM_CODEC,
                    ClientboundStabilizationHitResultPacket::handle
            );
            registrar.playToClient(
                    ClientboundMedicinalCultivationProgressPacket.TYPE,
                    ClientboundMedicinalCultivationProgressPacket.STREAM_CODEC,
                    ClientboundMedicinalCultivationProgressPacket::handle
            );
            registrar.playToClient(
                    SwordFlightStatePacket.TYPE,
                    SwordFlightStatePacket.STREAM_CODEC,
                    SwordFlightStatePacket::handle
            );
            registrar.playToClient(
                    LightningFlashPacket.TYPE,
                    LightningFlashPacket.STREAM_CODEC,
                    LightningFlashPacket::handle
            );
            registrar.playToClient(
                    QiCoatingSyncPacket.TYPE,
                    QiCoatingSyncPacket.STREAM_CODEC,
                    QiCoatingSyncPacket::handle
            );
            registrar.playToClient(
                    QiStepStatePacket.TYPE,
                    QiStepStatePacket.STREAM_CODEC,
                    QiStepStatePacket::handle
            );
            registrar.playToClient(
                    QiStepPlatePacket.TYPE,
                    QiStepPlatePacket.STREAM_CODEC,
                    QiStepPlatePacket::handle
            );
            registrar.playToClient(
                    PlayerOneShotAnimationPacket.TYPE,
                    PlayerOneShotAnimationPacket.STREAM_CODEC,
                    PlayerOneShotAnimationPacket::handle
            );
            registrar.playToServer(
                    SwordControlDistancePacket.TYPE,
                    SwordControlDistancePacket.STREAM_CODEC,
                    SwordControlDistancePacket::handle
            );
            registrar.playToServer(
                    QiStepActionPacket.TYPE,
                    QiStepActionPacket.STREAM_CODEC,
                    QiStepActionPacket::handle
            );
            registrar.playToServer(
                    ServerboundToolChargeReleasePacket.TYPE,
                    ServerboundToolChargeReleasePacket.STREAM_CODEC,
                    ServerboundToolChargeReleasePacket::handle
            );

            registrar.playToServer(
                    ChooseStarterOptionPacket.TYPE,
                    ChooseStarterOptionPacket.STREAM_CODEC,
                    ChooseStarterOptionPacket::handle
            );

            registrar.playToClient(
                    SphericalDestructionPayload.TYPE,
                    SphericalDestructionPayload.CODEC,
                    SphericalDestructionPayload::handle
            );
            registrar.playToClient(
                    SphericalProjectilePayload.TYPE,
                    SphericalProjectilePayload.CODEC,
                    SphericalProjectilePayload::handle
            );
            registrar.playToClient(
                    ClientboundTribulationAddPacket.TYPE,
                    ClientboundTribulationAddPacket.STREAM_CODEC,
                    ClientboundTribulationAddPacket::handle
            );
            registrar.playToClient(
                    ClientboundTribulationUpdatePacket.TYPE,
                    ClientboundTribulationUpdatePacket.STREAM_CODEC,
                    ClientboundTribulationUpdatePacket::handle
            );
            registrar.playToClient(
                    ClientboundTribulationRemovePacket.TYPE,
                    ClientboundTribulationRemovePacket.STREAM_CODEC,
                    ClientboundTribulationRemovePacket::handle
            );
            registrar.playToClient(
                    InnerWorldVeinsPayload.TYPE,
                    InnerWorldVeinsPayload.CODEC,
                    InnerWorldVeinsPayload::handle
            );
            registrar.playToClient(
                    SpaceRiftPayload.TYPE,
                    SpaceRiftPayload.CODEC,
                    SpaceRiftPayload::handle
            );
            registrar.playToClient(
                    SpaceRiftClosePayload.TYPE,
                    SpaceRiftClosePayload.CODEC,
                    SpaceRiftClosePayload::handle
            );
            registrar.playToServer(
                    SpaceRiftInteractPayload.TYPE,
                    SpaceRiftInteractPayload.CODEC,
                    SpaceRiftInteractPayload::handle
            );


            registrar.playToClient(
                    SpaceTearPayload.TYPE,
                    SpaceTearPayload.CODEC,
                    SpaceTearPayload::handle
            );
            registrar.playToClient(
                    SpaceTearClosePayload.TYPE,
                    SpaceTearClosePayload.CODEC,
                    SpaceTearClosePayload::handle
            );
            registrar.playToClient(
                    InheritanceGatePayload.TYPE,
                    InheritanceGatePayload.CODEC,
                    InheritanceGatePayload::handle
            );



            registrar.playToServer(
                    OffhandAttackPayload.TYPE,
                    OffhandAttackPayload.CODEC,
                    OffhandAttackPayload::handle
            );
            registrar.playToClient(
                    DualWieldStatePayload.TYPE,
                    DualWieldStatePayload.CODEC,
                    DualWieldStatePayload::handle
            );
            registrar.playToClient(
                    OffhandCooldownPayload.TYPE,
                    OffhandCooldownPayload.CODEC,
                    OffhandCooldownPayload::handle
            );
            registrar.playToClient(
                    ClientboundRenderEffectPacket.TYPE,
                    ClientboundRenderEffectPacket.STREAM_CODEC,
                    ClientboundRenderEffectPacket::handle
            );

        }
    }


}
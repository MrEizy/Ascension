package net.zic.ascension.api.ascension.core;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.bloodline.Bloodline;
import net.zic.ascension.api.ascension.core.control.StaggerDefinition;
import net.zic.ascension.api.ascension.core.golden_core.GoldenCore;
import net.zic.ascension.api.ascension.core.path.Path;
import net.zic.ascension.api.ascension.core.physique.Physique;
import net.zic.ascension.api.ascension.core.progression.ProgressAction;
import net.zic.ascension.api.ascension.core.progression.ProgressActionCondition;
import net.zic.ascension.api.ascension.core.resource.ResourceDefinition;
import net.zic.ascension.api.ascension.core.skill.Skill;
import net.zic.ascension.api.ascension.core.technique.Technique;
import net.zic.ascension.api.ascension.core.component.EcsComponent;
import net.zic.ascension.api.ascension.datapack.component.EcsComponentType;
import net.zic.ascension.api.ascension.core.ecs_entity.EcsEntity;
import net.zic.ascension.api.ascension.datapack.ecs_entity.EcsEntityType;
import net.zic.ascension.api.ascension.core.tribulation.Tribulation;
import net.zic.ascension.api.ascension.datapack.bloodline.BloodlineType;
import net.zic.ascension.api.ascension.datapack.golden_core.GoldenCoreType;
import net.zic.ascension.api.ascension.datapack.path.PathType;
import net.zic.ascension.api.ascension.datapack.physique.PhysiqueType;
import net.zic.ascension.api.ascension.datapack.progresison.ProgressActionConditionType;
import net.zic.ascension.api.ascension.datapack.progresison.ProgressActionType;
import net.zic.ascension.api.ascension.datapack.skill.SkillType;
import net.zic.ascension.api.ascension.datapack.technique.TechniqueType;
import net.zic.ascension.api.ascension.datapack.tribulation.TribulationType;
import net.zic.ascension.api.ascension.core.runtime.AnchorNetworkDefinition;
import net.zic.ascension.api.ascension.core.runtime.BarrierDefinition;
import net.zic.ascension.api.ascension.core.runtime.OwnerBoundConstructDefinition;
import net.zic.ascension.api.ascension.core.runtime.RuntimeVisualDefinition;
import net.zic.ascension.api.ascension.core.runtime.BeamDefinition;
import net.zic.ascension.api.ascension.core.effect.SkillEffectDefinition;
import net.zic.ascension.api.ascension.core.qi_coating.QiCoatingDefinition;
import net.zic.ascension.api.ascension.core.qi_coating.QiCoatingElement;
import net.zic.ascension.api.ascension.core.skill.mode.ModeSet;
import net.zic.ascension.api.ascension.core.runtime.AreaFieldDefinition;
import net.zic.ascension.api.ascension.core.projectile.NormalProjectileDefinition;
import net.zic.ascension.api.ascension.core.projectile.VirtualProjectileDefinition;
import net.zic.zenithlib.registry.RegistryHelper;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class CoreRegistries {
    public static final RegistryHelper.DataPackRegistry<EcsComponent<?>> COMPONENT_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "components", () -> EcsComponentType.COMPONENT_CODEC);
    public static final RegistryHelper.DataPackRegistry<EcsEntity> ECS_ENTITY_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "ecs_entites", () -> EcsEntityType.ECS_ENTITY_CODEC);
    public static final RegistryHelper.DataPackRegistry<Physique<?>> PHYSIQUE_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "physiques", () -> PhysiqueType.PHYSIQUE_CODEC);
    public static final RegistryHelper.DataPackRegistry<Bloodline<?>> BLOODLINE_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "bloodlines", () -> BloodlineType.BLOODLINE_CODEC);
    public static final RegistryHelper.DataPackRegistry<Technique<?>> TECHNIQUE_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "techniques", () -> TechniqueType.TECHNIQUE_CODEC);
    public static final RegistryHelper.DataPackRegistry<Path<?>> PATH_REGISTRY = RegistryHelper.dataPackRegistry(
            AscensionCraft.MOD_ID, "paths", () -> PathType.PATH_CODEC);

    public static final RegistryHelper.DataPackRegistry<Skill<?>> SKILL_REGISTRY = RegistryHelper.dataPackRegistry(
            AscensionCraft.MOD_ID, "skills", () -> SkillType.SKILL_CODEC);
    public static final RegistryHelper.DataPackRegistry<ResourceDefinition> RESOURCE_DEFINITION_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/resources", () -> ResourceDefinition.CODEC);
    public static final RegistryHelper.DataPackRegistry<SkillEffectDefinition> SKILL_EFFECT_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/effects", () -> SkillEffectDefinition.CODEC);
    public static final RegistryHelper.DataPackRegistry<VirtualProjectileDefinition> VIRTUAL_PROJECTILE_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/runtime/projectiles", () -> VirtualProjectileDefinition.CODEC);
    public static final RegistryHelper.DataPackRegistry<NormalProjectileDefinition> NORMAL_PROJECTILE_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/projectile_integrations",
                    () -> NormalProjectileDefinition.CODEC);
    public static final RegistryHelper.DataPackRegistry<AreaFieldDefinition> AREA_FIELD_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/runtime/fields", () -> AreaFieldDefinition.CODEC);
    public static final RegistryHelper.DataPackRegistry<AnchorNetworkDefinition> ANCHOR_NETWORK_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/runtime/anchor_networks", () -> AnchorNetworkDefinition.CODEC);
    public static final RegistryHelper.DataPackRegistry<OwnerBoundConstructDefinition> CONSTRUCT_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/runtime/constructs",
                    () -> OwnerBoundConstructDefinition.CODEC);
    public static final RegistryHelper.DataPackRegistry<BarrierDefinition> BARRIER_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/runtime/barriers", () -> BarrierDefinition.CODEC);
    public static final RegistryHelper.DataPackRegistry<BeamDefinition> BEAM_REGISTRY = RegistryHelper.dataPackRegistry(
            AscensionCraft.MOD_ID, "skill_system/runtime/beams", () -> BeamDefinition.CODEC);
    public static final RegistryHelper.DataPackRegistry<RuntimeVisualDefinition> RUNTIME_VISUAL_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/visuals", () -> RuntimeVisualDefinition.CODEC);
    // Qi Coatings, the looks Qi Coating passives put on their owner
    // (QiCoatingManager).
    public static final RegistryHelper.DataPackRegistry<QiCoatingDefinition> QI_COATING_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/qi_coatings", () -> QiCoatingDefinition.CODEC);
    // The elements the Qi Coating skills can be switched to, each naming its path
    // and its body and weapon looks.
    public static final RegistryHelper.DataPackRegistry<QiCoatingElement> QI_COATING_ELEMENT_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/qi_coating_elements", () -> QiCoatingElement.CODEC);
    // The mode sets of cultivation manuals; ascension:default is the set every
    // manual gets.
    public static final RegistryHelper.DataPackRegistry<ModeSet> CULTIVATION_MODE_SET_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/cultivation_modes", () -> ModeSet.CODEC);
    public static final RegistryHelper.DataPackRegistry<StaggerDefinition> STAGGER_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "skill_system/stagger", () -> StaggerDefinition.CODEC);
    public static final RegistryHelper.DataPackRegistry<ProgressAction> PROGRESS_ACTION_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "progress_actions", () -> ProgressActionType.PROGRESS_ACTION_CODEC);
    public static final RegistryHelper.DataPackRegistry<ProgressActionCondition> PROGRESS_ACTION_CONDITION_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "progress_action_conditions",
                    () -> ProgressActionConditionType.PROGRESS_ACTION_CONDITION_CODEC);
    public static final RegistryHelper.DataPackRegistry<Tribulation<?>> TRIBULATION_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "tribulations", () -> TribulationType.TRIBULATION_CODEC);
    public static final RegistryHelper.DataPackRegistry<GoldenCore<?>> GOLDEN_CORE_REGISTRY = RegistryHelper
            .dataPackRegistry(
                    AscensionCraft.MOD_ID, "golden_cores", () -> GoldenCoreType.GOLDEN_CORE_CODEC);

    private CoreRegistries() {
    }

    public static <T> T safeAccess(RegistryHelper.DataPackRegistry<T> registry, Identifier id, RegistryAccess access) {
        if (registry == null || id == null || access == null) {
            return null;
        }
        return registry.get(access).containsKey(id) ? registry.get(access).getValue(id) : null;
    }

    @SubscribeEvent
    public static void registerDatapackRegistries(DataPackRegistryEvent.NewRegistry event) {
        AscensionCraft.LOGGER.info("Creating core registries");
        register(event, COMPONENT_REGISTRY);
        register(event, PHYSIQUE_REGISTRY);
        register(event, TECHNIQUE_REGISTRY);
        register(event, BLOODLINE_REGISTRY);
        register(event, PATH_REGISTRY);
        register(event, SKILL_REGISTRY);
        register(event, RESOURCE_DEFINITION_REGISTRY);
        register(event, SKILL_EFFECT_REGISTRY);
        register(event, VIRTUAL_PROJECTILE_REGISTRY);
        register(event, NORMAL_PROJECTILE_REGISTRY);
        register(event, AREA_FIELD_REGISTRY);
        register(event, ANCHOR_NETWORK_REGISTRY);
        register(event, CONSTRUCT_REGISTRY);
        register(event, BARRIER_REGISTRY);
        register(event, BEAM_REGISTRY);
        register(event, RUNTIME_VISUAL_REGISTRY);
        register(event, QI_COATING_REGISTRY);
        register(event, QI_COATING_ELEMENT_REGISTRY);
        register(event, CULTIVATION_MODE_SET_REGISTRY);
        register(event, STAGGER_REGISTRY);
        register(event, PROGRESS_ACTION_REGISTRY);
        register(event, PROGRESS_ACTION_CONDITION_REGISTRY);
        register(event, TRIBULATION_REGISTRY);
        register(event, GOLDEN_CORE_REGISTRY);
    }

    private static <T> void register(DataPackRegistryEvent.NewRegistry event,
            RegistryHelper.DataPackRegistry<T> registry) {
        event.dataPackRegistry(registry.key(), registry.codec().get(), registry.codec().get());
    }
}

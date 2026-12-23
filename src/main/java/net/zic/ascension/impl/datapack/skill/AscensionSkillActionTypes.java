package net.zic.ascension.impl.datapack.skill;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.impl.core.skill.castable.ItemManifestations;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.api.ascension.datapack.ExtensionTypeRegistry;
import net.zic.ascension.api.ascension.datapack.TypeRegistries;
import net.zic.ascension.impl.core.skill.castable.SkillActions;
import net.zic.ascension.impl.core.skill.castable.AccelerateGrowthAction;
import net.zic.ascension.impl.core.skill.castable.LaunchAction;
import net.zic.ascension.impl.core.skill.castable.fx.FxActions;
import net.zic.ascension.impl.core.skill.passive.PassiveModifiers;
import net.zic.ascension.impl.core.effect.AscensionBuildupChannels;

public final class AscensionSkillActionTypes {
    private static final ExtensionTypeRegistry<SkillAction> TYPES = new ExtensionTypeRegistry<>(
            TypeRegistries.SKILL_ACTION_TYPE_REGISTRY,
            AscensionCraft.MOD_ID
    );

    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> MASTERY_GATE = TYPES.add("mastery_gate", SkillActions.MasteryGate.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> CONDITIONAL = TYPES.add("conditional", SkillActions.Conditional.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> DELAY = TYPES.add("delay", SkillActions.Delay.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> REPEAT = TYPES.add("repeat", SkillActions.Repeat.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> VARIABLE = TYPES.add("variable", SkillActions.Variable.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> MESSAGE = TYPES.add("message", SkillActions.Message.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> SOUND = TYPES.add("sound", SkillActions.Sound.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> PARTICLES = TYPES.add("particles", SkillActions.Particles.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> DIVINE_SENSE = TYPES.add("divine_sense", SkillActions.DivineSense.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> RESOURCE = TYPES.add("resource", SkillActions.Resource.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> CULTIVATE = TYPES.add("cultivate", SkillActions.Cultivate.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> DAMAGE = TYPES.add("damage", SkillActions.Damage.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> EFFECT = TYPES.add("effect", SkillActions.Effect.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> BUILDUP = TYPES.add("buildup", SkillActions.Buildup.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> STAGGER = TYPES.add("stagger", SkillActions.Stagger.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> BARRIER = TYPES.add("barrier", SkillActions.Barrier.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> PROJECTILE = TYPES.add("projectile", SkillActions.Projectile.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> FIELD = TYPES.add("field", SkillActions.Field.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> NETWORK = TYPES.add("network", SkillActions.Network.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> CONSTRUCT = TYPES.add("construct", SkillActions.Construct.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> MOVE = TYPES.add("move", SkillActions.Move.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> LAUNCH = TYPES.add("launch", LaunchAction.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> ANCHOR = TYPES.add("anchor", SkillActions.Anchor.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> VISUAL = TYPES.add("visual", SkillActions.Visual.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> PERSISTENT_VISUAL = TYPES.add("persistent_visual", SkillActions.PersistentVisual.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> BEAM = TYPES.add("beam", SkillActions.Beam.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> WEAPON_SWING = TYPES.add("weapon_swing", SkillActions.WeaponSwing.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> SWORD_FLIGHT = TYPES.add("sword_flight", SkillActions.SwordFlight.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> SWORD_CONTROL = TYPES.add("sword_control", SkillActions.SwordControl.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> SPHERICAL_DESTRUCTION = TYPES.add("spherical_destruction", SkillActions.SphericalDestruction.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> INNER_WORLD = TYPES.add("inner_world", SkillActions.InnerWorld.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> VOID_POCKET = TYPES.add("void_pocket", SkillActions.VoidPocket.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> TOGGLE_PASSIVE = TYPES.add("toggle_passive", SkillActions.TogglePassive.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> BREAKTHROUGH = TYPES.add("breakthrough", SkillActions.Breakthrough.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> SET_CULTIVATION_SUPPRESSED = TYPES.add("set_cultivation_suppressed", SkillActions.SetCultivationSuppressed.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> QI_COATING_VISUAL = TYPES.add("qi_coating_visual", SkillActions.QiCoatingVisual.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> QI_COATING = TYPES.add("qi_coating", SkillActions.ApplyQiCoating.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> ACCELERATE_GROWTH = TYPES.add("accelerate_growth", AccelerateGrowthAction.CODEC);

    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> PARTICLE_SHAPE = TYPES.add("particle_shape", FxActions.ParticleShape.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> AREA_EFFECT = TYPES.add("area_effect", FxActions.AreaEffect.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> BLOCK_BREAK = TYPES.add("block_break", FxActions.BlockBreak.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> AURA = TYPES.add("aura", FxActions.Aura.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> SCREEN_FX = TYPES.add("screen_fx", FxActions.ScreenFx.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> TREMOR_SENSE = TYPES.add("tremor_sense", FxActions.TremorSense.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> RENDER_CLEAR = TYPES.add("render_clear", FxActions.RenderClear.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> PARTICLE_STREAM = TYPES.add("particle_stream", FxActions.ParticleStream.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> SLASH_WAVE = TYPES.add("slash_wave", FxActions.SlashWave.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> RENDER = TYPES.add("render", FxActions.Render.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> BLINK_CHAIN = TYPES.add("blink_chain", FxActions.BlinkChain.CODEC);

    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> MANIFEST_ITEM = TYPES.add("manifest_item", ItemManifestations.Manifest.CODEC);
    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> REMOVE_MANIFESTED_ITEM = TYPES.add("remove_manifested_item", ItemManifestations.Remove.CODEC);

    public static final DeferredHolder<CodecType<SkillAction>, CodecType<SkillAction>> APPLY_COOLDOWN = TYPES.add("apply_cooldown", SkillActions.ApplyCooldown.CODEC);

    private AscensionSkillActionTypes() {
    }

    public static void register(IEventBus eventBus) {
        TYPES.register(eventBus);
        AscensionSkillConditionTypes.register(eventBus);
        PassiveModifiers.register(eventBus);
        AscensionBuildupChannels.register(eventBus);
    }
}
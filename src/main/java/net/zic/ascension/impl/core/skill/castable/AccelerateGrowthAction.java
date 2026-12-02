package net.zic.ascension.impl.core.skill.castable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.zic.ascension.api.ascension.core.skill.castable.action.ActionSubject;
import net.zic.ascension.api.ascension.core.skill.SkillProgressionService;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.api.ascension.value.ScaledValue;
import net.zic.ascension.impl.datapack.skill.AscensionSkillActionTypes;

/** A growth pulse. Channel skills can call it every tick; the action supports configurable channel pulse intervals. */
public record AccelerateGrowthAction(ScaledValue radius, ScaledValue growthMultiplier,
                                     ScaledValue qiCostPerPlant, int intervalTicks, boolean accelerateAgeAndQuality, double masteryExperiencePerPulse) implements SkillAction {
    public static final MapCodec<AccelerateGrowthAction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ScaledValue.COMPACT_CODEC.fieldOf("radius").forGetter(AccelerateGrowthAction::radius),
            ScaledValue.COMPACT_CODEC.fieldOf("growth_multiplier").forGetter(AccelerateGrowthAction::growthMultiplier),
            ScaledValue.COMPACT_CODEC.optionalFieldOf("qi_cost_per_plant", ScaledValue.constant(0.0D)).forGetter(AccelerateGrowthAction::qiCostPerPlant),
            Codec.intRange(1, 1200).optionalFieldOf("interval_ticks", 20).forGetter(AccelerateGrowthAction::intervalTicks),
            Codec.BOOL.optionalFieldOf("accelerate_age_and_quality", false).forGetter(AccelerateGrowthAction::accelerateAgeAndQuality),
            Codec.doubleRange(0.0D, 1000.0D).optionalFieldOf("mastery_xp_per_pulse", 0.0D).forGetter(AccelerateGrowthAction::masteryExperiencePerPulse)
    ).apply(instance, AccelerateGrowthAction::new));

    @Override public CodecType<SkillAction> getType() { return AscensionSkillActionTypes.ACCELERATE_GROWTH.get(); }
    @Override public ActionSubject subject() { return ActionSubject.CASTER; }

    @Override public void apply(SkillActionContext context) {
        // Instant/standalone actions execute on invocation; channel actions pulse at elapsed cast intervals.
        Double castTicks = context.variables().get(SkillExecutions.CAST_TICKS);
        if (castTicks != null && castTicks > 0 && (long) castTicks.doubleValue() % intervalTicks != 0) return;
        var values = context.scaledValueContext();
        if (PlantGrowthService.pulse(context, radius.resolve(values), growthMultiplier.resolve(values),
                qiCostPerPlant.resolve(values), intervalTicks, accelerateAgeAndQuality)
                && masteryExperiencePerPulse > 0.0D && context.originSource() != null) {
            SkillProgressionService.addExperience(context.originSource(), context.skill(), masteryExperiencePerPulse);
        }
    }
}

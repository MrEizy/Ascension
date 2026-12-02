package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.skill.SkillMasteryRank;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.ascension.core.targeting.TargetingDefinition;
import net.zic.ascension.api.ascension.value.ScaledValue;
import net.zic.ascension.api.rpg_engine.source.OriginSource;

import java.util.Optional;

/**
 * Every number in the fx actions (durations, radii, counts, damage, ranges...). Either a plain number / one of your existing
 * ScaledValues, or a scaling object (the "start" key marks it):
 *
 * { "start": 5.0, "per_major_realm": 1.0, "per_minor_realm": 0.2, "path": "ascension:body",
 *   "per_mastery": 2.0, "attribute": "ascension:skill_damage_multiplier", "attribute_factor": 1.0,
 *   "plus": any ScaledValue, "multiplier": another FxNum, "floor": true, "min": 1.0, "max": 20.0 }
 *
 * value = (start + plus + major*per_major_realm + minor*per_minor_realm + ranks*per_mastery + attribute*factor), floored
 * if asked, times multiplier, clamped to min/max. Realm terms need "path" (the path whose realm is read). per_mastery counts
 * mastery ranks above Initiate (0..4), exactly like ScaledValue's per_mastery.
 */
public record FxNum(ScaledValue plus, double start, double perMajor, double perMinor, double perMastery, Optional<Identifier> path,
                    Optional<Identifier> attribute, double attributeFactor, boolean floor, Optional<Double> min,
                    Optional<Double> max, Optional<FxNum> multiplier) {
    private static final ScaledValue ZERO = ScaledValue.constant(0.0D);

    public static final Codec<FxNum> CODEC = Codec.recursive("FxNum", self -> Codec.withAlternative(
            RecordCodecBuilder.<FxNum>create(i -> i.group(
                    ScaledValue.COMPACT_CODEC.optionalFieldOf("plus", ZERO).forGetter(FxNum::plus),
                    Codec.DOUBLE.fieldOf("start").forGetter(FxNum::start),
                    Codec.DOUBLE.optionalFieldOf("per_major_realm", 0.0D).forGetter(FxNum::perMajor),
                    Codec.DOUBLE.optionalFieldOf("per_minor_realm", 0.0D).forGetter(FxNum::perMinor),
                    Codec.DOUBLE.optionalFieldOf("per_mastery", 0.0D).forGetter(FxNum::perMastery),
                    Identifier.CODEC.optionalFieldOf("path").forGetter(FxNum::path),
                    Identifier.CODEC.optionalFieldOf("attribute").forGetter(FxNum::attribute),
                    Codec.DOUBLE.optionalFieldOf("attribute_factor", 1.0D).forGetter(FxNum::attributeFactor),
                    Codec.BOOL.optionalFieldOf("floor", false).forGetter(FxNum::floor),
                    Codec.DOUBLE.optionalFieldOf("min").forGetter(FxNum::min),
                    Codec.DOUBLE.optionalFieldOf("max").forGetter(FxNum::max),
                    self.optionalFieldOf("multiplier").forGetter(FxNum::multiplier)
            ).apply(i, FxNum::new)),
            ScaledValue.COMPACT_CODEC.xmap(FxNum::wrap, FxNum::plus)));

    public static FxNum of(double value) {
        return new FxNum(ZERO, value, 0, 0, 0, Optional.empty(), Optional.empty(), 1.0D, false, Optional.empty(), Optional.empty(),
                Optional.empty());
    }

    private static FxNum wrap(ScaledValue value) {
        return new FxNum(value, 0.0D, 0, 0, 0, Optional.empty(), Optional.empty(), 1.0D, false, Optional.empty(), Optional.empty(),
                Optional.empty());
    }

    public double resolve(SkillActionContext ctx) {
        double v = start + plus.resolve(ctx.scaledValueContext());
        if ((perMajor != 0.0D || perMinor != 0.0D) && path.isPresent()) {
            OriginSource source = ctx.originSource();
            PathInstance<?> instance = source == null ? null : AscensionOriginSourceHelper.getPathInstance(source, path.get());
            if (instance != null && instance.getCurrentMajorRealm() >= 0) {
                v += instance.getCurrentMajorRealm() * perMajor + instance.getCurrentRealm().minorRealm() * perMinor;
            }
        }
        if (perMastery != 0.0D) {
            double progression = ctx.variables().getOrDefault(TargetingDefinition.Context.EFFECTIVE_PROGRESSION, 0.0D);
            int ranks = 0; // ranks above Initiate reached: 0..4, same meaning as ScaledValue's per_mastery
            for (SkillMasteryRank rank : SkillMasteryRank.values()) {
                if (rank != SkillMasteryRank.INITIATE && progression >= rank.progression()) ranks++;
            }
            v += perMastery * ranks;
        }
        LivingEntity caster = ctx.caster();
        if (attribute.isPresent() && caster != null) {
            Attribute type = BuiltInRegistries.ATTRIBUTE.getValue(attribute.get());
            if (type != null) v += caster.getAttributeValue(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(type)) * attributeFactor;
        }
        if (floor) v = Math.floor(v);
        if (multiplier.isPresent()) v *= multiplier.get().resolve(ctx);
        if (min.isPresent()) v = Math.max(v, min.get());
        if (max.isPresent()) v = Math.min(v, max.get());
        return Double.isFinite(v) ? v : 0.0D;
    }
}
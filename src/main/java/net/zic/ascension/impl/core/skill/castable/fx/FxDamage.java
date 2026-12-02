package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.zic.ascension.api.ascension.core.damage.SkillDamageDefinition;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.impl.core.damage.AscensionDamageService;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

/**
 * Damage + knockback + ignite for area effects and orbital attacks. Damage goes through AscensionDamageService, so your whole
 * damage pipeline (resistances, classifications, passives) still applies. {@code from_variable} reads a session/context variable
 * (e.g. the damage a Vajra aura stored) so skills can pay back what they absorbed.
 */
public record FxDamage(FxNum amount, Optional<Identifier> fromVariable, double variableMultiplier, double minimum,
                       double jitterMin, double jitterMax, Falloff falloff, Identifier damageType, List<Identifier> classifications,
                       Optional<Identifier> path, Optional<Identifier> technique, int igniteTicks, Optional<Knockback> knockback) {
    public static final Codec<FxDamage> CODEC = RecordCodecBuilder.create(i -> i.group(
            FxNum.CODEC.optionalFieldOf("amount", FxNum.of(0.0D)).forGetter(FxDamage::amount),
            Identifier.CODEC.optionalFieldOf("from_variable").forGetter(FxDamage::fromVariable),
            Codec.DOUBLE.optionalFieldOf("variable_multiplier", 1.0D).forGetter(FxDamage::variableMultiplier),
            Codec.DOUBLE.optionalFieldOf("minimum", 0.0D).forGetter(FxDamage::minimum),
            Codec.DOUBLE.optionalFieldOf("jitter_min", 1.0D).forGetter(FxDamage::jitterMin),
            Codec.DOUBLE.optionalFieldOf("jitter_max", 1.0D).forGetter(FxDamage::jitterMax),
            Falloff.CODEC.optionalFieldOf("falloff", Falloff.NONE).forGetter(FxDamage::falloff),
            Identifier.CODEC.optionalFieldOf("damage_type", Identifier.withDefaultNamespace("magic")).forGetter(FxDamage::damageType),
            Identifier.CODEC.listOf().optionalFieldOf("classifications", List.of()).forGetter(FxDamage::classifications),
            Identifier.CODEC.optionalFieldOf("path").forGetter(FxDamage::path),
            Identifier.CODEC.optionalFieldOf("technique").forGetter(FxDamage::technique),
            Codec.INT.optionalFieldOf("ignite_ticks", 0).forGetter(FxDamage::igniteTicks),
            Knockback.CODEC.optionalFieldOf("knockback").forGetter(FxDamage::knockback)
    ).apply(i, FxDamage::new));

    public FxDamage {
        classifications = classifications == null ? List.of() : List.copyOf(classifications);
    }

    public enum Falloff implements FxEnum {
        NONE, LINEAR, QUADRATIC;
        public static final Codec<Falloff> CODEC = FxEnum.codec(Falloff.class);

        double factor(double fraction) {
            double f = 1.0D - Math.clamp(fraction, 0.0D, 1.0D);
            return switch (this) {
                case NONE -> 1.0D;
                case LINEAR -> f;
                case QUADRATIC -> f * f;
            };
        }
    }

    public enum KnockMode implements FxEnum {
        AWAY, TOWARD, LOOK, UP;
        public static final Codec<KnockMode> CODEC = FxEnum.codec(KnockMode.class);
    }

    /** Final push = strength * falloff + damage dealt * damage_scale. */
    public record Knockback(FxNum strength, double damageScale, double upward, KnockMode mode) {
        public static final Codec<Knockback> CODEC = RecordCodecBuilder.create(i -> i.group(
                FxNum.CODEC.optionalFieldOf("strength", FxNum.of(0.0D)).forGetter(Knockback::strength),
                Codec.DOUBLE.optionalFieldOf("damage_scale", 0.0D).forGetter(Knockback::damageScale),
                Codec.DOUBLE.optionalFieldOf("upward", 0.3D).forGetter(Knockback::upward),
                KnockMode.CODEC.optionalFieldOf("mode", KnockMode.AWAY).forGetter(Knockback::mode)
        ).apply(i, Knockback::new));

        void apply(LivingEntity target, Vec3 origin, LivingEntity caster, SkillActionContext sv, double factor, double dealt) {
            double s = Math.clamp(strength.resolve(sv) * factor + dealt * damageScale, 0.0D, 8.0D);
            if (s <= 0.0D) return;
            Vec3 dir = switch (mode) {
                case AWAY -> target.position().subtract(origin).multiply(1, 0, 1);
                case TOWARD -> origin.subtract(target.position()).multiply(1, 0, 1);
                case LOOK -> caster.getLookAngle().multiply(1, 0, 1);
                case UP -> Vec3.ZERO;
            };
            Vec3 horizontal = dir.lengthSqr() < 1.0E-6D ? Vec3.ZERO : dir.normalize().scale(s);
            target.setDeltaMovement(horizontal.x, upward * s + (mode == KnockMode.UP ? s : 0.0D), horizontal.z);
            target.hurtMarked = true;
        }
    }

    /** @param fraction 0 at the area's origin 1 at its edge (drives falloff). Returns the damage requested (0 if none). */
    public double apply(SkillActionContext ctx, LivingEntity target, double fraction, Vec3 origin, RandomSource rng) {
        SkillActionContext sv = ctx;
        double base = amount.resolve(sv);
        if (fromVariable.isPresent()) {
            base += ctx.variables().getOrDefault(fromVariable.get(), 0.0D) * variableMultiplier;
        }
        base = Math.max(base, minimum);
        base *= jitterMin + (jitterMax - jitterMin) * rng.nextDouble();
        double factor = falloff.factor(fraction);
        double dealt = Double.isFinite(base) ? base * factor : 0.0D;
        if (dealt > 0.0D) {
            SkillActionContext t = ctx.retarget(target, target.getBoundingBox().getCenter());
            // NOTE: SkillDamageDefinition.base(x) is assumed to resolve to x before your damage scaling is applied.
            AscensionDamageService.apply(t, SkillDamageDefinition.base(dealt).resolve(t.scaledValueContext()), damageType,
                    new LinkedHashSet<>(classifications), path, technique);
        }
        if (igniteTicks > 0) target.setRemainingFireTicks(igniteTicks);
        knockback.ifPresent(k -> k.apply(target, origin, ctx.caster(), sv, factor, dealt));
        return dealt;
    }
}
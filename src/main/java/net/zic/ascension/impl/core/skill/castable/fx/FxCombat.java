package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.zic.ascension.api.ascension.core.damage.SkillDamageDefinition;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecHelpers;
import net.zic.ascension.impl.core.damage.AscensionDamageService;

/** Who an effect may hit (volumes, filters, selection) and what hitting does (damage, knockback, ignite). */
public final class FxCombat {
    private FxCombat() {
    }



    public enum AreaType implements FxEnum {
        SPHERE, CYLINDER, BOX, CONE, SECTOR;
        public static final Codec<AreaType> CODEC = FxEnum.codec(AreaType.class);
    }

    public enum Axis implements FxEnum {
        Y, FORWARD;
        public static final Codec<Axis> CODEC = FxEnum.codec(Axis.class);
    }

    public enum Clip implements FxEnum {
        NONE, UPPER, LOWER;
        public static final Codec<Clip> CODEC = FxEnum.codec(Clip.class);
    }

    public record Area(AreaType type, FxNum radius, FxNum height, FxNum length, double angle, Axis axis, Clip clip,
                       FxParticles.Shape.Frame frame, Vec3 offset) {
        public static final Codec<Area> CODEC = RecordCodecBuilder.create(i -> i.group(
                AreaType.CODEC.optionalFieldOf("type", AreaType.SPHERE).forGetter(Area::type),
                FxNum.CODEC.optionalFieldOf("radius", FxNum.of(3.0D)).forGetter(Area::radius),
                FxNum.CODEC.optionalFieldOf("height", FxNum.of(3.0D)).forGetter(Area::height),
                FxNum.CODEC.optionalFieldOf("length", FxNum.of(5.0D)).forGetter(Area::length),
                Codec.DOUBLE.optionalFieldOf("angle", 120.0D).forGetter(Area::angle),
                Axis.CODEC.optionalFieldOf("axis", Axis.Y).forGetter(Area::axis),
                Clip.CODEC.optionalFieldOf("clip", Clip.NONE).forGetter(Area::clip),
                FxParticles.Shape.Frame.CODEC.optionalFieldOf("frame", FxParticles.Shape.Frame.YAW).forGetter(Area::frame),
                CodecHelpers.VEC3.optionalFieldOf("offset", Vec3.ZERO).forGetter(Area::offset)
        ).apply(i, Area::new));

        public static final Area DEFAULT = new Area(AreaType.SPHERE, FxNum.of(3.0D), FxNum.of(3.0D),
                FxNum.of(5.0D), 120.0D, Axis.Y, Clip.NONE, FxParticles.Shape.Frame.YAW, Vec3.ZERO);

        public Resolved resolve(SkillActionContext sv) {
            return new Resolved(this, d(radius.resolve(sv)), d(height.resolve(sv)), d(length.resolve(sv)));
        }

        private static double d(double v) {
            return Double.isFinite(v) ? Math.clamp(v, 0.0D, 128.0D) : 0.0D;
        }
    }

    public record Resolved(Area area, double r, double h, double l) {
        public double extent() {
            return Math.max(Math.max(r, h), l) + area.offset().length() + 1.0D;
        }

        public double reach() {
            return Math.max(0.001D, switch (area.type()) {
                case SPHERE, SECTOR -> r;
                case CYLINDER -> area.axis() == Axis.FORWARD ? Math.max(r, l) : Math.max(r, h);
                case CONE -> l;
                case BOX -> Math.sqrt(r * r + h * h + l * l);
            });
        }

        public boolean contains(Vec3 local, double m) {
            if (area.clip() == Clip.UPPER && local.y < -m) return false;
            if (area.clip() == Clip.LOWER && local.y > m) return false;
            return switch (area.type()) {
                case SPHERE -> local.lengthSqr() <= (r + m) * (r + m);
                case CYLINDER -> area.axis() == Axis.Y
                        ? Math.hypot(local.x, local.z) <= r + m && local.y >= -m && local.y <= h + m
                        : Math.hypot(local.x, local.y) <= r + m && local.z >= -m && local.z <= l + m;
                case BOX -> Math.abs(local.x) <= r + m && Math.abs(local.y) <= h + m && Math.abs(local.z) <= l + m;
                case CONE -> l > 0 && local.z >= -m && local.z <= l + m
                        && Math.hypot(local.x, local.y) <= r * Math.max(0.0D, local.z) / l + m;
                case SECTOR -> {
                    double horizontal = Math.hypot(local.x, local.z);
                    if (horizontal > r + m || Math.abs(local.y) > h + m) yield false;
                    if (horizontal < 1.0E-4D) yield true;
                    double ang = Math.toDegrees(Math.acos(Math.clamp(local.z / horizontal, -1.0D, 1.0D)));
                    yield ang <= area.angle() / 2.0D + (m > 0 ? 5.0D : 0.0D);
                }
            };
        }
    }

    public enum Selection implements FxEnum {
        ALL, NEAREST, FARTHEST, RANDOM, LOWEST_HEALTH, HIGHEST_HEALTH, LAST_HURT_BY_OWNER;
        public static final Codec<Selection> CODEC = FxEnum.codec(Selection.class);
    }

    public record TargetFilter(boolean players, boolean monsters, boolean other, boolean allies, boolean lineOfSight,
                               List<Identifier> include, List<Identifier> exclude) {
        public static final TargetFilter DEFAULT = new TargetFilter(false, true, true, false, false, List.of(), List.of());
        public static final Codec<TargetFilter> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.BOOL.optionalFieldOf("players", false).forGetter(TargetFilter::players),
                Codec.BOOL.optionalFieldOf("monsters", true).forGetter(TargetFilter::monsters),
                Codec.BOOL.optionalFieldOf("other", true).forGetter(TargetFilter::other),
                Codec.BOOL.optionalFieldOf("allies", false).forGetter(TargetFilter::allies),
                Codec.BOOL.optionalFieldOf("line_of_sight", false).forGetter(TargetFilter::lineOfSight),
                Identifier.CODEC.listOf().optionalFieldOf("include", List.of()).forGetter(TargetFilter::include),
                Identifier.CODEC.listOf().optionalFieldOf("exclude", List.of()).forGetter(TargetFilter::exclude)
        ).apply(i, TargetFilter::new));

        public boolean test(LivingEntity owner, LivingEntity e) {
            if (e == owner || !e.isAlive() || e.isRemoved() || !e.isAttackable()) return false;
            if (e instanceof Player p && p.isSpectator()) return false;
            if (!allies && (owner.isAlliedTo(e) || (e instanceof OwnableEntity o && o.getOwner() == owner))) return false;
            if (e instanceof Player) {
                if (!players) return false;
            } else if (e instanceof Enemy) {
                if (!monsters) return false;
            } else if (!other) {
                return false;
            }
            if (!include.isEmpty() || !exclude.isEmpty()) {
                Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
                if (!include.isEmpty() && !include.contains(id)) return false;
                if (exclude.contains(id)) return false;
            }
            return !lineOfSight || owner.hasLineOfSight(e);
        }
    }

    public static List<LivingEntity> entitiesIn(Resolved area, ServerLevel level, LivingEntity owner, Vec3 anchor, float yaw,
                                                float pitch, TargetFilter filter) {
        Vec3 origin = anchor.add(area.area().frame().toWorld(area.area().offset(), yaw, pitch));
        double ext = area.extent();
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(ext))) {
            if (!filter.test(owner, e)) continue;
            Vec3 local = area.area().frame().toLocal(e.getBoundingBox().getCenter().subtract(origin), yaw, pitch);
            if (area.contains(local, Math.max(e.getBbWidth(), e.getBbHeight() * 0.5F) * 0.5D)) out.add(e);
        }
        return out;
    }

    public static List<LivingEntity> select(List<LivingEntity> candidates, Selection mode, int max, Vec3 from, RandomSource rng,
                                            LivingEntity owner) {
        List<LivingEntity> list = new ArrayList<>(candidates);
        switch (mode) {
            case ALL -> {
            }
            case NEAREST -> list.sort(Comparator.comparingDouble(e -> e.distanceToSqr(from)));
            case FARTHEST -> list.sort(Comparator.comparingDouble((LivingEntity e) -> e.distanceToSqr(from)).reversed());
            case LOWEST_HEALTH -> list.sort(Comparator.comparingDouble(LivingEntity::getHealth));
            case HIGHEST_HEALTH -> list.sort(Comparator.comparingDouble(LivingEntity::getHealth).reversed());
            case RANDOM -> {
                List<LivingEntity> shuffled = new ArrayList<>();
                while (!list.isEmpty()) shuffled.add(list.remove(rng.nextInt(list.size())));
                list = shuffled;
            }
            case LAST_HURT_BY_OWNER -> {
                LivingEntity last = owner.getLastHurtMob();
                list = last != null && list.contains(last) ? new ArrayList<>(List.of(last)) : new ArrayList<>();
            }
        }
        return max > 0 && list.size() > max ? list.subList(0, max) : list;
    }

    public record Damage(FxNum amount, Optional<Identifier> fromVariable, double variableMultiplier, double minimum,
                         double jitterMin, double jitterMax, Falloff falloff, Identifier damageType, List<Identifier> classifications,
                         Optional<Identifier> path, Optional<Identifier> technique, int igniteTicks, Optional<Knockback> knockback) {
        public static final Codec<FxCombat.Damage> CODEC = RecordCodecBuilder.create(i -> i.group(
                FxNum.CODEC.optionalFieldOf("amount", FxNum.of(0.0D)).forGetter(FxCombat.Damage::amount),
                Identifier.CODEC.optionalFieldOf("from_variable").forGetter(FxCombat.Damage::fromVariable),
                Codec.DOUBLE.optionalFieldOf("variable_multiplier", 1.0D).forGetter(FxCombat.Damage::variableMultiplier),
                Codec.DOUBLE.optionalFieldOf("minimum", 0.0D).forGetter(FxCombat.Damage::minimum),
                Codec.DOUBLE.optionalFieldOf("jitter_min", 1.0D).forGetter(FxCombat.Damage::jitterMin),
                Codec.DOUBLE.optionalFieldOf("jitter_max", 1.0D).forGetter(FxCombat.Damage::jitterMax),
                Falloff.CODEC.optionalFieldOf("falloff", Falloff.NONE).forGetter(FxCombat.Damage::falloff),
                Identifier.CODEC.optionalFieldOf("damage_type", Identifier.withDefaultNamespace("magic")).forGetter(FxCombat.Damage::damageType),
                Identifier.CODEC.listOf().optionalFieldOf("classifications", List.of()).forGetter(FxCombat.Damage::classifications),
                Identifier.CODEC.optionalFieldOf("path").forGetter(FxCombat.Damage::path),
                Identifier.CODEC.optionalFieldOf("technique").forGetter(FxCombat.Damage::technique),
                Codec.INT.optionalFieldOf("ignite_ticks", 0).forGetter(FxCombat.Damage::igniteTicks),
                Knockback.CODEC.optionalFieldOf("knockback").forGetter(FxCombat.Damage::knockback)
        ).apply(i, FxCombat.Damage::new));

        public Damage {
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
                AscensionDamageService.apply(t, SkillDamageDefinition.base(dealt).resolve(t.scaledValueContext()), damageType,
                        new LinkedHashSet<>(classifications), path, technique);
            }
            if (igniteTicks > 0) target.setRemainingFireTicks(igniteTicks);
            knockback.ifPresent(k -> k.apply(target, origin, ctx.caster(), sv, factor, dealt));
            return dealt;
        }
    }
}
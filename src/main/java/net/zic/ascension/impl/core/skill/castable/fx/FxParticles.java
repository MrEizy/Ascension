package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.datapack.CodecHelpers;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.value.HexColorCodec;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Particle emission (what/how) and the runtime that animates, grows and follows emitters over time. */
public final class FxParticles {
    private FxParticles() {
    }

    /** How each particle moves. Directions come from the shape point: normal = away from the shape axis, tangent = around it. */
    public enum Motion implements FxEnum {
        NONE, RADIAL_OUT, RADIAL_IN, TANGENT, UP, DOWN, DIRECTION, RANDOM, TOWARD_CENTER;
        public static final Codec<Motion> CODEC = FxEnum.codec(Motion.class);
    }

    public record Emitter(Identifier particle, Optional<Integer> color, Optional<Integer> endColor, float size, int perPoint,
                          Motion motion, FxNum speed, double speedJitter, Vec3 direction, double spread, double chance,
                          int maxParticles) {
        public static final Codec<Emitter> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.optionalFieldOf("particle", Identifier.withDefaultNamespace("end_rod")).forGetter(Emitter::particle),
                HexColorCodec.CODEC.optionalFieldOf("color").forGetter(Emitter::color),
                HexColorCodec.CODEC.optionalFieldOf("end_color").forGetter(Emitter::endColor),
                Codec.FLOAT.optionalFieldOf("size", 1.0F).forGetter(Emitter::size),
                Codec.INT.optionalFieldOf("per_point", 1).forGetter(Emitter::perPoint),
                Motion.CODEC.optionalFieldOf("motion", Motion.NONE).forGetter(Emitter::motion),
                FxNum.CODEC.optionalFieldOf("speed", FxNum.of(0.0D)).forGetter(Emitter::speed),
                Codec.DOUBLE.optionalFieldOf("speed_jitter", 0.0D).forGetter(Emitter::speedJitter),
                CodecHelpers.VEC3.optionalFieldOf("direction", new Vec3(0, 1, 0)).forGetter(Emitter::direction),
                Codec.DOUBLE.optionalFieldOf("spread", 0.0D).forGetter(Emitter::spread),
                Codec.DOUBLE.optionalFieldOf("chance", 1.0D).forGetter(Emitter::chance),
                Codec.INT.optionalFieldOf("max_particles", 2048).forGetter(Emitter::maxParticles)
        ).apply(i, Emitter::new));

        public static final Emitter DEFAULT = new Emitter(Identifier.withDefaultNamespace("end_rod"), Optional.empty(),
                Optional.empty(), 1.0F, 1, Motion.NONE, FxNum.of(0.0D), 0.0D, new Vec3(0, 1, 0), 0.0D, 1.0D, 2048);

        /** Dust / dust_color_transition take the colour options; any simple particle type is used as is. Null if unknown. */
        public ParticleOptions options() {
            ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.getValue(particle);
            if (type == null) return null;
            // NOTE: int-colour constructors (1.21.2+). If your 26.1 build differs, adjust these two lines.
            if (type == ParticleTypes.DUST) {
                return new DustParticleOptions(color.orElse(0xFFFFFF) & 0xFFFFFF, size);
            }
            if (type == ParticleTypes.DUST_COLOR_TRANSITION) {
                int from = color.orElse(0xFFFFFF) & 0xFFFFFF;
                return new DustColorTransitionOptions(from, endColor.orElse(from) & 0xFFFFFF, size);
            }
            return type instanceof SimpleParticleType simple ? simple : null;
        }
    }

    /** A shape with an emitter: the basic "draw this with these particles" unit. */
    public record Burst(FxShape shape, Emitter emitter) {
        public static final Codec<Burst> CODEC = RecordCodecBuilder.create(i -> i.group(
                FxShape.CODEC.optionalFieldOf("shape", FxShape.POINT).forGetter(Burst::shape),
                Emitter.CODEC.optionalFieldOf("emitter", Emitter.DEFAULT).forGetter(Burst::emitter)
        ).apply(i, Burst::new));
    }

    public record Anim(int duration, int interval, int delay, double growFrom, boolean reveal, boolean follow,
                       Optional<Identifier> bind) {
        public static final Anim INSTANT = new Anim(0, 1, 0, 1.0D, false, false, Optional.empty());
        public static final Codec<Anim> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("duration", 0).forGetter(Anim::duration),
                Codec.INT.optionalFieldOf("interval", 1).forGetter(Anim::interval),
                Codec.INT.optionalFieldOf("delay", 0).forGetter(Anim::delay),
                Codec.DOUBLE.optionalFieldOf("grow_from", 1.0D).forGetter(Anim::growFrom),
                Codec.BOOL.optionalFieldOf("reveal", false).forGetter(Anim::reveal),
                Codec.BOOL.optionalFieldOf("follow", false).forGetter(Anim::follow),
                Identifier.CODEC.optionalFieldOf("bind").forGetter(Anim::bind)
        ).apply(i, Anim::new));
    }

    // ── emission ───────────────────────────────────────────────────────────────────────

    public static int emit(ServerLevel level, Emitter emitter, List<FxShape.Point> points, int from, int to, Vec3 anchor,
                           SkillActionContext sv, RandomSource rng) {
        ParticleOptions options = emitter.options();
        if (options == null) return 0;
        double speed = Math.clamp(emitter.speed().resolve(sv), 0.0D, 8.0D);
        int emitted = 0;
        for (int idx = Math.max(0, from); idx < Math.min(points.size(), to); idx++) {
            if (emitter.chance() < 1.0D && rng.nextDouble() > emitter.chance()) continue;
            FxShape.Point p = points.get(idx);
            for (int k = 0; k < Math.max(1, emitter.perPoint()); k++) {
                if (emitted >= emitter.maxParticles()) return emitted;
                Vec3 pos = anchor.add(p.pos());
                Vec3 v = direction(emitter, p, rng, anchor.subtract(pos));
                double s = speed * (1.0D + emitter.speedJitter() * (rng.nextDouble() * 2 - 1));
                v = v.scale(s);
                if (emitter.spread() > 0.0D) {
                    v = v.add(rng.nextGaussian() * emitter.spread(), rng.nextGaussian() * emitter.spread(), rng.nextGaussian() * emitter.spread());
                }
                // count 0 = the offsets are the particle's velocity (vanilla trick), speed multiplier 1
                level.sendParticles(options, pos.x, pos.y, pos.z, 0, v.x, v.y, v.z, 1.0D);
                emitted++;
            }
        }
        return emitted;
    }

    private static Vec3 direction(Emitter e, FxShape.Point p, RandomSource rng, Vec3 toCenter) {
        return switch (e.motion()) {
            case NONE -> Vec3.ZERO;
            case RADIAL_OUT -> p.normal();
            case RADIAL_IN -> p.normal().reverse();
            case TANGENT -> p.tangent();
            case UP -> new Vec3(0, 1, 0);
            case DOWN -> new Vec3(0, -1, 0);
            case DIRECTION -> e.direction().lengthSqr() < 1.0E-6D ? Vec3.ZERO : e.direction().normalize();
            case RANDOM -> new Vec3(rng.nextGaussian(), rng.nextGaussian(), rng.nextGaussian()).normalize();
            case TOWARD_CENTER -> toCenter.lengthSqr() < 1.0E-6D ? Vec3.ZERO : toCenter.normalize();
        };
    }

    /** Generates the burst's points and emits all of them once, at an anchor. */
    public static void emitBurst(ServerLevel level, Burst burst, Vec3 anchor, float yaw, float pitch, SkillActionContext sv,
                                 long age, RandomSource rng, double growth) {
        List<FxShape.Point> pts = burst.shape().generate(sv, yaw, pitch, age, rng, growth);
        emit(level, burst.emitter(), pts, 0, pts.size(), anchor, sv, rng);
    }

    /** Particles in a straight line from a to b (beams, tethers). */
    public static void emitLine(ServerLevel level, Emitter emitter, Vec3 a, Vec3 b, int count, SkillActionContext sv, RandomSource rng) {
        List<FxShape.Point> pts = new ArrayList<>();
        Vec3 d = b.subtract(a);
        Vec3 n = d.lengthSqr() < 1.0E-6D ? new Vec3(0, 1, 0) : d.normalize();
        for (int i = 0; i < Math.max(2, count); i++) {
            pts.add(new FxShape.Point(d.scale(i / (double) (Math.max(2, count) - 1)), n, n));
        }
        emit(level, emitter, pts, 0, pts.size(), a, sv, rng);
    }

    // ── timed / following emitters ─────────────────────────────────────────────────────

    private static final List<Job> JOBS = new ArrayList<>();
    private static final int MAX_LIFETIME = 72000;

    private static final class Job {
        ServerLevel level;
        UUID subject; // entity the shape follows / takes its facing from, may be null
        UUID owner;
        Vec3 fixedAnchor;
        float yaw, pitch;
        SkillActionContext ctx;
        Burst burst;
        Anim anim;
        long seed;
        int age;
        double lastFraction;
    }

    public static void spawn(SkillActionContext ctx, Entity subject, Vec3 anchor, Burst burst, Anim anim) {
        ServerLevel level = ctx.level();
        LivingEntity facing = subject instanceof LivingEntity living ? living : ctx.caster();
        float yaw = facing == null ? 0 : facing.getYRot(), pitch = facing == null ? 0 : facing.getXRot();
        if (anim.duration() == 0 && anim.delay() <= 0) {
            emitBurst(level, burst, anchor, yaw, pitch, ctx, level.getGameTime(), level.getRandom(), 1.0D);
            return;
        }
        Job job = new Job();
        job.level = level;
        job.subject = subject == null ? null : subject.getUUID();
        job.owner = ctx.caster() == null ? null : ctx.caster().getUUID();
        job.fixedAnchor = anchor;
        job.yaw = yaw;
        job.pitch = pitch;
        job.ctx = ctx;
        job.burst = burst;
        job.anim = anim;
        job.seed = level.getRandom().nextLong();
        JOBS.add(job);
    }

    private static void tick(Job job) {
        Anim a = job.anim;
        job.age++;
        if (job.age > MAX_LIFETIME || (a.bind().isPresent() && job.owner != null && !FxAura.isActive(job.owner, a.bind().get()))) {
            job.age = Integer.MAX_VALUE;
            return;
        }
        Vec3 anchor = job.fixedAnchor;
        float yaw = job.yaw, pitch = job.pitch;
        if (job.subject != null) {
            Entity e = job.level.getEntity(job.subject);
            if (e == null || e.isRemoved()) {
                if (a.follow()) {
                    job.age = Integer.MAX_VALUE;
                    return;
                }
            } else if (a.follow()) {
                anchor = e.getBoundingBox().getCenter();
                yaw = e.getYRot();
                pitch = e.getXRot();
            }
        }
        int t = job.age - 1 - a.delay();
        if (t < 0 || t % Math.max(1, a.interval()) != 0) return;
        double progress = a.duration() > 0 ? Math.min(1.0D, t / (double) a.duration()) : 0.0D;
        double growth = a.growFrom() + (1.0D - a.growFrom()) * progress;
        RandomSource rng = RandomSource.create(a.reveal() || a.growFrom() != 1.0D ? job.seed : job.seed + job.age);
        SkillActionContext sv = job.ctx;
        List<FxShape.Point> pts = job.burst.shape().generate(sv, yaw, pitch, job.level.getGameTime(), rng, growth);
        if (a.reveal() && a.duration() > 0) {
            int from = (int) Math.floor(job.lastFraction * pts.size());
            int to = (int) Math.ceil(progress * pts.size());
            emit(job.level, job.burst.emitter(), pts, from, to, anchor, sv, rng);
            job.lastFraction = progress;
        } else {
            emit(job.level, job.burst.emitter(), pts, 0, pts.size(), anchor, sv, rng);
        }
        if (a.duration() > 0 && t >= a.duration()) job.age = Integer.MAX_VALUE;
    }

    @EventBusSubscriber(modid = AscensionCraft.MOD_ID)
    public static final class Events {
        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            if (JOBS.isEmpty()) return;
            for (Iterator<Job> it = new ArrayList<>(JOBS).iterator(); it.hasNext(); ) {
                Job job = it.next();
                tick(job);
                if (job.age == Integer.MAX_VALUE) JOBS.remove(job);
            }
        }

        @SubscribeEvent
        public static void onServerStopped(ServerStoppedEvent event) {
            JOBS.clear();
        }
    }
}
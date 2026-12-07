package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecHelpers;
import net.zic.ascension.api.ascension.value.HexColorCodec;

public final class FxParticles {
    private FxParticles() {
    }

    /**
     * A point generator (ring, sphere, helix... or drawn point by point with parts). Describes WHERE particles (or orbs, beams...) go: rings, spheres, slashes, helixes, revolved profiles
     * (bells, vases, domes), cones, boxes, random scatter, etc. Everything is in a local frame (+Y up, +Z forward) that is then
     * rotated, spun, offset and mapped to the world through.
     *
     * Notes on for 1D shapes (ring, arc, line, helix, spiral) (blocks between points)
     * overrides. For ringed shapes (cylinder, cone, profile) is the points PER RING when placement is
     * precise/jittered, the TOTAL when random is the distance between rings.
     */
    public record Shape(Type type, FxNum radius, FxNum height, FxNum length, double arc, int points,
                        double spacing, Placement placement, Frame frame, Vec3 offset, Vec3 rotation, Extras extras,
                        List<ProfilePoint> profile, List<Part> parts) {
        public static final int MAX_POINTS = 4096;
        private static final double MAX_DIM = 128.0D;
        private static final double GOLDEN = 2.399963229728653D;
        private static final Vec3 UP = new Vec3(0, 1, 0);

        public static final Codec<FxParticles.Shape> CODEC = RecordCodecBuilder.create(i -> i.group(
                Type.CODEC.optionalFieldOf("type", Type.POINT).forGetter(FxParticles.Shape::type),
                FxNum.CODEC.optionalFieldOf("radius", FxNum.of(1.0D)).forGetter(FxParticles.Shape::radius),
                FxNum.CODEC.optionalFieldOf("height", FxNum.of(2.0D)).forGetter(FxParticles.Shape::height),
                FxNum.CODEC.optionalFieldOf("length", FxNum.of(4.0D)).forGetter(FxParticles.Shape::length),
                Codec.DOUBLE.optionalFieldOf("arc", 360.0D).forGetter(FxParticles.Shape::arc),
                Codec.INT.optionalFieldOf("points", 32).forGetter(FxParticles.Shape::points),
                Codec.DOUBLE.optionalFieldOf("spacing", 0.0D).forGetter(FxParticles.Shape::spacing),
                Placement.CODEC.optionalFieldOf("placement", Placement.PRECISE).forGetter(FxParticles.Shape::placement),
                Frame.CODEC.optionalFieldOf("frame", Frame.YAW).forGetter(FxParticles.Shape::frame),
                CodecHelpers.VEC3.optionalFieldOf("offset", Vec3.ZERO).forGetter(FxParticles.Shape::offset),
                CodecHelpers.VEC3.optionalFieldOf("rotation", Vec3.ZERO).forGetter(FxParticles.Shape::rotation),
                Extras.MAP_CODEC.forGetter(FxParticles.Shape::extras), // spin, jitter, turns, thickness: still plain keys on the shape
                ProfilePoint.CODEC.listOf().optionalFieldOf("profile", List.of()).forGetter(FxParticles.Shape::profile),
                Part.CODEC.listOf().optionalFieldOf("parts", List.of()).forGetter(FxParticles.Shape::parts)
        ).apply(i, FxParticles.Shape::new));

        public static final FxParticles.Shape POINT = new FxParticles.Shape(Type.POINT, FxNum.of(1.0D), FxNum.of(2.0D),
                FxNum.of(4.0D), 360.0D, 1, 0.0D, Placement.PRECISE, Frame.YAW, Vec3.ZERO, Vec3.ZERO, Extras.DEFAULT,
                List.of(), List.of());

        public Shape {
            profile = profile == null ? List.of() : profile.stream().sorted(Comparator.comparingDouble(ProfilePoint::at)).toList();
            offset = offset == null ? Vec3.ZERO : offset;
            rotation = rotation == null ? Vec3.ZERO : rotation;
            extras = extras == null ? Extras.DEFAULT : extras;
            parts = parts == null ? List.of() : List.copyOf(parts);
        }

        public double spin() {
            return extras.spin();
        }

        public double jitter() {
            return extras.jitter();
        }

        public double turns() {
            return extras.turns();
        }

        public double thickness() {
            return extras.thickness();
        }

        public record Extras(double spin, double jitter, double turns, double thickness) {
            public static final Extras DEFAULT = new Extras(0.0D, 0.0D, 2.0D, 0.0D);
            public static final MapCodec<Extras> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                    Codec.DOUBLE.optionalFieldOf("spin", 0.0D).forGetter(Extras::spin),
                    Codec.DOUBLE.optionalFieldOf("jitter", 0.0D).forGetter(Extras::jitter),
                    Codec.DOUBLE.optionalFieldOf("turns", 2.0D).forGetter(Extras::turns),
                    Codec.DOUBLE.optionalFieldOf("thickness", 0.0D).forGetter(Extras::thickness)
            ).apply(i, Extras::new));
        }

        public record Part(List<Vec3> points, Mode mode, boolean closed, double spacing, boolean connect) {
            public static final Codec<Part> CODEC = RecordCodecBuilder.create(i -> i.group(
                    CodecHelpers.VEC3.listOf().fieldOf("points").forGetter(Part::points),
                    Mode.CODEC.optionalFieldOf("mode", Mode.LINES).forGetter(Part::mode),
                    Codec.BOOL.optionalFieldOf("closed", false).forGetter(Part::closed),
                    Codec.DOUBLE.optionalFieldOf("spacing", 0.3D).forGetter(Part::spacing),
                    Codec.BOOL.optionalFieldOf("connect", false).forGetter(Part::connect)
            ).apply(i, Part::new));

            public Part {
                points = points == null ? List.of() : List.copyOf(points);
            }

            public enum Mode implements FxEnum {
                POINTS, LINES, SMOOTH;
                public static final Codec<Mode> CODEC = FxEnum.codec(Mode.class);
            }
        }

        public enum Type implements FxEnum {
            POINT, RING, DISC, ARC, LINE, HELIX, SPIRAL, SPHERE, SPHERE_VOLUME, CYLINDER, CONE, PROFILE, BOX,
            CUSTOM;
            public static final Codec<Type> CODEC = FxEnum.codec(Type.class);
        }

        public enum Placement implements FxEnum {
            PRECISE, JITTERED, RANDOM;
            public static final Codec<Placement> CODEC = FxEnum.codec(Placement.class);
        }

        public enum Frame implements FxEnum {
            WORLD, YAW, LOOK;
            public static final Codec<Frame> CODEC = FxEnum.codec(Frame.class);

            public Vec3 toWorld(Vec3 local, float yaw, float pitch) {
                return switch (this) {
                    case WORLD -> local;
                    case YAW -> local.yRot((float) Math.toRadians(-yaw));
                    case LOOK -> local.xRot((float) Math.toRadians(-pitch)).yRot((float) Math.toRadians(-yaw));
                };
            }

            public Vec3 toLocal(Vec3 world, float yaw, float pitch) {
                return switch (this) {
                    case WORLD -> world;
                    case YAW -> world.yRot((float) Math.toRadians(yaw));
                    case LOOK -> world.yRot((float) Math.toRadians(yaw)).xRot((float) Math.toRadians(pitch));
                };
            }
        }

        public record ProfilePoint(double at, double scale) {
            public static final Codec<ProfilePoint> CODEC = RecordCodecBuilder.create(i -> i.group(
                    Codec.DOUBLE.fieldOf("at").forGetter(ProfilePoint::at),
                    Codec.DOUBLE.fieldOf("scale").forGetter(ProfilePoint::scale)
            ).apply(i, ProfilePoint::new));
        }

        public record Point(Vec3 pos, Vec3 normal, Vec3 tangent) {
        }

        private static double dim(double v) {
            return Double.isFinite(v) ? Math.clamp(v, 0.0D, MAX_DIM) : 0.0D;
        }

        private int count(double pathLength) {
            if (spacing > 0.0D) {
                return (int) Math.clamp((long) Math.ceil(pathLength / spacing) + 1L, 1L, MAX_POINTS);
            }
            return Math.clamp(points, 1, MAX_POINTS);
        }

        private double scaleAt(double at) {
            if (type == Type.CONE) return at;
            if (type != Type.PROFILE || profile.isEmpty()) return 1.0D;
            ProfilePoint prev = profile.getFirst();
            if (at <= prev.at()) return prev.scale();
            for (int k = 1; k < profile.size(); k++) {
                ProfilePoint cur = profile.get(k);
                if (at <= cur.at()) {
                    double f = (at - prev.at()) / Math.max(1.0E-6D, cur.at() - prev.at());
                    return prev.scale() + (cur.scale() - prev.scale()) * f;
                }
                prev = cur;
            }
            return prev.scale();
        }

        private static double frac(double v) {
            return v - Math.floor(v);
        }

        public List<Point> generate(SkillActionContext sv, float yaw, float pitch, long age, RandomSource rng, double growth) {
            double r = dim(radius.resolve(sv) * growth);
            double h = dim(height.resolve(sv));
            double l = dim(length.resolve(sv) * growth);
            boolean random = placement == Placement.RANDOM;
            List<Point> out = new ArrayList<>();

            switch (type) {
                case POINT -> out.add(new Point(Vec3.ZERO, UP, new Vec3(0, 0, 1)));
                case RING, ARC -> {
                    double a = Math.toRadians(Math.clamp(arc, 0.0D, 360.0D));
                    boolean full = a >= Math.PI * 2 - 1.0E-3D;
                    int n = count(a * r);
                    for (int i = 0; i < n; i++) {
                        double t = random ? rng.nextDouble() : full ? i / (double) n : n == 1 ? 0.5D : i / (double) (n - 1);
                        double ang = full ? t * Math.PI * 2 : (t - 0.5D) * a;
                        double s = Math.sin(ang), c = Math.cos(ang);
                        out.add(new Point(new Vec3(s * r, (rng.nextDouble() - 0.5D) * thickness(), c * r), new Vec3(s, 0, c), new Vec3(c, 0, -s)));
                    }
                }
                case LINE -> {
                    int n = count(l);
                    for (int i = 0; i < n; i++) {
                        double t = random ? rng.nextDouble() : n == 1 ? 0.5D : i / (double) (n - 1);
                        out.add(new Point(new Vec3((rng.nextDouble() - 0.5D) * thickness(), (rng.nextDouble() - 0.5D) * thickness(), l * t),
                                UP, new Vec3(0, 0, 1)));
                    }
                }
                case HELIX -> {
                    double ang = turns() * Math.PI * 2;
                    int n = count(Math.hypot(ang * r, h));
                    for (int i = 0; i < n; i++) {
                        double t = random ? rng.nextDouble() : n == 1 ? 0.5D : i / (double) (n - 1);
                        double s = Math.sin(t * ang), c = Math.cos(t * ang);
                        out.add(new Point(new Vec3(s * r, t * h, c * r), new Vec3(s, 0, c), new Vec3(c, 0, -s)));
                    }
                }
                case SPIRAL -> {
                    double ang = turns() * Math.PI * 2;
                    int n = count(turns() * Math.PI * r);
                    for (int i = 0; i < n; i++) {
                        double t = random ? rng.nextDouble() : n == 1 ? 0.5D : i / (double) (n - 1);
                        double s = Math.sin(t * ang), c = Math.cos(t * ang);
                        out.add(new Point(new Vec3(s * r * t, 0, c * r * t), new Vec3(s, 0, c), new Vec3(c, 0, -s)));
                    }
                }
                case DISC -> {
                    int n = Math.clamp(points, 1, MAX_POINTS);
                    for (int i = 0; i < n; i++) {
                        double rr = r * Math.sqrt(random ? rng.nextDouble() : (i + 0.5D) / n);
                        double th = random ? rng.nextDouble() * Math.PI * 2 : i * GOLDEN;
                        double s = Math.sin(th), c = Math.cos(th);
                        out.add(new Point(new Vec3(s * rr, 0, c * rr), new Vec3(s, 0, c), new Vec3(c, 0, -s)));
                    }
                }
                case SPHERE, SPHERE_VOLUME -> {
                    int n = Math.clamp(points, 1, MAX_POINTS);
                    for (int i = 0; i < n; i++) {
                        double y = random ? rng.nextDouble() * 2 - 1 : 1 - 2 * (i + 0.5D) / n;
                        double ring = Math.sqrt(Math.max(0, 1 - y * y));
                        double th = random ? rng.nextDouble() * Math.PI * 2 : i * GOLDEN;
                        Vec3 dir = new Vec3(Math.sin(th) * ring, y, Math.cos(th) * ring);
                        double rr = type == Type.SPHERE ? r : r * Math.cbrt(random ? rng.nextDouble() : (i + 0.5D) / n);
                        out.add(new Point(dir.scale(rr), dir, new Vec3(Math.cos(th), 0, -Math.sin(th))));
                    }
                }
                case CUSTOM -> custom(out, r);
                case BOX -> {
                    int n = Math.clamp(points, 1, MAX_POINTS);
                    double a1 = 0.8191725133961645D, a2 = 0.6710436067037893D, a3 = 0.5497004779019703D;
                    for (int i = 0; i < n; i++) {
                        double x = random ? rng.nextDouble() : frac(0.5D + a1 * (i + 1));
                        double y = random ? rng.nextDouble() : frac(0.5D + a2 * (i + 1));
                        double z = random ? rng.nextDouble() : frac(0.5D + a3 * (i + 1));
                        out.add(new Point(new Vec3((x * 2 - 1) * r, y * h, z * l), UP, new Vec3(0, 0, 1)));
                    }
                }
                case CYLINDER, CONE, PROFILE -> {
                    double axis = type == Type.CONE ? l : h;
                    int rings = spacing > 0.0D ? (int) Math.min(256, Math.floor(axis / spacing) + 1) : 8;
                    rings = Math.max(2, rings);
                    int perRing = Math.max(3, Math.min(points, MAX_POINTS / rings));
                    int total = random ? Math.clamp(points, 1, MAX_POINTS) : rings * perRing;
                    for (int idx = 0; idx < total; idx++) {
                        double at, th;
                        if (random) {
                            at = rng.nextDouble();
                            th = rng.nextDouble() * Math.PI * 2;
                        } else {
                            int ring = idx / perRing, j = idx % perRing;
                            at = ring / (rings - 1.0D);
                            th = (j + (placement == Placement.JITTERED ? (ring & 1) * 0.5D : 0.0D)) / perRing * Math.PI * 2;
                        }
                        double rr = r * scaleAt(at), s = Math.sin(th), c = Math.cos(th);
                        Vec3 pos = new Vec3(s * rr, at * axis, c * rr), n = new Vec3(s, 0, c), t = new Vec3(c, 0, -s);
                        if (type == Type.CONE) { // axis along +Z instead of +Y
                            pos = new Vec3(pos.x, pos.z, pos.y);
                            n = new Vec3(n.x, n.z, n.y);
                            t = new Vec3(t.x, t.z, t.y);
                        }
                        out.add(new Point(pos, n, t));
                    }
                }
            }
            return transform(out, yaw, pitch, age, rng);
        }

        //hand-drawn shapes
        private void custom(List<Point> out, double scale) {
            Vec3 last = null;
            for (Part part : parts) {
                List<Vec3> control = new ArrayList<>();
                if (part.connect() && last != null && part.mode() != Part.Mode.POINTS) control.add(last);
                for (Vec3 p : part.points()) control.add(p.scale(scale));
                if (control.isEmpty()) continue;
                List<Vec3> samples = switch (part.mode()) {
                    case POINTS -> control;
                    case LINES -> lines(control, part.closed(), part.spacing());
                    case SMOOTH -> smooth(control, part.closed(), part.spacing());
                };
                for (int i = 0; i < samples.size() && out.size() < MAX_POINTS; i++) {
                    Vec3 pos = samples.get(i);
                    Vec3 ahead = i + 1 < samples.size() ? samples.get(i + 1).subtract(pos) : pos.subtract(samples.get(Math.max(0, i - 1)));
                    Vec3 tangent = ahead.lengthSqr() < 1.0E-8D ? new Vec3(0, 0, 1) : ahead.normalize();
                    Vec3 normal = pos.lengthSqr() < 1.0E-8D ? UP : pos.normalize();
                    out.add(new Point(pos, normal, tangent));
                }
                last = samples.getLast();
            }
        }

        private static List<Vec3> lines(List<Vec3> control, boolean closed, double spacing) {
            double step = Math.max(0.02D, spacing);
            List<Vec3> out = new ArrayList<>();
            int segments = closed && control.size() > 2 ? control.size() : control.size() - 1;
            for (int i = 0; i < segments; i++) {
                Vec3 a = control.get(i), b = control.get((i + 1) % control.size());
                int n = Math.max(1, (int) Math.ceil(a.distanceTo(b) / step));
                for (int k = 0; k < n; k++) out.add(a.lerp(b, k / (double) n));
            }
            if (!closed || control.size() <= 2) out.add(control.getLast());
            return out;
        }

        private static List<Vec3> smooth(List<Vec3> control, boolean closed, double spacing) {
            if (control.size() < 3) return lines(control, closed, spacing);
            double step = Math.max(0.02D, spacing);
            int count = control.size();
            List<Vec3> out = new ArrayList<>();
            int segments = closed ? count : count - 1;
            for (int i = 0; i < segments; i++) {
                Vec3 p1 = control.get(i), p2 = control.get((i + 1) % count);
                Vec3 p0 = closed ? control.get((i - 1 + count) % count) : i == 0 ? p1.scale(2).subtract(p2) : control.get(i - 1);
                Vec3 p3 = closed ? control.get((i + 2) % count) : i + 2 >= count ? p2.scale(2).subtract(p1) : control.get(i + 2);
                int n = Math.max(1, (int) Math.ceil(p1.distanceTo(p2) / step));
                for (int k = 0; k < n; k++) {
                    double t = k / (double) n, t2 = t * t, t3 = t2 * t;
                    out.add(p1.scale(2).add(p2.subtract(p0).scale(t))
                            .add(p0.scale(2).subtract(p1.scale(5)).add(p2.scale(4)).subtract(p3).scale(t2))
                            .add(p1.scale(3).subtract(p0).subtract(p2.scale(3)).add(p3).scale(t3)).scale(0.5D));
                }
            }
            if (!closed) out.add(control.getLast());
            return out;
        }

        private List<Point> transform(List<Point> raw, float yaw, float pitch, long age, RandomSource rng) {
            float spinRad = (float) Math.toRadians(spin() * age);
            float rx = (float) Math.toRadians(rotation.x), ry = (float) Math.toRadians(rotation.y), rz = (float) Math.toRadians(rotation.z);
            List<Point> out = new ArrayList<>(raw.size());
            for (Point p : raw) {
                Vec3 pos = p.pos();
                if (jitter() > 0.0D) {
                    pos = pos.add(rng.nextGaussian() * jitter(), rng.nextGaussian() * jitter(), rng.nextGaussian() * jitter());
                }
                pos = orient(pos, spinRad, rx, ry, rz).add(offset);
                out.add(new Point(frame.toWorld(pos, yaw, pitch),
                        frame.toWorld(orient(p.normal(), spinRad, rx, ry, rz), yaw, pitch),
                        frame.toWorld(orient(p.tangent(), spinRad, rx, ry, rz), yaw, pitch)));
            }
            return out;
        }

        private static Vec3 orient(Vec3 v, float spin, float rx, float ry, float rz) {
            return v.yRot(spin).xRot(rx).yRot(ry).zRot(rz);
        }
    }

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

    public record Burst(FxParticles.Shape shape, Emitter emitter) {
        public static final Codec<Burst> CODEC = RecordCodecBuilder.create(i -> i.group(
                FxParticles.Shape.CODEC.optionalFieldOf("shape", FxParticles.Shape.POINT).forGetter(Burst::shape),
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

    //emission
    public static int emit(ServerLevel level, Emitter emitter, List<FxParticles.Shape.Point> points, int from, int to, Vec3 anchor,
                           SkillActionContext sv, RandomSource rng) {
        ParticleOptions options = emitter.options();
        if (options == null) return 0;
        double speed = Math.clamp(emitter.speed().resolve(sv), 0.0D, 8.0D);
        int emitted = 0;
        for (int idx = Math.max(0, from); idx < Math.min(points.size(), to); idx++) {
            if (emitter.chance() < 1.0D && rng.nextDouble() > emitter.chance()) continue;
            FxParticles.Shape.Point p = points.get(idx);
            for (int k = 0; k < Math.max(1, emitter.perPoint()); k++) {
                if (emitted >= emitter.maxParticles()) return emitted;
                Vec3 pos = anchor.add(p.pos());
                Vec3 v = direction(emitter, p, rng, anchor.subtract(pos));
                double s = speed * (1.0D + emitter.speedJitter() * (rng.nextDouble() * 2 - 1));
                v = v.scale(s);
                if (emitter.spread() > 0.0D) {
                    v = v.add(rng.nextGaussian() * emitter.spread(), rng.nextGaussian() * emitter.spread(), rng.nextGaussian() * emitter.spread());
                }
                level.sendParticles(options, pos.x, pos.y, pos.z, 0, v.x, v.y, v.z, 1.0D);
                emitted++;
            }
        }
        return emitted;
    }

    private static Vec3 direction(Emitter e, FxParticles.Shape.Point p, RandomSource rng, Vec3 toCenter) {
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

    public static void emitBurst(ServerLevel level, Burst burst, Vec3 anchor, float yaw, float pitch, SkillActionContext sv,
                                 long age, RandomSource rng, double growth) {
        List<FxParticles.Shape.Point> pts = burst.shape().generate(sv, yaw, pitch, age, rng, growth);
        emit(level, burst.emitter(), pts, 0, pts.size(), anchor, sv, rng);
    }

    public static void emitLine(ServerLevel level, Emitter emitter, Vec3 a, Vec3 b, int count, SkillActionContext sv, RandomSource rng) {
        List<FxParticles.Shape.Point> pts = new ArrayList<>();
        Vec3 d = b.subtract(a);
        Vec3 n = d.lengthSqr() < 1.0E-6D ? new Vec3(0, 1, 0) : d.normalize();
        for (int i = 0; i < Math.max(2, count); i++) {
            pts.add(new FxParticles.Shape.Point(d.scale(i / (double) (Math.max(2, count) - 1)), n, n));
        }
        emit(level, emitter, pts, 0, pts.size(), a, sv, rng);
    }

    //timed / following emitters

    private static final List<Job> JOBS = new ArrayList<>();
    private static final int MAX_LIFETIME = 72000;

    private static final class Job {
        ServerLevel level;
        UUID subject;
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
        List<FxParticles.Shape.Point> pts = job.burst.shape().generate(sv, yaw, pitch, job.level.getGameTime(), rng, growth);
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
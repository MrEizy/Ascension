package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.zic.ascension.api.ascension.datapack.CodecHelpers;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A point generator. Describes WHERE particles (or orbs, beams...) go: rings, spheres, slashes, helixes, revolved profiles
 * (bells, vases, domes), cones, boxes, random scatter, etc. Everything is in a local frame (+Y up, +Z forward) that is then
 * rotated, spun, offset and mapped to the world through.
 *
 * Notes on: for 1D shapes (ring, arc, line, helix, spiral) (blocks between points)
 * For ringed shapes (cylinder, cone, profile) is the points PER RING when placement is
 * precise/jittered, the TOTAL when random is the distance between rings.
 */
public record FxShape(Type type, FxNum radius, FxNum height, FxNum length, double arc, int points,
                      double spacing, Placement placement, Frame frame, Vec3 offset, Vec3 rotation, double spin,
                      double jitter, double turns, double thickness, List<ProfilePoint> profile) {
    public static final int MAX_POINTS = 4096;
    private static final double MAX_DIM = 128.0D;
    private static final double GOLDEN = 2.399963229728653D;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    public static final Codec<FxShape> CODEC = RecordCodecBuilder.create(i -> i.group(
            Type.CODEC.optionalFieldOf("type", Type.POINT).forGetter(FxShape::type),
            FxNum.CODEC.optionalFieldOf("radius", FxNum.of(1.0D)).forGetter(FxShape::radius),
            FxNum.CODEC.optionalFieldOf("height", FxNum.of(2.0D)).forGetter(FxShape::height),
            FxNum.CODEC.optionalFieldOf("length", FxNum.of(4.0D)).forGetter(FxShape::length),
            Codec.DOUBLE.optionalFieldOf("arc", 360.0D).forGetter(FxShape::arc),
            Codec.INT.optionalFieldOf("points", 32).forGetter(FxShape::points),
            Codec.DOUBLE.optionalFieldOf("spacing", 0.0D).forGetter(FxShape::spacing),
            Placement.CODEC.optionalFieldOf("placement", Placement.PRECISE).forGetter(FxShape::placement),
            Frame.CODEC.optionalFieldOf("frame", Frame.YAW).forGetter(FxShape::frame),
            CodecHelpers.VEC3.optionalFieldOf("offset", Vec3.ZERO).forGetter(FxShape::offset),
            CodecHelpers.VEC3.optionalFieldOf("rotation", Vec3.ZERO).forGetter(FxShape::rotation),
            Codec.DOUBLE.optionalFieldOf("spin", 0.0D).forGetter(FxShape::spin),
            Codec.DOUBLE.optionalFieldOf("jitter", 0.0D).forGetter(FxShape::jitter),
            Codec.DOUBLE.optionalFieldOf("turns", 2.0D).forGetter(FxShape::turns),
            Codec.DOUBLE.optionalFieldOf("thickness", 0.0D).forGetter(FxShape::thickness),
            ProfilePoint.CODEC.listOf().optionalFieldOf("profile", List.of()).forGetter(FxShape::profile)
    ).apply(i, FxShape::new));

    public static final FxShape POINT = new FxShape(Type.POINT, FxNum.of(1.0D), FxNum.of(2.0D),
            FxNum.of(4.0D), 360.0D, 1, 0.0D, Placement.PRECISE, Frame.YAW, Vec3.ZERO, Vec3.ZERO, 0.0D,
            0.0D, 2.0D, 0.0D, List.of());

    public FxShape {
        profile = profile == null ? List.of() : profile.stream().sorted(Comparator.comparingDouble(ProfilePoint::at)).toList();
        offset = offset == null ? Vec3.ZERO : offset;
        rotation = rotation == null ? Vec3.ZERO : rotation;
    }

    public enum Type implements FxEnum {
        POINT, RING, DISC, ARC, LINE, HELIX, SPIRAL, SPHERE, SPHERE_VOLUME, CYLINDER, CONE, PROFILE, BOX;
        public static final Codec<Type> CODEC = FxEnum.codec(Type.class);
    }

    /** PRECISE: evenly distributed, JITTERED: even + staggered rings/noise, RANDOM: random samples of the shape. */
    public enum Placement implements FxEnum {
        PRECISE, JITTERED, RANDOM;
        public static final Codec<Placement> CODEC = FxEnum.codec(Placement.class);
    }

    /** WORLD: axes are world axes. YAW: +Z is the subject's horizontal facing. LOOK: +Z is where the subject looks. */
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

    /** radius multiplier {@code scale} at height fraction {@code at} (0 bottom .. 1 top) of a revolved profile. */
    public record ProfilePoint(double at, double scale) {
        public static final Codec<ProfilePoint> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.fieldOf("at").forGetter(ProfilePoint::at),
                Codec.DOUBLE.fieldOf("scale").forGetter(ProfilePoint::scale)
        ).apply(i, ProfilePoint::new));
    }

    /** pos is relative to the shape's anchor, in world orientation. normal points away from the shape axis, tangent circles it. */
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

    /** @param growth multiplies radius and length (animated shockwaves) */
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
                    out.add(new Point(new Vec3(s * r, (rng.nextDouble() - 0.5D) * thickness, c * r), new Vec3(s, 0, c), new Vec3(c, 0, -s)));
                }
            }
            case LINE -> {
                int n = count(l);
                for (int i = 0; i < n; i++) {
                    double t = random ? rng.nextDouble() : n == 1 ? 0.5D : i / (double) (n - 1);
                    out.add(new Point(new Vec3((rng.nextDouble() - 0.5D) * thickness, (rng.nextDouble() - 0.5D) * thickness, l * t),
                            UP, new Vec3(0, 0, 1)));
                }
            }
            case HELIX -> {
                double ang = turns * Math.PI * 2;
                int n = count(Math.hypot(ang * r, h));
                for (int i = 0; i < n; i++) {
                    double t = random ? rng.nextDouble() : n == 1 ? 0.5D : i / (double) (n - 1);
                    double s = Math.sin(t * ang), c = Math.cos(t * ang);
                    out.add(new Point(new Vec3(s * r, t * h, c * r), new Vec3(s, 0, c), new Vec3(c, 0, -s)));
                }
            }
            case SPIRAL -> {
                double ang = turns * Math.PI * 2;
                int n = count(turns * Math.PI * r);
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

    private List<Point> transform(List<Point> raw, float yaw, float pitch, long age, RandomSource rng) {
        float spinRad = (float) Math.toRadians(spin * age);
        float rx = (float) Math.toRadians(rotation.x), ry = (float) Math.toRadians(rotation.y), rz = (float) Math.toRadians(rotation.z);
        List<Point> out = new ArrayList<>(raw.size());
        for (Point p : raw) {
            Vec3 pos = p.pos();
            if (jitter > 0.0D) {
                pos = pos.add(rng.nextGaussian() * jitter, rng.nextGaussian() * jitter, rng.nextGaussian() * jitter);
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
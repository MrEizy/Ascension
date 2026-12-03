package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.skill.castable.action.ActionSubject;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.impl.core.skill.castable.SkillActionRuntime;
import net.zic.ascension.impl.datapack.skill.AscensionSkillActionTypes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A slash that flies the way you look (up and down too) and cuts the world open behind its edge: a crevasse (a ravine that is widest at the top and narrows
 * with depth) carved through whatever it meets, damaging everything that stands in it, with a particle crescent flying at its
 * front. Every size is a number that can scale with realm and mastery.
 */
public final class FxSlashActions {
    private FxSlashActions() {
    }

    public record SlashWave(ActionSubject subject, FxNum speed, FxNum range, FxNum width, FxNum height, FxNum depth, double taper,
                            double tilt, Optional<FxDamage> damage, FxTargeting.TargetFilter filter, List<SkillAction> onHit,
                            FxBlocks.Filter blockFilter, FxBlocks.Result blockResult, boolean respectProtection,
                            Optional<FxParticles.Burst> slash, Optional<FxParticles.Burst> trail)
            implements SkillAction {
        public static final MapCodec<SlashWave> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.CASTER).forGetter(SlashWave::subject),
                FxNum.CODEC.optionalFieldOf("speed", FxNum.of(1.4D)).forGetter(SlashWave::speed),
                FxNum.CODEC.optionalFieldOf("range", FxNum.of(24.0D)).forGetter(SlashWave::range),
                FxNum.CODEC.optionalFieldOf("width", FxNum.of(4.0D)).forGetter(SlashWave::width),
                FxNum.CODEC.optionalFieldOf("height", FxNum.of(3.0D)).forGetter(SlashWave::height),
                FxNum.CODEC.optionalFieldOf("depth", FxNum.of(6.0D)).forGetter(SlashWave::depth),
                Codec.DOUBLE.optionalFieldOf("taper", 0.6D).forGetter(SlashWave::taper),
                Codec.DOUBLE.optionalFieldOf("tilt", 20.0D).forGetter(SlashWave::tilt),
                FxDamage.CODEC.optionalFieldOf("damage").forGetter(SlashWave::damage),
                FxTargeting.TargetFilter.CODEC.optionalFieldOf("filter", FxTargeting.TargetFilter.DEFAULT).forGetter(SlashWave::filter),
                SkillAction.CODEC.listOf().optionalFieldOf("on_hit", List.of()).forGetter(SlashWave::onHit),
                FxBlocks.Filter.CODEC.optionalFieldOf("block_filter", FxBlocks.Filter.DEFAULT).forGetter(SlashWave::blockFilter),
                FxBlocks.Result.CODEC.optionalFieldOf("block_result", FxBlocks.Result.DEFAULT).forGetter(SlashWave::blockResult),
                Codec.BOOL.optionalFieldOf("respect_protection", true).forGetter(SlashWave::respectProtection),
                FxParticles.Burst.CODEC.optionalFieldOf("slash").forGetter(SlashWave::slash),
                FxParticles.Burst.CODEC.optionalFieldOf("trail").forGetter(SlashWave::trail)
        ).apply(i, SlashWave::new));

        public SlashWave {
            onHit = onHit == null ? List.of() : List.copyOf(onHit);
        }

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.SLASH_WAVE.get();
        }

        @Override
        public void apply(SkillActionContext context) {
            LivingEntity caster = context.caster();
            LivingEntity facing = context.entity(subject) != null ? context.entity(subject) : caster;
            if (caster == null || facing == null) return;
            RandomSource rng = context.level().getRandom();

            // the whole look direction, so it can fly up and down as well as sideways
            Vec3 dir = facing.getLookAngle();
            if (dir.lengthSqr() < 1.0E-6D) dir = new Vec3(0, 0, 1);
            dir = dir.normalize();
            // the cut's plane is perpendicular to the flight: `right` is sideways, `up` the way its blade stands
            Vec3 right0 = Math.abs(dir.y) > 0.999D ? new Vec3(1, 0, 0) : new Vec3(-dir.z, 0.0D, dir.x).normalize();
            Vec3 up0 = right0.cross(dir).normalize();
            // random roll each cast: always upright, tipped a little to one side so it can run diagonally
            double roll = Math.toRadians((rng.nextDouble() * 2.0D - 1.0D) * Math.clamp(tilt, 0.0D, 90.0D));

            Wave w = new Wave();
            w.level = context.level();
            w.owner = caster.getUUID();
            w.ctx = context;
            w.spec = this;
            w.dir = dir;
            w.right = rotateAbout(right0, dir, roll);
            w.up = rotateAbout(up0, dir, roll);
            w.roll = roll;
            w.yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
            w.pitch = (float) Math.toDegrees(Math.asin(Math.clamp(-dir.y, -1.0D, 1.0D)));
            w.pos = facing.position().add(dir);
            w.speed = Math.clamp(speed.resolve(context), 0.2D, 4.0D);
            w.range = Math.clamp(range.resolve(context), 1.0D, 96.0D);
            w.remaining = w.range;
            w.halfWidth = Math.clamp(width.resolve(context), 0.5D, 48.0D) / 2.0D;
            w.height = Math.clamp(height.resolve(context), 0.0D, 32.0D);
            w.depth = Math.clamp(depth.resolve(context), 0.0D, 48.0D);
            w.taper = Math.clamp(taper, 0.0D, 1.0D);
            WAVES.add(w);
        }
    }

    /** Rotates v around the unit axis by angle (radians). */
    private static Vec3 rotateAbout(Vec3 v, Vec3 axis, double angle) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        return v.scale(cos).add(axis.cross(v).scale(sin)).add(axis.scale(axis.dot(v) * (1.0D - cos)));
    }


    private static final List<Wave> WAVES = new ArrayList<>();

    private static final class Wave {
        ServerLevel level;
        UUID owner;
        SkillActionContext ctx;
        SlashWave spec;
        Vec3 pos, dir, right, up;
        float yaw, pitch;
        double roll, speed, range, remaining, travelled, halfWidth, height, depth, taper;
        int age;
        final Set<Integer> hit = new HashSet<>();
    }

    private static void tick(Wave w) {
        RandomSource rng = w.level.getRandom();
        LivingEntity owner = w.level.getEntity(w.owner) instanceof LivingEntity l ? l : null;
        double step = Math.min(w.speed, w.remaining);
        w.pos = w.pos.add(w.dir.scale(step));
        w.remaining -= step;
        w.travelled += step;
        w.age++;

        if (owner != null || !w.spec.respectProtection()) carve(w, owner, step, rng);
        damage(w, owner, step, rng);
        visuals(w, rng);
    }

    /**
     * The crescent: the shape from the datapack (an arc standing up, bulging forward) is drawn at the front in the look frame,
     * tipped by this wave's roll, and centred on the middle of the cut. The trail is drawn a little behind, from the bottom of the cut
     * upward, with the same roll.
     */
    private static void visuals(Wave w, RandomSource rng) {
        Vec3 centreShift = w.up.scale((w.height - w.depth) / 2.0D);
        w.spec.slash().ifPresent(b -> drawRolled(w, b, w.pos.add(centreShift), rng));
        // the trail starts at the bottom of the cut and builds upward, a little behind the front
        w.spec.trail().ifPresent(b -> drawRolled(w, b, w.pos.subtract(w.dir.scale(1.5D)).subtract(w.up.scale(w.depth)), rng));
    }

    private static void drawRolled(Wave w, FxParticles.Burst burst, Vec3 anchor, RandomSource rng) {
        List<FxShape.Point> points = burst.shape().generate(w.ctx, w.yaw, w.pitch, w.age, rng, 1.0D);
        List<FxShape.Point> rolled = new ArrayList<>(points.size());
        for (FxShape.Point p : points) {
            rolled.add(new FxShape.Point(rotateAbout(p.pos(), w.dir, w.roll), rotateAbout(p.normal(), w.dir, w.roll),
                    rotateAbout(p.tangent(), w.dir, w.roll)));
        }
        FxParticles.emit(w.level, burst.emitter(), rolled, 0, rolled.size(), anchor, w.ctx, rng);
    }

    private static boolean inSlab(Wave w, double f, double l, double v, double step, double margin) {
        if (f < -step - 0.5D - margin || f > 0.5D + margin) return false;
        if (v < -w.depth - margin || v > w.height + margin) return false;
        double half = w.halfWidth * (v < 0.0D && w.depth > 0.0D ? 1.0D - w.taper * Math.min(1.0D, -v / w.depth) : 1.0D);
        return Math.abs(l) <= half + margin;
    }

    /** The box around the slab just behind the front edge. */
    private static AABB slabBounds(Wave w, double step) {
        double hw = w.halfWidth + 1.0D;
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (double sl : new double[]{-hw, hw}) {
            for (double sv : new double[]{-w.depth - 1.0D, w.height + 1.0D}) {
                for (double sf : new double[]{-step - 1.0D, 1.0D}) {
                    Vec3 c = w.pos.add(w.right.scale(sl)).add(w.up.scale(sv)).add(w.dir.scale(sf));
                    minX = Math.min(minX, c.x);
                    maxX = Math.max(maxX, c.x);
                    minY = Math.min(minY, c.y);
                    maxY = Math.max(maxY, c.y);
                    minZ = Math.min(minZ, c.z);
                    maxZ = Math.max(maxZ, c.z);
                }
            }
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** The slab of world just behind the front edge becomes a crevasse: wide at the top, narrowing with depth, with ragged edges. */
    private static void carve(Wave w, LivingEntity owner, double step, RandomSource rng) {
        AABB box = slabBounds(w, step);
        for (int x = (int) Math.floor(box.minX); x <= (int) Math.ceil(box.maxX); x++) {
            for (int y = (int) Math.floor(box.minY); y <= (int) Math.ceil(box.maxY); y++) {
                for (int z = (int) Math.floor(box.minZ); z <= (int) Math.ceil(box.maxZ); z++) {
                    Vec3 rel = new Vec3(x + 0.5D - w.pos.x, y + 0.5D - w.pos.y, z + 0.5D - w.pos.z);
                    // ragged edge: a stable pseudo-random nudge per block so the ravine wall is not a ruler line
                    double fuzz = (((x * 73856093) ^ (y * 83492791) ^ (z * 19349663)) & 255) / 255.0D - 0.5D;
                    if (!inSlab(w, rel.dot(w.dir), rel.dot(w.right) + fuzz * 0.9D, rel.dot(w.up), step, 0.0D)) continue;
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!w.level.isInWorldBounds(pos)) continue;
                    FxBlocks.breakOne(w.level, pos, owner, w.pos, w.spec.blockFilter(), w.spec.blockResult(), w.spec.respectProtection(), rng, w.ctx.skill());
                }
            }
        }
    }

    private static void damage(Wave w, LivingEntity owner, double step, RandomSource rng) {
        if (owner == null || (w.spec.damage().isEmpty() && w.spec.onHit().isEmpty())) return;
        for (LivingEntity target : w.level.getEntitiesOfClass(LivingEntity.class, slabBounds(w, step))) {
            if (w.hit.contains(target.getId()) || !w.spec.filter().test(owner, target)) continue;
            Vec3 c = target.getBoundingBox().getCenter();
            Vec3 rel = c.subtract(w.pos);
            if (!inSlab(w, rel.dot(w.dir), rel.dot(w.right), rel.dot(w.up), step, target.getBbWidth() / 2.0D)) continue;
            w.hit.add(target.getId());
            SkillActionContext tctx = w.ctx.retarget(target, c);
            w.spec.damage().ifPresent(d -> d.apply(tctx, target, Math.min(1.0D, w.travelled / w.range), w.pos, rng));
            if (!w.spec.onHit().isEmpty()) SkillActionRuntime.execute(tctx, w.spec.onHit());
        }
    }

    @EventBusSubscriber(modid = AscensionCraft.MOD_ID)
    public static final class Events {
        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            if (WAVES.isEmpty()) return;
            for (Wave w : new ArrayList<>(WAVES)) {
                tick(w);
                if (w.remaining <= 0.001D) WAVES.remove(w);
            }
        }

        @SubscribeEvent
        public static void onServerStopped(ServerStoppedEvent event) {
            WAVES.clear();
        }
    }
}
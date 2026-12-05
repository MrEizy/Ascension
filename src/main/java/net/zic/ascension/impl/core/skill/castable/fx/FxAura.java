package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.impl.core.skill.castable.SkillActionRuntime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Auras are skills that stay ON after the cast: a timed session on the caster with its own variables, per-tick actions, hooks for
 * being hurt / hitting things, and orbiting followers that auto-attack. This is what Foxfire (orbs that shoot nearby enemies) and
 * Indestructible Vajra (absorb damage, release it when it ends) are made of. Everything inside is plain SkillActions, so any
 * existing action (particle_shape, area_effect, block_break, damage, effect, sound, screen_fx...) can be used in the hooks.
 */
public final class FxAura {
    private FxAura() {
    }

    public static final Identifier AGE = AscensionCraft.prefix("aura/age");
    public static final Identifier REMAINING = AscensionCraft.prefix("aura/remaining");
    public static final Identifier DAMAGE_TAKEN = AscensionCraft.prefix("aura/damage_taken");
    public static final Identifier HIT_DAMAGE = AscensionCraft.prefix("aura/hit_damage");

    /** What casting again does while the aura is up. */
    public enum Stacking implements FxEnum {
        IGNORE, REFRESH, REPLACE, TOGGLE;
        public static final Codec<Stacking> CODEC = FxEnum.codec(Stacking.class);
    }

    public enum Layout implements FxEnum {
        RING, /** flat ring around the caster */
        WHEEL, /** vertical ring facing the way the caster faces */
        FIGURE_EIGHT,
        TRAIL, /** each follower trails the caster's path, {@code lag} ticks apart */
        BEHIND; /** fan behind the caster */
        public static final Codec<Layout> CODEC = FxEnum.codec(Layout.class);
    }

    /** Runs when the aura owner takes damage. absorb = fraction of the hit negated; it is stored (x store_ratio) in a variable. */
    public record Hurt(double absorb, Optional<Identifier> storeVariable, double storeRatio, Optional<FxNum> maxStored,
                       List<SkillAction> actions) {
        public static final Codec<Hurt> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.optionalFieldOf("absorb", 0.0D).forGetter(Hurt::absorb),
                Identifier.CODEC.optionalFieldOf("store_variable").forGetter(Hurt::storeVariable),
                Codec.DOUBLE.optionalFieldOf("store_ratio", 1.0D).forGetter(Hurt::storeRatio),
                FxNum.CODEC.optionalFieldOf("max_stored").forGetter(Hurt::maxStored),
                SkillAction.CODEC.listOf().optionalFieldOf("actions", List.of()).forGetter(Hurt::actions)
        ).apply(i, Hurt::new));

        public Hurt {
            actions = actions == null ? List.of() : List.copyOf(actions);
        }
    }

    /** Runs (target = victim) when the aura owner damages something. */
    public record Hit(int cooldown, List<SkillAction> actions) {
        public static final Codec<Hit> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("cooldown", 0).forGetter(Hit::cooldown),
                SkillAction.CODEC.listOf().optionalFieldOf("actions", List.of()).forGetter(Hit::actions)
        ).apply(i, Hit::new));

        public Hit {
            actions = actions == null ? List.of() : List.copyOf(actions);
        }
    }

    public record Attack(FxNum range, int interval, FxTargeting.Selection select, FxTargeting.TargetFilter filter,
                         int targets, Optional<FxDamage> damage, List<SkillAction> onHit, Optional<FxParticles.Emitter> beam,
                         int beamPoints, Optional<FxParticles.Burst> impact, Optional<Identifier> sound) {
        public static final Codec<Attack> CODEC = RecordCodecBuilder.create(i -> i.group(
                FxNum.CODEC.optionalFieldOf("range", FxNum.of(10.0D)).forGetter(Attack::range),
                Codec.INT.optionalFieldOf("interval", 20).forGetter(Attack::interval),
                FxTargeting.Selection.CODEC.optionalFieldOf("select", FxTargeting.Selection.NEAREST).forGetter(Attack::select),
                FxTargeting.TargetFilter.CODEC.optionalFieldOf("filter", FxTargeting.TargetFilter.DEFAULT).forGetter(Attack::filter),
                Codec.INT.optionalFieldOf("targets", 1).forGetter(Attack::targets),
                FxDamage.CODEC.optionalFieldOf("damage").forGetter(Attack::damage),
                SkillAction.CODEC.listOf().optionalFieldOf("on_hit", List.of()).forGetter(Attack::onHit),
                FxParticles.Emitter.CODEC.optionalFieldOf("beam").forGetter(Attack::beam),
                Codec.INT.optionalFieldOf("beam_points", 20).forGetter(Attack::beamPoints),
                FxParticles.Burst.CODEC.optionalFieldOf("impact").forGetter(Attack::impact),
                Identifier.CODEC.optionalFieldOf("sound").forGetter(Attack::sound)
        ).apply(i, Attack::new));

        public Attack {
            onHit = onHit == null ? List.of() : List.copyOf(onHit);
        }
    }

    /** A group of followers: orbiting orbs, a trailing chain, a wheel of blades... drawn with particles, optionally attacking. */
    public record Orbital(FxNum count, Layout layout, FxNum radius, double height, double bobAmplitude, double bobSpeed,
                          double angularSpeed, double spread, int lag, Optional<FxParticles.Burst> body,
                          Optional<FxParticles.Burst> trail, Optional<Attack> attack) {
        public static final Codec<Orbital> CODEC = RecordCodecBuilder.create(i -> i.group(
                FxNum.CODEC.optionalFieldOf("count", FxNum.of(3.0D)).forGetter(Orbital::count),
                Layout.CODEC.optionalFieldOf("layout", Layout.RING).forGetter(Orbital::layout),
                FxNum.CODEC.optionalFieldOf("radius", FxNum.of(2.0D)).forGetter(Orbital::radius),
                Codec.DOUBLE.optionalFieldOf("height", 1.5D).forGetter(Orbital::height),
                Codec.DOUBLE.optionalFieldOf("bob_amplitude", 0.0D).forGetter(Orbital::bobAmplitude),
                Codec.DOUBLE.optionalFieldOf("bob_speed", 0.05D).forGetter(Orbital::bobSpeed),
                Codec.DOUBLE.optionalFieldOf("angular_speed", 5.0D).forGetter(Orbital::angularSpeed),
                Codec.DOUBLE.optionalFieldOf("spread", 120.0D).forGetter(Orbital::spread),
                Codec.INT.optionalFieldOf("lag", 6).forGetter(Orbital::lag),
                FxParticles.Burst.CODEC.optionalFieldOf("body").forGetter(Orbital::body),
                FxParticles.Burst.CODEC.optionalFieldOf("trail").forGetter(Orbital::trail),
                Attack.CODEC.optionalFieldOf("attack").forGetter(Orbital::attack)
        ).apply(i, Orbital::new));
    }

    public record Aura(Identifier key, FxNum duration, Stacking stacking, int tickInterval, List<SkillAction> onStart,
                       List<SkillAction> onTick, List<SkillAction> onEnd, Optional<Hurt> hurt, Optional<Hit> hit,
                       List<Orbital> orbitals) {
        public static final com.mojang.serialization.MapCodec<Aura> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Identifier.CODEC.fieldOf("key").forGetter(Aura::key),
                FxNum.CODEC.optionalFieldOf("duration", FxNum.of(200.0D)).forGetter(Aura::duration),
                Stacking.CODEC.optionalFieldOf("stacking", Stacking.REFRESH).forGetter(Aura::stacking),
                Codec.INT.optionalFieldOf("tick_interval", 1).forGetter(Aura::tickInterval),
                SkillAction.CODEC.listOf().optionalFieldOf("on_start", List.of()).forGetter(Aura::onStart),
                SkillAction.CODEC.listOf().optionalFieldOf("on_tick", List.of()).forGetter(Aura::onTick),
                SkillAction.CODEC.listOf().optionalFieldOf("on_end", List.of()).forGetter(Aura::onEnd),
                Hurt.CODEC.optionalFieldOf("hurt").forGetter(Aura::hurt),
                Hit.CODEC.optionalFieldOf("hit").forGetter(Aura::hit),
                Orbital.CODEC.listOf().optionalFieldOf("orbitals", List.of()).forGetter(Aura::orbitals)
        ).apply(i, Aura::new));
        public static final Codec<Aura> CODEC = MAP_CODEC.codec();

        public Aura {
            onStart = onStart == null ? List.of() : List.copyOf(onStart);
            onTick = onTick == null ? List.of() : List.copyOf(onTick);
            onEnd = onEnd == null ? List.of() : List.copyOf(onEnd);
            orbitals = orbitals == null ? List.of() : List.copyOf(orbitals);
        }
    }

    // ── runtime ────────────────────────────────────────────────────────────────────────

    private static final Map<UUID, Map<Identifier, Session>> SESSIONS = new HashMap<>();
    private static boolean inHitHook;

    private static final class OrbGroup {
        final Orbital spec;
        final int count;
        double angle;
        final int[] cooldown;
        final Vec3[] previous;

        OrbGroup(Orbital spec, int count) {
            this.spec = spec;
            this.count = count;
            this.cooldown = new int[count];
            this.previous = new Vec3[count];
            int interval = spec.attack().map(Attack::interval).orElse(20);
            for (int i = 0; i < count; i++) cooldown[i] = i * Math.max(1, interval) / Math.max(1, count);
        }
    }

    private static final class Session {
        Aura spec;
        ServerLevel level;
        UUID owner;
        Identifier skill;
        int age;
        int duration;
        long hitReadyAt;
        final Map<Identifier, Double> vars = new HashMap<>();
        final List<OrbGroup> groups = new ArrayList<>();
        final List<Vec3> history = new ArrayList<>();
    }

    public static boolean isActive(UUID owner, Identifier key) {
        Map<Identifier, Session> m = SESSIONS.get(owner);
        return m != null && m.containsKey(key);
    }

    /** Ends (without running on_end) every aura this skill started on the entity. Called when the skill is removed. */
    public static void endAllForSkill(LivingEntity entity, Identifier skill) {
        Map<Identifier, Session> m = SESSIONS.get(entity.getUUID());
        if (m == null) return;
        for (Session s : List.copyOf(m.values())) {
            if (s.skill.equals(skill)) end(s, false);
        }
    }

    public static void start(SkillActionContext ctx, Aura spec) {
        LivingEntity owner = ctx.caster();
        if (owner == null || owner.level().isClientSide()) return;
        Map<Identifier, Session> m = SESSIONS.computeIfAbsent(owner.getUUID(), id -> new HashMap<>());
        Session existing = m.get(spec.key());
        int duration = (int) Math.clamp(Math.round(spec.duration().resolve(ctx)), 1L, 72000L);
        if (existing != null) {
            switch (spec.stacking()) {
                case IGNORE -> {
                    return;
                }
                case TOGGLE -> {
                    end(existing, true);
                    return;
                }
                case REFRESH -> {
                    existing.age = 0;
                    existing.duration = duration;
                    return;
                }
                case REPLACE -> end(existing, false);
            }
        }
        Session s = new Session();
        s.spec = spec;
        s.level = ctx.level();
        s.owner = owner.getUUID();
        s.skill = ctx.skill();
        s.duration = duration;
        s.vars.putAll(ctx.variables());
        s.vars.put(AGE, 0.0D);
        s.vars.put(REMAINING, (double) duration);
        for (Orbital o : spec.orbitals()) {
            int count = (int) Math.clamp(Math.round(o.count().resolve(ctx)), 0L, 64L);
            if (count > 0) s.groups.add(new OrbGroup(o, count));
        }
        m.put(spec.key(), s);
        if (!spec.onStart().isEmpty()) run(s, owner, null, spec.onStart());
    }

    private static SkillActionContext ctx(Session s, LivingEntity owner, LivingEntity target) {
        Vec3 pos = (target != null ? target : owner).getBoundingBox().getCenter();
        return new SkillActionContext(s.level, owner, s.skill, target, pos, 0.0D, new HashMap<>(s.vars));
    }

    private static void run(Session s, LivingEntity owner, LivingEntity target, List<SkillAction> actions) {
        SkillActionRuntime.execute(ctx(s, owner, target), actions);
    }

    private static void end(Session s, boolean runEnd) {
        Map<Identifier, Session> m = SESSIONS.get(s.owner);
        if (m == null || m.get(s.spec.key()) != s) return;
        m.remove(s.spec.key());
        if (m.isEmpty()) SESSIONS.remove(s.owner);
        if (runEnd && !s.spec.onEnd().isEmpty() && s.level.getEntity(s.owner) instanceof LivingEntity owner && owner.isAlive()) {
            run(s, owner, null, s.spec.onEnd());
        }
    }

    private static void tick(Session s) {
        Entity e = s.level.getEntity(s.owner);
        if (!(e instanceof LivingEntity owner) || owner.isRemoved() || !owner.isAlive()) {
            end(s, false);
            return;
        }
        s.age++;
        s.vars.put(AGE, (double) s.age);
        s.vars.put(REMAINING, (double) Math.max(0, s.duration - s.age));
        s.history.addFirst(owner.getBoundingBox().getCenter());
        if (s.history.size() > 256) s.history.removeLast();
        if (!s.spec.onTick().isEmpty() && s.age % Math.max(1, s.spec.tickInterval()) == 0) {
            run(s, owner, null, s.spec.onTick());
        }
        for (OrbGroup g : s.groups) tickOrbitals(s, owner, g);
        if (s.age >= s.duration) end(s, true);
    }

    // ── orbitals ───────────────────────────────────────────────────────────────────────

    private static Vec3 orbitPos(Session s, LivingEntity owner, OrbGroup g, int idx, double r) {
        Orbital o = g.spec;
        Vec3 base = owner.position().add(0.0D, o.height(), 0.0D);
        double bob = Math.sin(s.age * o.bobSpeed() + idx) * o.bobAmplitude();
        double a = g.angle + Math.PI * 2 * idx / g.count;
        float yaw = owner.getYRot();
        return switch (o.layout()) {
            case RING -> base.add(Math.cos(a) * r, bob, Math.sin(a) * r);
            case WHEEL -> base.add(FxShape.Frame.YAW.toWorld(new Vec3(Math.cos(a) * r, Math.sin(a) * r, 0.0D), yaw, 0.0F)).add(0, bob, 0);
            case FIGURE_EIGHT -> base.add(Math.cos(a) * r, bob, Math.sin(a) * Math.cos(a) * r);
            case TRAIL -> {
                int lag = Math.min(s.history.size() - 1, o.lag() * (idx + 1));
                Vec3 h = s.history.get(Math.max(0, lag));
                yield h.add(0.0D, o.height() - owner.getBbHeight() * 0.5D + bob, 0.0D);
            }
            case BEHIND -> {
                double t = ((idx + 0.5D) / g.count - 0.5D) * Math.toRadians(o.spread()) + Math.sin(s.age * 0.05D + idx) * 0.1D;
                yield base.add(FxShape.Frame.YAW.toWorld(new Vec3(Math.sin(t) * r, bob, -Math.cos(t) * r), yaw, 0.0F));
            }
        };
    }

    private static void tickOrbitals(Session s, LivingEntity owner, OrbGroup g) {
        Orbital o = g.spec;
        RandomSource rng = s.level.getRandom();
        SkillActionContext sv = ctx(s, owner, null);
        double r = Math.clamp(o.radius().resolve(sv), 0.0D, 64.0D);
        g.angle += Math.toRadians(o.angularSpeed());
        for (int i = 0; i < g.count; i++) {
            Vec3 pos = orbitPos(s, owner, g, i, r);
            o.body().ifPresent(b -> FxParticles.emitBurst(s.level, b, pos, owner.getYRot(), owner.getXRot(), sv, s.age, rng, 1.0D));
            Vec3 prev = g.previous[i];
            if (prev != null && o.trail().isPresent()) {
                FxParticles.emitBurst(s.level, o.trail().get(), prev.add(pos).scale(0.5D), owner.getYRot(), owner.getXRot(), sv, s.age, rng, 1.0D);
            }
            g.previous[i] = pos;
            if (o.attack().isPresent()) attack(s, owner, g, i, pos, o.attack().get(), sv, rng);
        }
    }

    private static void attack(Session s, LivingEntity owner, OrbGroup g, int idx, Vec3 pos, Attack a, SkillActionContext sv,
                               RandomSource rng) {
        if (g.cooldown[idx] > 0) {
            g.cooldown[idx]--;
            return;
        }
        double range = Math.clamp(a.range().resolve(sv), 0.0D, 128.0D);
        List<LivingEntity> candidates = s.level.getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(range),
                e -> a.filter().test(owner, e) && e.distanceToSqr(owner) <= range * range);
        if (candidates.isEmpty()) {
            g.cooldown[idx] = 5; // nothing in range: look again shortly instead of every tick
            return;
        }
        for (LivingEntity target : FxTargeting.select(candidates, a.select(), a.targets(), pos, rng, owner)) {
            Vec3 center = target.getBoundingBox().getCenter();
            a.beam().ifPresent(b -> FxParticles.emitLine(s.level, b, pos, center, a.beamPoints(), sv, rng));
            SkillActionContext c = ctx(s, owner, target);
            a.damage().ifPresent(d -> d.apply(c, target, 0.0D, pos, rng));
            if (!a.onHit().isEmpty()) SkillActionRuntime.execute(c, a.onHit());
            a.impact().ifPresent(b -> FxParticles.emitBurst(s.level, b, center, owner.getYRot(), owner.getXRot(), sv, s.age, rng, 1.0D));
            a.sound().ifPresent(id -> {
                SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getValue(id);
                if (sound != null) s.level.playSound(null, center.x, center.y, center.z, sound, SoundSource.PLAYERS, 0.6F, 1.2F);
            });
        }
        g.cooldown[idx] = Math.max(1, a.interval());
    }

    // ── events ─────────────────────────────────────────────────────────────────────────

    @EventBusSubscriber(modid = AscensionCraft.MOD_ID)
    public static final class Events {
        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            if (SESSIONS.isEmpty()) return;
            for (Map<Identifier, Session> m : new ArrayList<>(SESSIONS.values())) {
                for (Session s : new ArrayList<>(m.values())) tick(s);
            }
        }

        /** Absorbs / stores damage taken by an aura owner. */
        @SubscribeEvent
        public static void onHurt(LivingDamageEvent.Pre event) {
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide()) return;
            Map<Identifier, Session> m = SESSIONS.get(victim.getUUID());
            if (m == null) return;
            LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity l ? l : null;
            for (Session s : List.copyOf(m.values())) {
                Hurt h = s.spec.hurt().orElse(null);
                float dmg = event.getNewDamage();
                if (h == null || dmg <= 0.0F) continue;
                double absorbed = dmg * Math.clamp(h.absorb(), 0.0D, 1.0D);
                event.setNewDamage((float) (dmg - absorbed));
                s.vars.put(DAMAGE_TAKEN, (double) dmg);
                if (h.storeVariable().isPresent()) {
                    Identifier var = h.storeVariable().get();
                    double stored = s.vars.getOrDefault(var, 0.0D) + absorbed * h.storeRatio();
                    if (h.maxStored().isPresent()) {
                        stored = Math.min(stored, h.maxStored().get().resolve(ctx(s, victim, attacker)));
                    }
                    s.vars.put(var, stored);
                }
                if (!h.actions().isEmpty()) run(s, victim, attacker, h.actions());
            }
        }

        /** Runs the aura's hit actions when its owner damages something. */
        @SubscribeEvent
        public static void onHit(LivingDamageEvent.Post event) {
            if (inHitHook || event.getEntity().level().isClientSide()) return;
            if (!(event.getSource().getEntity() instanceof LivingEntity owner) || owner == event.getEntity()) return;
            Map<Identifier, Session> m = SESSIONS.get(owner.getUUID());
            if (m == null) return;
            long now = owner.level().getGameTime();
            inHitHook = true;
            try {
                for (Session s : List.copyOf(m.values())) {
                    Hit h = s.spec.hit().orElse(null);
                    if (h == null || now < s.hitReadyAt) continue;
                    s.hitReadyAt = now + h.cooldown();
                    s.vars.put(HIT_DAMAGE, (double) event.getOriginalDamage());
                    run(s, owner, event.getEntity(), h.actions());
                }
            } finally {
                inHitHook = false;
            }
        }

        @SubscribeEvent
        public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            Map<Identifier, Session> m = SESSIONS.get(event.getEntity().getUUID());
            if (m != null) for (Session s : List.copyOf(m.values())) end(s, false);
        }

        @SubscribeEvent
        public static void onServerStopped(ServerStoppedEvent event) {
            SESSIONS.clear();
        }
    }
}
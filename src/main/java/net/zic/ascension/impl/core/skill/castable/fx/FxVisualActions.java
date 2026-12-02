package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.zic.ascension.api.ascension.core.skill.castable.action.ActionSubject;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecHelpers;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.api.ascension.value.HexColorCodec;
import net.zic.ascension.impl.datapack.skill.AscensionSkillActionTypes;
import net.zic.ascension.network.render.ClientboundRenderEffectPacket;
import net.zic.ascension.network.render.RenderEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The actions that drive the UniversalRenderer (render, render_clear) and the particle stream action. Renders are drawn on the
 * client by the single UniversalRenderer class; particle streams are ordinary server-sent particles and live with the Fx
 * actions, not the renderer.
 */
public final class FxVisualActions {
    private FxVisualActions() {
    }

    private static final Codec<RenderEffect.Kind> KIND_CODEC = Codec.STRING.comapFlatMap(s -> {
        try {
            return DataResult.success(RenderEffect.Kind.valueOf(s.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return DataResult.error(() -> "Unknown render kind: " + s);
        }
    }, k -> k.name().toLowerCase(Locale.ROOT));

    // ── shared pieces ──────────────────────────────────────────────────────────────────

    public record Size(FxNum radius, FxNum height, FxNum width) {
        public static final Size DEFAULT = new Size(FxNum.of(3.0D), FxNum.of(2.0D), FxNum.of(0.55D));
        public static final Codec<Size> CODEC = RecordCodecBuilder.create(i -> i.group(
                FxNum.CODEC.optionalFieldOf("radius", FxNum.of(3.0D)).forGetter(Size::radius),
                FxNum.CODEC.optionalFieldOf("height", FxNum.of(2.0D)).forGetter(Size::height),
                FxNum.CODEC.optionalFieldOf("width", FxNum.of(0.55D)).forGetter(Size::width)
        ).apply(i, Size::new));
    }

    public record Style(int color, float alpha, boolean additive, boolean throughWalls, boolean hemisphere) {
        public static final Style DEFAULT = new Style(0xFFFFFF, 0.8F, true, false, false);
        public static final Codec<Style> CODEC = RecordCodecBuilder.create(i -> i.group(
                HexColorCodec.CODEC.optionalFieldOf("color", 0xFFFFFF).forGetter(Style::color),
                Codec.FLOAT.optionalFieldOf("alpha", 0.8F).forGetter(Style::alpha),
                Codec.BOOL.optionalFieldOf("additive", true).forGetter(Style::additive),
                Codec.BOOL.optionalFieldOf("through_walls", false).forGetter(Style::throughWalls),
                Codec.BOOL.optionalFieldOf("hemisphere", false).forGetter(Style::hemisphere)
        ).apply(i, Style::new));
    }

    public record Pulse(float speed, float amplitude) {
        public static final Pulse DEFAULT = new Pulse(1.0F, 0.0F);
        public static final Codec<Pulse> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("speed", 1.0F).forGetter(Pulse::speed),
                Codec.FLOAT.optionalFieldOf("amplitude", 0.0F).forGetter(Pulse::amplitude)
        ).apply(i, Pulse::new));
    }

    public record Flow(float speed, float strength, int bands, int streaks) {
        public static final Flow DEFAULT = new Flow(0.0F, 0.0F, 3, 0);
        public static final Codec<Flow> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("speed", 0.0F).forGetter(Flow::speed),
                Codec.FLOAT.optionalFieldOf("strength", 0.0F).forGetter(Flow::strength),
                Codec.INT.optionalFieldOf("bands", 3).forGetter(Flow::bands),
                Codec.INT.optionalFieldOf("streaks", 0).forGetter(Flow::streaks)
        ).apply(i, Flow::new));
    }

    public record Expand(int period, int count) {
        public static final Expand DEFAULT = new Expand(0, 1);
        public static final Codec<Expand> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("period", 0).forGetter(Expand::period),
                Codec.INT.optionalFieldOf("count", 1).forGetter(Expand::count)
        ).apply(i, Expand::new));
    }

    /** Who sees it, and how often the action actually sends (every `interval` game ticks, for per-tick channels). */
    public record Audience(FxScreen.Targets targets, FxNum radius, int interval) {
        public static final Audience DEFAULT = new Audience(FxScreen.Targets.CASTER, FxNum.of(32.0D), 1);
        public static final Codec<Audience> CODEC = RecordCodecBuilder.create(i -> i.group(
                FxScreen.Targets.CODEC.optionalFieldOf("targets", FxScreen.Targets.CASTER).forGetter(Audience::targets),
                FxNum.CODEC.optionalFieldOf("radius", FxNum.of(32.0D)).forGetter(Audience::radius),
                Codec.INT.optionalFieldOf("interval", 1).forGetter(Audience::interval)
        ).apply(i, Audience::new));

        boolean due(ServerLevel level) {
            return interval <= 1 || level.getGameTime() % interval == 0;
        }

        void send(SkillActionContext ctx, Vec3 position, ClientboundRenderEffectPacket packet) {
            ServerLevel level = ctx.level();
            LivingEntity caster = ctx.caster();
            switch (targets) {
                case CASTER -> {
                    if (caster instanceof ServerPlayer p) PacketDistributor.sendToPlayer(p, packet);
                }
                case TARGET -> {
                    if (ctx.target() instanceof ServerPlayer p) PacketDistributor.sendToPlayer(p, packet);
                }
                case TRACKING -> {
                    if (caster != null) PacketDistributor.sendToPlayersTrackingEntityAndSelf(caster, packet);
                }
                case RADIUS -> {
                    double r = Math.clamp(radius.resolve(ctx), 0.0D, 256.0D);
                    for (ServerPlayer p : level.players()) {
                        if (position != null && p.position().distanceToSqr(position) <= r * r) PacketDistributor.sendToPlayer(p, packet);
                    }
                }
            }
        }
    }

    // ── render ─────────────────────────────────────────────────────────────────────────

    /**
     * Starts (or, with the same key, refreshes) a visual drawn by the UniversalRenderer. Positions are at the subject's feet.
     */
    public record Render(Optional<Identifier> key, RenderEffect.Kind kind, ActionSubject subject, boolean follow, Vec3 offset,
                         FxNum duration, int fadeIn, int fadeOut, Size size, Style style, Pulse pulse, Flow flow, Expand expand,
                         FxNum waveSpeed, Audience audience) implements SkillAction {
        public static final MapCodec<Render> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Identifier.CODEC.optionalFieldOf("key").forGetter(Render::key),
                KIND_CODEC.optionalFieldOf("kind", RenderEffect.Kind.RING).forGetter(Render::kind),
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.CASTER).forGetter(Render::subject),
                Codec.BOOL.optionalFieldOf("follow", true).forGetter(Render::follow),
                CodecHelpers.VEC3.optionalFieldOf("offset", Vec3.ZERO).forGetter(Render::offset),
                FxNum.CODEC.optionalFieldOf("duration", FxNum.of(40.0D)).forGetter(Render::duration),
                Codec.INT.optionalFieldOf("fade_in", 4).forGetter(Render::fadeIn),
                Codec.INT.optionalFieldOf("fade_out", 8).forGetter(Render::fadeOut),
                Size.CODEC.optionalFieldOf("size", Size.DEFAULT).forGetter(Render::size),
                Style.CODEC.optionalFieldOf("style", Style.DEFAULT).forGetter(Render::style),
                Pulse.CODEC.optionalFieldOf("pulse", Pulse.DEFAULT).forGetter(Render::pulse),
                Flow.CODEC.optionalFieldOf("flow", Flow.DEFAULT).forGetter(Render::flow),
                Expand.CODEC.optionalFieldOf("expand", Expand.DEFAULT).forGetter(Render::expand),
                FxNum.CODEC.optionalFieldOf("wave_speed", FxNum.of(12.0D)).forGetter(Render::waveSpeed),
                Audience.CODEC.optionalFieldOf("audience", Audience.DEFAULT).forGetter(Render::audience)
        ).apply(i, Render::new));

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.RENDER.get();
        }

        @Override
        public void apply(SkillActionContext ctx) {
            if (!audience.due(ctx.level())) return;
            LivingEntity entity = ctx.entity(subject);
            Vec3 position = entity != null ? entity.position() : ctx.position();
            if (position == null) return;
            RenderEffect fx = new RenderEffect(
                    key.orElseGet(RenderEffect::unique), kind,
                    follow && entity != null ? entity.getId() : -1, position, offset,
                    Math.clamp((int) Math.round(duration.resolve(ctx)), 1, 72000), Math.max(0, fadeIn), Math.max(0, fadeOut),
                    style.color(), style.alpha(),
                    (float) Math.clamp(size.radius().resolve(ctx), 0.0D, 128.0D), (float) Math.clamp(size.height().resolve(ctx), 0.0D, 128.0D),
                    (float) Math.clamp(size.width().resolve(ctx), 0.0D, 128.0D),
                    pulse.speed(), pulse.amplitude(), flow.speed(), flow.strength(), flow.bands(), flow.streaks(),
                    expand.period(), expand.count(), (float) Math.clamp(waveSpeed.resolve(ctx), 0.1D, 512.0D),
                    style.throughWalls(), style.additive(), style.hemisphere(), null, null, null, false);
            audience.send(ctx, position, ClientboundRenderEffectPacket.of(fx));
        }
    }

    /** Removes a render effect by key (end an aura's visuals, stop a looping effect). */
    public record RenderClear(Identifier key, ActionSubject subject, Audience audience) implements SkillAction {
        public static final MapCodec<RenderClear> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Identifier.CODEC.fieldOf("key").forGetter(RenderClear::key),
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.CASTER).forGetter(RenderClear::subject),
                Audience.CODEC.optionalFieldOf("audience", Audience.DEFAULT).forGetter(RenderClear::audience)
        ).apply(i, RenderClear::new));

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.RENDER_CLEAR.get();
        }

        @Override
        public void apply(SkillActionContext ctx) {
            LivingEntity entity = ctx.entity(subject);
            Vec3 position = entity != null ? entity.position() : ctx.position();
            audience.send(ctx, position, ClientboundRenderEffectPacket.clearing(key));
        }
    }

    // ── particle_stream ────────────────────────────────────────────────────────────────

    public enum StreamFlow implements FxEnum {
        /** particles flow from each entity in the area to the subject (draining, absorbing) */
        TO_SUBJECT,
        /** particles flow from the subject out to each entity in the area (shooting, marking) */
        FROM_SUBJECT;
        public static final Codec<StreamFlow> CODEC = FxEnum.codec(StreamFlow.class);
    }

    /**
     * Streams of particles between the subject and every entity in an area: one line of particles per entity, flowing toward
     * the subject (a drain) or away from it. {@code on_target} also draws a shape of particles on each entity. Use the
     * emitter's {@code toward_center} (aim at the destination) or {@code tangent} (along the line) motion to make them move.
     */
    public record ParticleStream(ActionSubject subject, FxTargeting.Area area, FxTargeting.TargetFilter filter,
                                 FxTargeting.Selection select, int maxTargets, StreamFlow flow, int points, double jitter,
                                 double fromHeight, double toHeight, FxParticles.Emitter emitter,
                                 Optional<FxParticles.Burst> onTarget) implements SkillAction {
        public static final MapCodec<ParticleStream> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.ORIGIN).forGetter(ParticleStream::subject),
                FxTargeting.Area.CODEC.optionalFieldOf("area", FxTargeting.Area.DEFAULT).forGetter(ParticleStream::area),
                FxTargeting.TargetFilter.CODEC.optionalFieldOf("filter", FxTargeting.TargetFilter.DEFAULT).forGetter(ParticleStream::filter),
                FxTargeting.Selection.CODEC.optionalFieldOf("select", FxTargeting.Selection.ALL).forGetter(ParticleStream::select),
                Codec.INT.optionalFieldOf("max_targets", 0).forGetter(ParticleStream::maxTargets),
                StreamFlow.CODEC.optionalFieldOf("flow", StreamFlow.TO_SUBJECT).forGetter(ParticleStream::flow),
                Codec.INT.optionalFieldOf("points", 5).forGetter(ParticleStream::points),
                Codec.DOUBLE.optionalFieldOf("jitter", 0.15D).forGetter(ParticleStream::jitter),
                Codec.DOUBLE.optionalFieldOf("from_height", 0.5D).forGetter(ParticleStream::fromHeight),
                Codec.DOUBLE.optionalFieldOf("to_height", 0.75D).forGetter(ParticleStream::toHeight),
                FxParticles.Emitter.CODEC.optionalFieldOf("emitter", FxParticles.Emitter.DEFAULT).forGetter(ParticleStream::emitter),
                FxParticles.Burst.CODEC.optionalFieldOf("on_target").forGetter(ParticleStream::onTarget)
        ).apply(i, ParticleStream::new));

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.PARTICLE_STREAM.get();
        }

        /** from_height is the fraction of a TARGET's height the stream leaves/arrives at; to_height the same for the SUBJECT. */
        @Override
        public void apply(SkillActionContext ctx) {
            LivingEntity caster = ctx.caster();
            LivingEntity subjectEntity = ctx.entity(subject) != null ? ctx.entity(subject) : caster;
            if (caster == null || subjectEntity == null) return;
            ServerLevel level = ctx.level();
            RandomSource rng = level.getRandom();
            Vec3 anchor = subjectEntity.getBoundingBox().getCenter();
            FxTargeting.Resolved resolved = area.resolve(ctx);
            float yaw = subjectEntity.getYRot(), pitch = subjectEntity.getXRot();
            Vec3 origin = anchor.add(area.frame().toWorld(area.offset(), yaw, pitch));
            List<LivingEntity> targets = FxTargeting.select(
                    FxTargeting.entitiesIn(resolved, level, caster, anchor, yaw, pitch, filter), select, maxTargets, origin, rng, caster);
            Vec3 subjectPoint = subjectEntity.position().add(0.0D, subjectEntity.getBbHeight() * toHeight, 0.0D);

            for (LivingEntity target : targets) {
                Vec3 targetPoint = target.position().add(0.0D, target.getBbHeight() * fromHeight, 0.0D);
                Vec3 src = this.flow == StreamFlow.TO_SUBJECT ? targetPoint : subjectPoint;
                Vec3 dst = this.flow == StreamFlow.TO_SUBJECT ? subjectPoint : targetPoint;
                Vec3 span = dst.subtract(src);
                if (span.length() < 0.5D) continue;
                Vec3 dir = span.normalize();
                List<FxShape.Point> pts = new ArrayList<>();
                int n = Math.clamp(points, 1, 64);
                for (int k = 1; k <= n; k++) {
                    double t = k / (double) (n + 1);
                    Vec3 rel = src.subtract(dst).add(span.scale(t)).add(
                            (rng.nextDouble() - 0.5D) * 2.0D * jitter, (rng.nextDouble() - 0.5D) * jitter, (rng.nextDouble() - 0.5D) * 2.0D * jitter);
                    pts.add(new FxShape.Point(rel, dir, dir));
                }
                // anchored on the destination, so the toward_center motion aims every particle at it
                FxParticles.emit(level, emitter, pts, 0, pts.size(), dst, ctx, rng);
                onTarget.ifPresent(b -> FxParticles.emitBurst(level, b, target.getBoundingBox().getCenter(), target.getYRot(), target.getXRot(),
                        ctx, level.getGameTime(), rng, 1.0D));
            }
        }
    }
}
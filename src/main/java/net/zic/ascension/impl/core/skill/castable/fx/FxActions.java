package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.zic.ascension.mixins.accessor.ServerGamePacketListenerImplAccessor;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.skill.castable.action.ActionSubject;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.core.targeting.TargetingDefinition;
import net.zic.ascension.api.ascension.datapack.CodecHelpers;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.api.ascension.value.HexColorCodec;
import net.zic.ascension.impl.core.skill.castable.ActiveSkillAdvanced;
import net.zic.ascension.impl.core.skill.castable.BlockHighlights;
import net.zic.ascension.impl.core.skill.castable.SkillActionRuntime;
import net.zic.ascension.impl.core.skill.castable.TremorSenseScanner;
import net.zic.ascension.impl.datapack.skill.AscensionSkillActionTypes;
import net.zic.ascension.network.render.ClientboundRenderEffectPacket;
import net.zic.ascension.network.render.RenderEffect;

/**
 * Every data-driven Fx skill action in one place: particle_shape, particle_stream, area_effect, block_break, aura, slash_wave,
 * screen_fx, render, render_clear and tremor_sense.
 */
public final class FxActions {
    private FxActions() {
    }



    public static final Identifier AREA_FRACTION = AscensionCraft.prefix("area/fraction");
    public static final Identifier AREA_TARGETS = AscensionCraft.prefix("area/targets");

    private static Vec3 anchorOf(SkillActionContext ctx, ActionSubject subject) {
        LivingEntity e = ctx.entity(subject);
        return e != null ? e.getBoundingBox().getCenter() : ctx.position();
    }

    //particle shape
    public record ParticleShape(ActionSubject subject, FxParticles.Shape shape, FxParticles.Emitter emitter, FxParticles.Anim anim) implements SkillAction {
        public static final MapCodec<ParticleShape> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.ORIGIN).forGetter(ParticleShape::subject),
                FxParticles.Shape.CODEC.optionalFieldOf("shape", FxParticles.Shape.POINT).forGetter(ParticleShape::shape),
                FxParticles.Emitter.CODEC.optionalFieldOf("emitter", FxParticles.Emitter.DEFAULT).forGetter(ParticleShape::emitter),
                FxParticles.Anim.CODEC.optionalFieldOf("anim", FxParticles.Anim.INSTANT).forGetter(ParticleShape::anim)
        ).apply(i, ParticleShape::new));

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.PARTICLE_SHAPE.get();
        }

        @Override
        public void apply(SkillActionContext context) {
            Vec3 anchor = anchorOf(context, subject);
            if (anchor == null) return;
            FxParticles.spawn(context, context.entity(subject), anchor, new FxParticles.Burst(shape, emitter), anim);
        }
    }

    //area effect
    public record AreaEffect(ActionSubject subject, FxCombat.Area area, FxCombat.TargetFilter filter,
                             FxCombat.Selection select, int maxTargets, Optional<FxCombat.Damage> damage, List<SkillAction> onHit,
                             Optional<FxParticles.Burst> hitBurst, List<SkillAction> onComplete) implements SkillAction {
        public static final MapCodec<AreaEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.ORIGIN).forGetter(AreaEffect::subject),
                FxCombat.Area.CODEC.optionalFieldOf("area", FxCombat.Area.DEFAULT).forGetter(AreaEffect::area),
                FxCombat.TargetFilter.CODEC.optionalFieldOf("filter", FxCombat.TargetFilter.DEFAULT).forGetter(AreaEffect::filter),
                FxCombat.Selection.CODEC.optionalFieldOf("select", FxCombat.Selection.ALL).forGetter(AreaEffect::select),
                Codec.INT.optionalFieldOf("max_targets", 0).forGetter(AreaEffect::maxTargets),
                FxCombat.Damage.CODEC.optionalFieldOf("damage").forGetter(AreaEffect::damage),
                SkillAction.CODEC.listOf().optionalFieldOf("on_hit", List.of()).forGetter(AreaEffect::onHit),
                FxParticles.Burst.CODEC.optionalFieldOf("hit_burst").forGetter(AreaEffect::hitBurst),
                SkillAction.CODEC.listOf().optionalFieldOf("on_complete", List.of()).forGetter(AreaEffect::onComplete)
        ).apply(i, AreaEffect::new));

        public AreaEffect {
            onHit = onHit == null ? List.of() : List.copyOf(onHit);
            onComplete = onComplete == null ? List.of() : List.copyOf(onComplete);
        }

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.AREA_EFFECT.get();
        }

        @Override
        public void apply(SkillActionContext context) {
            LivingEntity caster = context.caster();
            LivingEntity subjectEntity = context.entity(subject);
            LivingEntity facing = subjectEntity != null ? subjectEntity : caster;
            Vec3 anchor = anchorOf(context, subject);
            if (caster == null || anchor == null) return;
            var sv = context;
            FxCombat.Resolved resolved = area.resolve(sv);
            float yaw = facing.getYRot(), pitch = facing.getXRot();
            Vec3 origin = anchor.add(area.frame().toWorld(area.offset(), yaw, pitch));
            var rng = context.level().getRandom();
            List<LivingEntity> targets = FxCombat.select(
                    FxCombat.entitiesIn(resolved, context.level(), caster, anchor, yaw, pitch, filter), select, maxTargets, origin, rng, caster);
            for (LivingEntity target : targets) {
                Vec3 center = target.getBoundingBox().getCenter();
                double fraction = Math.min(1.0D, area.frame().toLocal(center.subtract(origin), yaw, pitch).length() / resolved.reach());
                Map<Identifier, Double> vars = new HashMap<>(context.variables());
                vars.put(AREA_FRACTION, fraction);
                vars.put(AREA_TARGETS, (double) targets.size());
                SkillActionContext t = context.retarget(target, center).withVariables(vars);
                damage.ifPresent(d -> d.apply(t, target, fraction, origin, rng));
                if (!onHit.isEmpty()) SkillActionRuntime.execute(t, onHit);
                hitBurst.ifPresent(b -> FxParticles.emitBurst(context.level(), b, center, yaw, pitch, sv, context.level().getGameTime(), rng, 1.0D));
            }

            if (!onComplete.isEmpty() && !targets.isEmpty()) {
                Map<Identifier, Double> vars = new HashMap<>(context.variables());
                vars.put(AREA_TARGETS, (double) targets.size());
                SkillActionRuntime.execute(context.withVariables(vars), onComplete);
            }
        }
    }

    //block break
    public record BlockBreak(ActionSubject subject, FxBlocks.Spec spec) implements SkillAction {
        public static final MapCodec<BlockBreak> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.ORIGIN).forGetter(BlockBreak::subject),
                FxBlocks.Spec.MAP_CODEC.forGetter(BlockBreak::spec)
        ).apply(i, BlockBreak::new));

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.BLOCK_BREAK.get();
        }

        @Override
        public void apply(SkillActionContext context) {
            LivingEntity facing = context.entity(subject) != null ? context.entity(subject) : context.caster();
            Vec3 anchor = anchorOf(context, subject);
            if (facing == null || anchor == null) return;
            FxBlocks.start(context.level(), context.caster(), anchor, facing.getYRot(), facing.getXRot(), context, spec);
        }
    }

    //aura
    public record Aura(FxAura.Aura aura) implements SkillAction {
        public static final MapCodec<Aura> CODEC = FxAura.Aura.MAP_CODEC.xmap(Aura::new, Aura::aura);

        @Override
        public ActionSubject subject() {
            return ActionSubject.CASTER;
        }

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.AURA.get();
        }

        @Override
        public void apply(SkillActionContext context) {
            FxAura.start(context, aura);
        }
    }

    //screen fx
    public enum Targets implements FxEnum {
        CASTER, TARGET, TRACKING, RADIUS;
        public static final Codec<Targets> CODEC = FxEnum.codec(Targets.class);
    }

    public record ScreenFx(ActionSubject subject, Targets targets, FxNum radius, int duration, int fadeIn, int fadeOut, Optional<Integer> tint,
                           float vignette, float shake, float shakeSpeed, float fovDelta, Optional<Identifier> postEffect,
                           FxNum intensity) implements SkillAction {
        public static final MapCodec<ScreenFx> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.CASTER).forGetter(ScreenFx::subject),
                Targets.CODEC.optionalFieldOf("targets", Targets.CASTER).forGetter(ScreenFx::targets),
                FxNum.CODEC.optionalFieldOf("radius", FxNum.of(32.0D)).forGetter(ScreenFx::radius),
                Codec.INT.optionalFieldOf("duration", 20).forGetter(ScreenFx::duration),
                Codec.INT.optionalFieldOf("fade_in", 2).forGetter(ScreenFx::fadeIn),
                Codec.INT.optionalFieldOf("fade_out", 10).forGetter(ScreenFx::fadeOut),
                HexColorCodec.CODEC.optionalFieldOf("tint").forGetter(ScreenFx::tint),
                Codec.FLOAT.optionalFieldOf("vignette", 0.0F).forGetter(ScreenFx::vignette),
                Codec.FLOAT.optionalFieldOf("shake", 0.0F).forGetter(ScreenFx::shake),
                Codec.FLOAT.optionalFieldOf("shake_speed", 1.0F).forGetter(ScreenFx::shakeSpeed),
                Codec.FLOAT.optionalFieldOf("fov_delta", 0.0F).forGetter(ScreenFx::fovDelta),
                Identifier.CODEC.optionalFieldOf("post_effect").forGetter(ScreenFx::postEffect),
                FxNum.CODEC.optionalFieldOf("intensity", FxNum.of(1.0D)).forGetter(ScreenFx::intensity)
        ).apply(i, ScreenFx::new));

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.SCREEN_FX.get();
        }

        @Override
        public void apply(SkillActionContext context) {
            RenderEffect fx = RenderEffect.screen(RenderEffect.unique(), Math.max(1, duration), Math.max(0, fadeIn), Math.max(0, fadeOut),
                    tint.orElse(0), vignette, shake, shakeSpeed, fovDelta, postEffect.map(Identifier::toString).orElse(""),
                    (float) intensity.resolve(context));
            new Audience(targets, radius, 1).send(context, anchorOf(context, subject), ClientboundRenderEffectPacket.of(fx));
        }
    }

    //tremor sense
    public record TremorSense(FxNum radius, FxNum speed, FxNum duration, int color, boolean wave, int maxBlocks) implements SkillAction {
        public static final MapCodec<TremorSense> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                FxNum.CODEC.optionalFieldOf("radius", FxNum.of(16.0D)).forGetter(TremorSense::radius),
                FxNum.CODEC.optionalFieldOf("speed", FxNum.of(12.0D)).forGetter(TremorSense::speed),
                FxNum.CODEC.optionalFieldOf("duration", FxNum.of(100.0D)).forGetter(TremorSense::duration),
                HexColorCodec.CODEC.optionalFieldOf("color", 0x8B5A2B).forGetter(TremorSense::color),
                Codec.BOOL.optionalFieldOf("wave", true).forGetter(TremorSense::wave),
                Codec.INT.optionalFieldOf("max_blocks", 1500).forGetter(TremorSense::maxBlocks)
        ).apply(i, TremorSense::new));

        @Override
        public ActionSubject subject() {
            return ActionSubject.CASTER;
        }

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.TREMOR_SENSE.get();
        }

        @Override
        public void apply(SkillActionContext context) {
            if (!(context.caster() instanceof ServerPlayer player)) return;
            if (!(CoreRegistries.safeAccess(CoreRegistries.SKILL_REGISTRY, context.skill(), player.level().registryAccess())
                    instanceof ActiveSkillAdvanced skill)) {
                return;
            }
            double r = Math.clamp(radius.resolve(context), 1.0D, 64.0D);
            double sp = Math.clamp(speed.resolve(context), 0.1D, 512.0D);
            int ticks = Math.clamp((int) Math.round(duration.resolve(context)), 1, 12000);
            double progression = context.variables().getOrDefault(TargetingDefinition.Context.EFFECTIVE_PROGRESSION, 0.0D);

            Vec3 center = player.position();
            List<TremorSenseScanner.Hit> hits = TremorSenseScanner.scan(context.level(), center, r,
                    skill.blockList().matcher(progression), Math.clamp(maxBlocks, 1, 4096));

            long[] positions = new long[hits.size()];
            int[] colors = new int[hits.size()];
            for (int k = 0; k < hits.size(); k++) {
                positions[k] = hits.get(k).pos().asLong();
                colors[k] = hits.get(k).color();
            }
            List<RenderEffect> effects = new ArrayList<>();
            if (wave) {
                effects.add(RenderEffect.wave(RenderEffect.unique(), center, (float) r, (float) sp, ticks, color));
            }
            effects.add(RenderEffect.blockOutlines(RenderEffect.unique(), center, (float) r, (float) sp, ticks, 30, positions, colors));
            ClientboundRenderEffectPacket.sendToPlayer(player, new ClientboundRenderEffectPacket(effects, List.of()));
            if (hits.isEmpty()) {
                player.sendOverlayMessage(Component.translatable("ascension.skill.tremor_sense.nothing"));
            }
        }
    }



    private static final Codec<RenderEffect.Kind> KIND_CODEC = Codec.STRING.comapFlatMap(s -> {
        try {
            return DataResult.success(RenderEffect.Kind.valueOf(s.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return DataResult.error(() -> "Unknown render kind: " + s);
        }
    }, k -> k.name().toLowerCase(Locale.ROOT));

    //shared pieces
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

    public record Audience(Targets targets, FxNum radius, int interval) {
        public static final Audience DEFAULT = new Audience(Targets.CASTER, FxNum.of(32.0D), 1);
        public static final Codec<Audience> CODEC = RecordCodecBuilder.create(i -> i.group(
                Targets.CODEC.optionalFieldOf("targets", Targets.CASTER).forGetter(Audience::targets),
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

    //render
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
                    style.throughWalls(), style.additive(), style.hemisphere(), null, null, null, false, Vec3.ZERO, 0.0F, 0.0F, 0.0F, 0.0F, "", 0);
            audience.send(ctx, position, ClientboundRenderEffectPacket.of(fx));
        }
    }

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

    //particle stream
    public enum StreamFlow implements FxEnum {
        TO_SUBJECT,
        FROM_SUBJECT;
        public static final Codec<StreamFlow> CODEC = FxEnum.codec(StreamFlow.class);
    }

    public record ParticleStream(ActionSubject subject, FxCombat.Area area, FxCombat.TargetFilter filter,
                                 FxCombat.Selection select, int maxTargets, StreamFlow flow, int points, double jitter,
                                 double fromHeight, double toHeight, FxParticles.Emitter emitter,
                                 Optional<FxParticles.Burst> onTarget) implements SkillAction {
        public static final MapCodec<ParticleStream> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.ORIGIN).forGetter(ParticleStream::subject),
                FxCombat.Area.CODEC.optionalFieldOf("area", FxCombat.Area.DEFAULT).forGetter(ParticleStream::area),
                FxCombat.TargetFilter.CODEC.optionalFieldOf("filter", FxCombat.TargetFilter.DEFAULT).forGetter(ParticleStream::filter),
                FxCombat.Selection.CODEC.optionalFieldOf("select", FxCombat.Selection.ALL).forGetter(ParticleStream::select),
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

        @Override
        public void apply(SkillActionContext ctx) {
            LivingEntity caster = ctx.caster();
            LivingEntity subjectEntity = ctx.entity(subject) != null ? ctx.entity(subject) : caster;
            if (caster == null || subjectEntity == null) return;
            ServerLevel level = ctx.level();
            RandomSource rng = level.getRandom();
            Vec3 anchor = subjectEntity.getBoundingBox().getCenter();
            FxCombat.Resolved resolved = area.resolve(ctx);
            float yaw = subjectEntity.getYRot(), pitch = subjectEntity.getXRot();
            Vec3 origin = anchor.add(area.frame().toWorld(area.offset(), yaw, pitch));
            List<LivingEntity> targets = FxCombat.select(
                    FxCombat.entitiesIn(resolved, level, caster, anchor, yaw, pitch, filter), select, maxTargets, origin, rng, caster);
            Vec3 subjectPoint = subjectEntity.position().add(0.0D, subjectEntity.getBbHeight() * toHeight, 0.0D);

            for (LivingEntity target : targets) {
                Vec3 targetPoint = target.position().add(0.0D, target.getBbHeight() * fromHeight, 0.0D);
                Vec3 src = this.flow == StreamFlow.TO_SUBJECT ? targetPoint : subjectPoint;
                Vec3 dst = this.flow == StreamFlow.TO_SUBJECT ? subjectPoint : targetPoint;
                Vec3 span = dst.subtract(src);
                if (span.length() < 0.5D) continue;
                Vec3 dir = span.normalize();
                List<FxParticles.Shape.Point> pts = new ArrayList<>();
                int n = Math.clamp(points, 1, 64);
                for (int k = 1; k <= n; k++) {
                    double t = k / (double) (n + 1);
                    Vec3 rel = src.subtract(dst).add(span.scale(t)).add(
                            (rng.nextDouble() - 0.5D) * 2.0D * jitter, (rng.nextDouble() - 0.5D) * jitter, (rng.nextDouble() - 0.5D) * 2.0D * jitter);
                    pts.add(new FxParticles.Shape.Point(rel, dir, dir));
                }
                FxParticles.emit(level, emitter, pts, 0, pts.size(), dst, ctx, rng);
                onTarget.ifPresent(b -> FxParticles.emitBurst(level, b, target.getBoundingBox().getCenter(), target.getYRot(), target.getXRot(),
                        ctx, level.getGameTime(), rng, 1.0D));
            }
        }
    }

    public record Blade(int innerColor, int outerColor, boolean additive, float alpha, FxNum length, float bulge, float thickness) {
        public static final Codec<Blade> CODEC = RecordCodecBuilder.create(i -> i.group(
                HexColorCodec.CODEC.optionalFieldOf("inner_color").forGetter(blade -> Optional.of(blade.innerColor())),
                HexColorCodec.CODEC.optionalFieldOf("color").forGetter(blade -> Optional.<Integer>empty()), // old name of inner_color
                HexColorCodec.CODEC.optionalFieldOf("outer_color").forGetter(blade -> blade.outerColor() == 0 ? Optional.<Integer>empty() : Optional.of(blade.outerColor())),
                Codec.BOOL.optionalFieldOf("additive", true).forGetter(Blade::additive),
                Codec.FLOAT.optionalFieldOf("alpha", 0.9F).forGetter(Blade::alpha),
                FxNum.CODEC.optionalFieldOf("length", FxNum.of(8.0D)).forGetter(Blade::length),
                Codec.FLOAT.optionalFieldOf("bulge", 0.14F).forGetter(Blade::bulge),
                Codec.FLOAT.optionalFieldOf("thickness", 0.4F).forGetter(Blade::thickness)
        ).apply(i, (inner, legacy, outer, additive, alpha, length, bulge, thickness) ->
                new Blade(inner.or(() -> legacy).orElse(0xD6F1FF), outer.orElse(0), additive, alpha, length, bulge, thickness)));
    }

    public record SlashWave(ActionSubject subject, FxNum speed, FxNum range, FxNum width, FxNum height, FxNum depth, double taper,
                            double tilt, Optional<FxCombat.Damage> damage, FxCombat.TargetFilter filter, List<SkillAction> onHit,
                            FxBlocks.Filter blockFilter, FxBlocks.Result blockResult, boolean respectProtection,
                            Optional<Blade> blade, Optional<FxParticles.Burst> trail)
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
                FxCombat.Damage.CODEC.optionalFieldOf("damage").forGetter(SlashWave::damage),
                FxCombat.TargetFilter.CODEC.optionalFieldOf("filter", FxCombat.TargetFilter.DEFAULT).forGetter(SlashWave::filter),
                SkillAction.CODEC.listOf().optionalFieldOf("on_hit", List.of()).forGetter(SlashWave::onHit),
                FxBlocks.Filter.CODEC.optionalFieldOf("block_filter", FxBlocks.Filter.DEFAULT).forGetter(SlashWave::blockFilter),
                FxBlocks.Result.CODEC.optionalFieldOf("block_result", FxBlocks.Result.DEFAULT).forGetter(SlashWave::blockResult),
                Codec.BOOL.optionalFieldOf("respect_protection", true).forGetter(SlashWave::respectProtection),
                Blade.CODEC.optionalFieldOf("blade").forGetter(SlashWave::blade),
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

            Vec3 dir = facing.getLookAngle();
            if (dir.lengthSqr() < 1.0E-6D) dir = new Vec3(0, 0, 1);
            dir = dir.normalize();

            Vec3 right0 = Math.abs(dir.y) > 0.999D ? new Vec3(1, 0, 0) : new Vec3(-dir.z, 0.0D, dir.x).normalize();
            Vec3 up0 = right0.cross(dir).normalize();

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

            blade.ifPresent(b -> {
                float length = (float) Math.clamp(b.length().resolve(context), 0.5D, 120.0D);
                Vec3 shift = w.up.scale((w.height - w.depth) / 2.0D);
                RenderEffect fx = RenderEffect.slash(RenderEffect.unique(), w.pos, w.dir, shift, (float) w.roll, (float) (w.speed * 20.0D),
                        (int) Math.ceil(w.range / w.speed) + 2, length, length * b.bulge(), b.thickness(), b.innerColor(), b.outerColor(), b.additive(), b.alpha());
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(caster, ClientboundRenderEffectPacket.of(fx));
            });
        }
    }

    private static Vec3 rotateAbout(Vec3 v, Vec3 axis, double angle) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        return v.scale(cos).add(axis.cross(v).scale(sin)).add(axis.scale(axis.dot(v) * (1.0D - cos)));
    }

    //runtime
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

        carve(w, owner, step, rng);
        damage(w, owner, step, rng);
        visuals(w, rng);
    }

    private static void visuals(Wave w, RandomSource rng) {
        w.spec.trail().ifPresent(b -> drawRolled(w, b, w.pos.subtract(w.dir.scale(1.5D)).subtract(w.up.scale(w.depth)), rng));
    }

    private static void drawRolled(Wave w, FxParticles.Burst burst, Vec3 anchor, RandomSource rng) {
        List<FxParticles.Shape.Point> points = burst.shape().generate(w.ctx, w.yaw, w.pitch, w.age, rng, 1.0D);
        List<FxParticles.Shape.Point> rolled = new ArrayList<>(points.size());
        for (FxParticles.Shape.Point p : points) {
            rolled.add(new FxParticles.Shape.Point(rotateAbout(p.pos(), w.dir, w.roll), rotateAbout(p.normal(), w.dir, w.roll),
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
                    FxBlocks.breakOne(w.level, pos, owner, w.pos, w.spec.blockFilter(), w.spec.blockResult(), w.spec.respectProtection(), rng);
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
    public static final class SlashEvents {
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

    //Blink chain
    public record BlinkChain(FxNum rise, FxNum riseSpeed, FxNum distance, FxNum teleports, int pause, int descendTicks, FxNum markerHeight,
                             int safeLandingTicks, List<FxParticles.Burst> marker, List<FxParticles.Burst> markerLand,
                             List<SkillAction> onLaunch, List<SkillAction> onTop, List<SkillAction> onTeleport, List<SkillAction> onArrive,
                             List<SkillAction> onEnd) implements SkillAction {
        public static final MapCodec<BlinkChain> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                FxNum.CODEC.optionalFieldOf("rise", FxNum.of(20.0D)).forGetter(BlinkChain::rise),
                FxNum.CODEC.optionalFieldOf("rise_speed", FxNum.of(2.0D)).forGetter(BlinkChain::riseSpeed),
                FxNum.CODEC.optionalFieldOf("distance", FxNum.of(10.0D)).forGetter(BlinkChain::distance),
                FxNum.CODEC.optionalFieldOf("teleports", FxNum.of(3.0D)).forGetter(BlinkChain::teleports),
                Codec.INT.optionalFieldOf("pause", 12).forGetter(BlinkChain::pause),
                Codec.INT.optionalFieldOf("descend_ticks", 30).forGetter(BlinkChain::descendTicks),
                FxNum.CODEC.optionalFieldOf("marker_height", FxNum.of(10.0D)).forGetter(BlinkChain::markerHeight),
                Codec.INT.optionalFieldOf("safe_landing_ticks", 200).forGetter(BlinkChain::safeLandingTicks),
                FxParticles.Burst.CODEC.listOf().optionalFieldOf("marker", List.of()).forGetter(BlinkChain::marker),
                FxParticles.Burst.CODEC.listOf().optionalFieldOf("marker_land", List.of()).forGetter(BlinkChain::markerLand),
                SkillAction.CODEC.listOf().optionalFieldOf("on_launch", List.of()).forGetter(BlinkChain::onLaunch),
                SkillAction.CODEC.listOf().optionalFieldOf("on_top", List.of()).forGetter(BlinkChain::onTop),
                SkillAction.CODEC.listOf().optionalFieldOf("on_teleport", List.of()).forGetter(BlinkChain::onTeleport),
                SkillAction.CODEC.listOf().optionalFieldOf("on_arrive", List.of()).forGetter(BlinkChain::onArrive),
                SkillAction.CODEC.listOf().optionalFieldOf("on_end", List.of()).forGetter(BlinkChain::onEnd)
        ).apply(i, BlinkChain::new));

        public BlinkChain {
            marker = marker == null ? List.of() : List.copyOf(marker);
            markerLand = markerLand == null ? List.of() : List.copyOf(markerLand);
            onLaunch = onLaunch == null ? List.of() : List.copyOf(onLaunch);
            onTop = onTop == null ? List.of() : List.copyOf(onTop);
            onTeleport = onTeleport == null ? List.of() : List.copyOf(onTeleport);
            onArrive = onArrive == null ? List.of() : List.copyOf(onArrive);
            onEnd = onEnd == null ? List.of() : List.copyOf(onEnd);
        }

        @Override
        public ActionSubject subject() {
            return ActionSubject.CASTER;
        }

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.BLINK_CHAIN.get();
        }

        @Override
        public void apply(SkillActionContext context) {
            if (!(context.caster() instanceof ServerPlayer player)) return;
            long now = context.level().getGameTime();
            Blink existing = BLINKS.get(player.getUUID());
            if (existing != null) {
                existing.lastBeat = now;
                return;
            }
            Blink b = new Blink();
            b.level = context.level();
            b.owner = player.getUUID();
            b.skill = context.skill();
            b.spec = this;
            b.vars.putAll(context.variables());
            b.hoverY = Math.min(player.getY() + Math.clamp(rise.resolve(context), 1.0D, 200.0D), ((b.level.getMaxSectionY() + 1) << 4) - 2.0D);
            b.riseSpeed = Math.clamp(riseSpeed.resolve(context), 0.2D, 6.0D);
            b.distance = Math.clamp(distance.resolve(context), 2.0D, 64.0D);
            b.markerHeight = Math.clamp(markerHeight.resolve(context), 1.0D, 64.0D);
            b.remaining = (int) Math.clamp(Math.round(teleports.resolve(context)), 0L, 64L);
            b.hadNoGravity = player.isNoGravity();
            b.lastBeat = now;
            BLINKS.put(player.getUUID(), b);
            run(b, player, onLaunch, player.position());
        }
    }

    //blink chain runtime
    private static final Map<UUID, Blink> BLINKS = new HashMap<>();
    private static final Map<UUID, Long> SAFE_LANDING = new HashMap<>();

    private enum BlinkPhase {LAUNCH, WAIT, DESCEND, FINISHED}

    private static final class Blink {
        ServerLevel level;
        UUID owner;
        Identifier skill;
        BlinkChain spec;
        final Map<Identifier, Double> vars = new HashMap<>();
        BlinkPhase phase = BlinkPhase.LAUNCH;
        double hoverY, riseSpeed, distance, markerHeight;
        int remaining, timer, descendTick, age;
        long lastBeat;
        boolean hadNoGravity, ended;
        Vec3 destination;
    }

    private static SkillActionContext blinkContext(Blink b, ServerPlayer player, Vec3 position) {
        return new SkillActionContext(b.level, player, b.skill, null, position, 0.0D, new HashMap<>(b.vars));
    }

    private static void run(Blink b, ServerPlayer player, List<SkillAction> actions, Vec3 position) {
        if (!actions.isEmpty()) SkillActionRuntime.execute(blinkContext(b, player, position), actions);
    }

    private static void hold(Blink b, ServerPlayer player) {
        player.setNoGravity(true);
        player.resetFallDistance();
        ((ServerGamePacketListenerImplAccessor) player.connection).ascension$setAboveGroundTickCount(0);
        double dy = b.hoverY - player.getY();
        Vec3 motion = player.getDeltaMovement();
        if (Math.abs(dy) > 0.02D || Math.abs(motion.y) > 0.02D) {
            player.setDeltaMovement(motion.x, Math.clamp(dy * 0.6D, -0.6D, 0.6D), motion.z);
            player.hurtMarked = true;
        }
    }

    private static void tickBlink(Blink b) {
        if (!(b.level.getEntity(b.owner) instanceof ServerPlayer player) || !player.isAlive() || player.level() != b.level) {
            BLINKS.remove(b.owner);
            return;
        }
        if (b.level.getGameTime() - b.lastBeat > 3) {
            endBlink(b, player);
            BLINKS.remove(b.owner);
            return;
        }
        if (b.phase == BlinkPhase.FINISHED) return;
        b.age++;
        hold(b, player);
        switch (b.phase) {
            case LAUNCH -> {
                double left = b.hoverY - player.getY();
                boolean blocked = !b.level.noCollision(player, player.getBoundingBox().move(0.0D, Math.min(b.riseSpeed, Math.max(left, 0.0D)) + 0.1D, 0.0D));
                if (left <= 0.15D || blocked) {
                    if (blocked) b.hoverY = player.getY();
                    Vec3 motion = player.getDeltaMovement();
                    player.setDeltaMovement(motion.x, 0.0D, motion.z);
                    player.hurtMarked = true;
                    b.phase = BlinkPhase.WAIT;
                    b.timer = b.spec.pause();
                    run(b, player, b.spec.onTop(), player.position());
                } else {
                    Vec3 motion = player.getDeltaMovement();
                    player.setDeltaMovement(motion.x * 0.8D, Math.min(b.riseSpeed, left), motion.z * 0.8D);
                    player.hurtMarked = true;
                }
            }
            case WAIT -> {
                if (--b.timer > 0) return;
                if (b.remaining <= 0) {
                    endBlink(b, player);
                    b.phase = BlinkPhase.FINISHED;
                } else {
                    beginMarker(b, player);
                }
            }
            case DESCEND -> descend(b, player);
            case FINISHED -> {
            }
        }
    }

    private static void beginMarker(Blink b, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0.0D, look.z);
        if (dir.lengthSqr() < 1.0E-4D) dir = Vec3.directionFromRotation(0.0F, player.getYRot()).multiply(1, 0, 1);
        dir = dir.normalize();
        for (double d = b.distance; d >= 2.0D; d -= 1.0D) { // shorten the blink until there is room to arrive
            Vec3 candidate = new Vec3(player.getX() + dir.x * d, b.hoverY, player.getZ() + dir.z * d);
            if (!b.level.hasChunkAt(BlockPos.containing(candidate))) continue;
            AABB box = player.getBoundingBox().move(candidate.x - player.getX(), b.hoverY - player.getY(), candidate.z - player.getZ());
            if (b.level.noCollision(player, box)) {
                b.destination = candidate;
                b.descendTick = 0;
                b.phase = BlinkPhase.DESCEND;
                return;
            }
        }
        endBlink(b, player);
        b.phase = BlinkPhase.FINISHED;
    }

    private static void descend(Blink b, ServerPlayer player) {
        b.descendTick++;
        double progress = Math.min(1.0D, b.descendTick / (double) Math.max(1, b.spec.descendTicks()));
        double eased = progress * progress * (3.0D - 2.0D * progress);
        Vec3 marker = new Vec3(b.destination.x, b.hoverY + b.markerHeight * (1.0D - eased), b.destination.z);
        SkillActionContext context = blinkContext(b, player, marker);
        for (FxParticles.Burst burst : b.spec.marker()) {
            FxParticles.emitBurst(b.level, burst, marker, 0.0F, 0.0F, context, b.age, b.level.getRandom(), 1.0D);
        }
        if (progress < 1.0D) return;

        for (FxParticles.Burst burst : b.spec.markerLand()) {
            FxParticles.emitBurst(b.level, burst, b.destination, 0.0F, 0.0F, context, b.age, b.level.getRandom(), 1.0D);
        }
        run(b, player, b.spec.onTeleport(), player.position());
        player.connection.teleport(b.destination.x, b.destination.y, b.destination.z, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        run(b, player, b.spec.onArrive(), player.position());
        b.remaining--;
        b.phase = BlinkPhase.WAIT;
        b.timer = b.spec.pause();
    }

    private static void endBlink(Blink b, ServerPlayer player) {
        if (b.ended) return;
        b.ended = true;
        player.setNoGravity(b.hadNoGravity);
        player.resetFallDistance();
        SAFE_LANDING.put(b.owner, b.level.getGameTime() + Math.max(0, b.spec.safeLandingTicks()));
        run(b, player, b.spec.onEnd(), player.position());
    }

    @EventBusSubscriber(modid = AscensionCraft.MOD_ID)
    public static final class BlinkEvents {
        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            if (BLINKS.isEmpty()) return;
            for (Blink b : new ArrayList<>(BLINKS.values())) tickBlink(b);
        }

        @SubscribeEvent
        public static void onFall(LivingFallEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            Long until = SAFE_LANDING.get(player.getUUID());
            if (until == null) return;
            if (player.level().getGameTime() <= until) {
                event.setDistance(0.0F);
            } else {
                SAFE_LANDING.remove(player.getUUID());
            }
        }

        @SubscribeEvent
        public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            Blink b = BLINKS.remove(player.getUUID());
            if (b != null) endBlink(b, player);
        }

        @SubscribeEvent
        public static void onServerStopped(ServerStoppedEvent event) {
            BLINKS.clear();
            SAFE_LANDING.clear();
        }
    }
}
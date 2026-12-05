package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.skill.castable.action.ActionSubject;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.targeting.TargetingDefinition;
import net.zic.ascension.api.ascension.value.HexColorCodec;
import net.zic.ascension.impl.core.skill.castable.ActiveSkillAdvanced;
import net.zic.ascension.impl.core.skill.castable.BlockHighlights;
import net.zic.ascension.impl.core.skill.castable.SkillActionRuntime;
import net.zic.ascension.impl.core.skill.castable.TremorSenseScanner;
import net.zic.ascension.network.render.ClientboundRenderEffectPacket;
import net.zic.ascension.network.render.RenderEffect;
import net.zic.ascension.impl.datapack.skill.AscensionSkillActionTypes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * New data-driven SkillActions:
 * <ul>
 *   <li>{@code particle_shape}: draw any shape with particles (slashes, rings, bells, helixes, scatter), instantly or animated:
 *   growing shockwaves, sweeping slashes, shapes that follow you while an aura is up.</li>
 *   <li>{@code area_effect}: hit everything in a volume (damage/knockback/ignite/nested actions).</li>
 *   <li>{@code block_break}: world destruction engine.</li>
 *   <li>{@code aura}: timed session with hooks and auto-attacking orbitals.</li>
 *   <li>{@code screen_fx}: tint/vignette/shake/FOV/post-effect shader on players' screens.</li>
 * </ul>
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

    // ── particle_shape ─────────────────────────────────────────────────────────────────
    public record ParticleShape(ActionSubject subject, FxShape shape, FxParticles.Emitter emitter, FxParticles.Anim anim) implements SkillAction {
        public static final MapCodec<ParticleShape> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.ORIGIN).forGetter(ParticleShape::subject),
                FxShape.CODEC.optionalFieldOf("shape", FxShape.POINT).forGetter(ParticleShape::shape),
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

    // ── area_effect ────────────────────────────────────────────────────────────────────
    public record AreaEffect(ActionSubject subject, FxTargeting.Area area, FxTargeting.TargetFilter filter,
                             FxTargeting.Selection select, int maxTargets, Optional<FxDamage> damage, List<SkillAction> onHit,
                             Optional<FxParticles.Burst> hitBurst, List<SkillAction> onComplete) implements SkillAction {
        public static final MapCodec<AreaEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.ORIGIN).forGetter(AreaEffect::subject),
                FxTargeting.Area.CODEC.optionalFieldOf("area", FxTargeting.Area.DEFAULT).forGetter(AreaEffect::area),
                FxTargeting.TargetFilter.CODEC.optionalFieldOf("filter", FxTargeting.TargetFilter.DEFAULT).forGetter(AreaEffect::filter),
                FxTargeting.Selection.CODEC.optionalFieldOf("select", FxTargeting.Selection.ALL).forGetter(AreaEffect::select),
                Codec.INT.optionalFieldOf("max_targets", 0).forGetter(AreaEffect::maxTargets),
                FxDamage.CODEC.optionalFieldOf("damage").forGetter(AreaEffect::damage),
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
            FxTargeting.Resolved resolved = area.resolve(sv);
            float yaw = facing.getYRot(), pitch = facing.getXRot();
            Vec3 origin = anchor.add(area.frame().toWorld(area.offset(), yaw, pitch));
            var rng = context.level().getRandom();
            List<LivingEntity> targets = FxTargeting.select(
                    FxTargeting.entitiesIn(resolved, context.level(), caster, anchor, yaw, pitch, filter), select, maxTargets, origin, rng, caster);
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
            // once, as the caster, after everything was hit: the number of entities is the variable ascension:area/targets
            if (!onComplete.isEmpty() && !targets.isEmpty()) {
                Map<Identifier, Double> vars = new HashMap<>(context.variables());
                vars.put(AREA_TARGETS, (double) targets.size());
                SkillActionRuntime.execute(context.withVariables(vars), onComplete);
            }
        }
    }

    // ── block_break ────────────────────────────────────────────────────────────────────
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

    // ── aura ───────────────────────────────────────────────────────────────────────────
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

    // ── screen_fx ──────────────────────────────────────────────────────────────────────
    public record ScreenFx(ActionSubject subject, FxScreen.Spec spec) implements SkillAction {
        public static final MapCodec<ScreenFx> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.CASTER).forGetter(ScreenFx::subject),
                FxScreen.Spec.MAP_CODEC.forGetter(ScreenFx::spec)
        ).apply(i, ScreenFx::new));

        @Override
        public CodecType<SkillAction> getType() {
            return AscensionSkillActionTypes.SCREEN_FX.get();
        }

        @Override
        public void apply(SkillActionContext context) {
            spec.send(context.level(), context.caster(), context.target(), anchorOf(context, subject), context);
        }
    }

    // ── tremor_sense ───────────────────────────────────────────────────────────────────
    /**
     * Divine Sense for blocks: a wave spreads from the caster and outlines the blocks in the skill's block_list (an
     * ascension:active_advanced field) that the caster's mastery has unlocked. Radius, wave speed and duration take any number
     * form, so mastery (and realm) can widen and lengthen it.
     */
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
                return; // block_list lives on ascension:active_advanced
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
            // both visuals are UniversalRenderer effects: the wave pass, and the block outlines it reveals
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
}
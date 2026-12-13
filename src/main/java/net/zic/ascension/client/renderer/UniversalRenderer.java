package net.zic.ascension.client.renderer;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.google.common.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.value.HexColorCodec;
import net.zic.ascension.network.render.ClientboundRenderEffectPacket;
import net.zic.ascension.network.render.RenderEffect;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The one renderer for spell visuals. Everything that is drawn in the world by a skill (Divine Sense waves, Tremor Sense block
 * outlines, pulsing and expanding ground rings, glowing discs, columns of mist with light flowing up, domes) is a RenderEffect
 */
@EventBusSubscriber(modid = AscensionCraft.MOD_ID, value = Dist.CLIENT)
public final class UniversalRenderer {
    private static final Map<Identifier, Active> ACTIVE = new LinkedHashMap<>();
    private static final float PROPAGATION_SWELL = 0.16F;
    private static final float OUTLINE_FLARE_DISTANCE = 3.0F;
    private static final double MAX_DRAW_DISTANCE = 192.0D;
    private static final long CLOCK_START = System.nanoTime();
    private static Identifier appliedPostEffect;
    private static MappableRingBuffer waveUniform;

    private UniversalRenderer() {
    }

    private static final class Active {
        RenderEffect fx;
        final long startNanos = System.nanoTime();
        long endNanos;

        Active(RenderEffect fx) {
            this.fx = fx;
            this.endNanos = startNanos + lifeNanos(fx);
        }

        float elapsed() {
            return (System.nanoTime() - startNanos) / 1.0E9F;
        }

        float remaining() {
            return (endNanos - System.nanoTime()) / 1.0E9F;
        }

        float envelope() {
            float in = fx.fadeIn() <= 0 ? 1.0F : Math.min(1.0F, elapsed() / (fx.fadeIn() / 20.0F));
            float out = fx.fadeOut() <= 0 ? 1.0F : Math.min(1.0F, remaining() / (fx.fadeOut() / 20.0F));
            return Math.max(0.0F, Math.min(in, out));
        }
    }

    private static long lifeNanos(RenderEffect fx) {
        return (long) (Math.max(1, fx.durationTicks()) * 50_000_000L);
    }

    //public api
    public static void apply(ClientboundRenderEffectPacket packet) {
        for (Identifier key : packet.clear()) ACTIVE.remove(key);
        for (RenderEffect fx : packet.add()) add(fx);
    }

    public static void add(RenderEffect fx) {
        Active existing = ACTIVE.get(fx.key());
        if (existing != null && existing.fx.kind() == fx.kind()) {
            existing.fx = fx;
            existing.endNanos = System.nanoTime() + lifeNanos(fx);
        } else {
            ACTIVE.put(fx.key(), new Active(fx));
        }
    }

    public static void clear(Identifier key) {
        ACTIVE.remove(key);
    }

    //events
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ACTIVE.isEmpty()) {
            long now = System.nanoTime();
            ACTIVE.values().removeIf(a -> now >= a.endNanos);
        }

        Identifier wanted = null;
        for (Active a : ACTIVE.values()) {
            if (a.fx.kind() == RenderEffect.Kind.SCREEN && !a.fx.postEffect().isEmpty()) wanted = Identifier.tryParse(a.fx.postEffect());
        }
        if (wanted == null ? appliedPostEffect != null : !wanted.equals(appliedPostEffect)) {
            setPostEffect(wanted);
            appliedPostEffect = wanted;
        }
    }

    private static void setPostEffect(Identifier id) {
        var renderer = Minecraft.getInstance().gameRenderer;
        if (id == null) renderer.clearPostEffect();
        else renderer.setPostEffect(id);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
        if (appliedPostEffect != null) {
            setPostEffect(null);
            appliedPostEffect = null;
        }
    }

    @SubscribeEvent
    public static void onAfterTranslucent(RenderLevelStageEvent.AfterTranslucentFeatures event) {
        Minecraft mc = Minecraft.getInstance();
        if (ACTIVE.isEmpty() || mc.level == null) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        PoseStack.Pose pose = event.getPoseStack().last();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (Active a : List.copyOf(ACTIVE.values())) {
            RenderEffect fx = a.fx;
            if (fx.kind() == RenderEffect.Kind.SCREEN) continue;
            if (fx.kind() == RenderEffect.Kind.WAVE && !fx.air()) continue;
            float env = a.envelope();
            if (env <= 0.0F) continue;
            Vec3 anchor = anchor(mc, fx, partial);
            if (anchor == null || anchor.distanceToSqr(cam) > MAX_DRAW_DISTANCE * MAX_DRAW_DISTANCE) continue;
            Vec3 c = anchor.subtract(cam);
            float time = a.elapsed();

            if (fx.kind() == RenderEffect.Kind.WAVE) {
                airWave(buffers.getBuffer(ModRenderTypes.fxSurface(true, !fx.throughWalls())), pose, c, fx, time);
                buffers.endLastBatch();
                continue;
            }
            if (fx.kind() == RenderEffect.Kind.BLOCK_OUTLINES) {
                blockOutlines(mc, buffers, pose, fx, a, cam, anchor);
                continue;
            }
            if (fx.kind() == RenderEffect.Kind.SLASH) {
                if (fx.direction().lengthSqr() < 0.25D) continue;
                slash(buffers.getBuffer(ModRenderTypes.fxSurface(fx.additive(), !fx.throughWalls())), pose, cam, fx, a.elapsed(), env);
                buffers.endLastBatch();
                continue;
            }
            VertexConsumer surface = buffers.getBuffer(ModRenderTypes.fxSurface(fx.additive(), !fx.throughWalls()));
            switch (fx.kind()) {
                case RING -> ring(surface, pose, c, fx, env, time);
                case DISC -> disc(surface, pose, c, fx, env, time);
                case COLUMN -> column(surface, pose, c, fx, env, time);
                case DOME -> dome(surface, pose, c, fx, env, time);
                default -> {
                }
            }
            buffers.endLastBatch();
        }
    }

    @SubscribeEvent
    public static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        if (ACTIVE.isEmpty()) return;
        Matrix4f view = new Matrix4f(event.getModelViewMatrix());
        Matrix4f projection = new Matrix4f(event.getLevelRenderState().cameraRenderState.projectionMatrix);
        for (Active a : List.copyOf(ACTIVE.values())) {
            if (a.fx.kind() == RenderEffect.Kind.WAVE) wave(a, view, projection);
        }
    }

    //Divine Sense: entity outlines and hidden-thing reveal
    @SubscribeEvent
    public static void onRegisterRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(
                new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {
                },
                UniversalRenderer::applyHighlight
        );
        event.registerEntityModifier(ItemEntityRenderer.class, UniversalRenderer::applyHighlight);
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState renderState) {
                applyHighlight(avatar, renderState);
            }
        });
    }

    private static void applyHighlight(Entity entity, EntityRenderState renderState) {
        int color = entityOutlineColor(entity);
        if (color != 0) {
            renderState.outlineColor = color;
        }
    }

    public static int entityOutlineColor(Entity entity) {
        for (Active a : ACTIVE.values()) {
            RenderEffect fx = a.fx;
            if (fx.kind() != RenderEffect.Kind.WAVE || !fx.reveal() || !contains(fx.entityIds(), entity.getId())) continue;
            float wave = waveRadius(fx, a.elapsed());
            Vec3 centre = fx.position().add(fx.offset());
            float reach = wave + Math.max(entity.getBbWidth(), 0.25F) * 0.5F;
            double distanceSqr = entity.position().distanceToSqr(centre);
            if (distanceSqr > reach * reach) continue;
            float progress = Math.clamp(a.elapsed() / Math.max(0.05F, fx.radius() / Math.max(fx.waveSpeed(), 0.001F)), 0.0F, 1.0F);
            float behind = wave - (float) Math.sqrt(distanceSqr);
            float flare = progress < 1.0F && behind >= 0.0F ? 1.0F - Math.clamp(behind / 2.5F, 0.0F, 1.0F) : 0.0F;
            float mix = flare * 0.55F;
            int red = Math.round(channel(fx.color(), 16) + (255 - channel(fx.color(), 16)) * mix);
            int green = Math.round(channel(fx.color(), 8) + (255 - channel(fx.color(), 8)) * mix);
            int blue = Math.round(channel(fx.color(), 0) + (255 - channel(fx.color(), 0)) * mix);
            return 0xFF000000 | red << 16 | green << 8 | blue;
        }
        return 0;
    }

    public static boolean isWaveReaching(Vec3 point) {
        for (Active a : ACTIVE.values()) {
            RenderEffect fx = a.fx;
            if (fx.kind() != RenderEffect.Kind.WAVE || !fx.reveal()) continue;
            float reach = waveRadius(fx, a.elapsed());
            if (point.distanceToSqr(fx.position().add(fx.offset())) <= reach * reach) return true;
        }
        return false;
    }

    private static boolean contains(int[] ids, int id) {
        for (int candidate : ids) {
            if (candidate == id) return true;
        }
        return false;
    }

    //screen effects: camera shake, field of view, tint, vignette
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        for (Active a : ACTIVE.values()) {
            RenderEffect fx = a.fx;
            if (fx.kind() != RenderEffect.Kind.SCREEN) continue;
            float amplitude = fx.shake() * a.envelope() * fx.alpha();
            if (amplitude <= 0.0F) continue;
            float s = a.elapsed() * 20.0F * fx.pulseSpeed();
            event.setYaw(event.getYaw() + (float) Math.sin(s * 1.7F) * amplitude);
            event.setPitch(event.getPitch() + (float) Math.sin(s * 2.3F + 1.0F) * amplitude);
            event.setRoll(event.getRoll() + (float) Math.sin(s * 1.1F + 2.0F) * amplitude * 0.5F);
        }
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        for (Active a : ACTIVE.values()) {
            if (a.fx.kind() != RenderEffect.Kind.SCREEN) continue;
            event.setFOV(event.getFOV() + a.fx.fovDelta() * a.envelope() * a.fx.alpha());
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        var g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        for (Active a : ACTIVE.values()) {
            RenderEffect fx = a.fx;
            if (fx.kind() != RenderEffect.Kind.SCREEN) continue;
            float env = a.envelope() * fx.alpha();
            if (env <= 0.0F) continue;
            if ((fx.color() & 0xFFFFFF) != 0) {
                g.fill(0, 0, w, h, (Math.min(255, (int) (160 * env)) << 24) | (fx.color() & 0xFFFFFF));
            }
            if (fx.vignette() > 0.0F) {
                int steps = 10;
                for (int i = 0; i < steps; i++) {
                    int alpha = Math.min(255, (int) (fx.vignette() * env * 28 * (steps - i) / steps * 2));
                    int bx = (int) (w * 0.05F * (i + 1) / steps * 2), by = (int) (h * 0.05F * (i + 1) / steps * 2);
                    int color = alpha << 24;
                    g.fill(0, 0, w, by, color);
                    g.fill(0, h - by, w, h, color);
                    g.fill(0, 0, bx, h, color);
                    g.fill(w - bx, 0, w, h, color);
                }
            }
        }
    }

    //helpers
    private static Vec3 anchor(Minecraft mc, RenderEffect fx, float partial) {
        if (fx.entityId() < 0) return fx.position().add(fx.offset());
        Entity entity = mc.level.getEntity(fx.entityId());
        return entity == null ? null : entity.getPosition(partial).add(fx.offset());
    }

    private static int channel(int rgb, int shift) {
        return (rgb >> shift) & 0xFF;
    }

    private static int alphaByte(float alpha) {
        return Math.clamp(Math.round(alpha * 255.0F), 0, 255);
    }

    private static void v(VertexConsumer c, PoseStack.Pose pose, double x, double y, double z, int rgb, float alpha) {
        c.addVertex(pose, (float) x, (float) y, (float) z).setColor(channel(rgb, 16), channel(rgb, 8), channel(rgb, 0), alphaByte(alpha));
    }

    private static float pulse(RenderEffect fx, float time) {
        return 1.0F + fx.pulseAmplitude() * (float) Math.sin(time * fx.pulseSpeed() * Math.PI * 2.0D);
    }

    private static float flow(RenderEffect fx, float fraction, float time, float extent) {
        if (fx.flowStrength() <= 0.0F) return 1.0F;
        double phase = Math.PI * 2.0D * (Math.max(1, fx.bands()) * fraction - fx.flowSpeed() * time / Math.max(0.5F, extent));
        return 1.0F - fx.flowStrength() + fx.flowStrength() * (0.5F + 0.5F * (float) Math.sin(phase));
    }

    //ring / disc
    private static void ring(VertexConsumer c, PoseStack.Pose pose, Vec3 centre, RenderEffect fx, float env, float time) {
        float arrival = 0.0F;
        if (fx.expandPeriod() > 0) {
            float period = fx.expandPeriod() / 20.0F;
            int count = Math.max(1, fx.expandCount());
            float clock = (System.nanoTime() - CLOCK_START) / 1.0E9F;
            for (int k = 0; k < count; k++) {
                float t = (clock / period + k / (float) count) % 1.0F;
                float fadeIn = smooth(0.0F, 0.2F, t), merge = 1.0F - smooth(0.85F, 1.0F, t);
                ringBand(c, pose, centre, Math.max(0.05F, fx.radius() * t), fx.width(), fx.color(), 0.0F,
                        fx.alpha() * 0.85F * env * fadeIn * merge);

                float closing = t > 0.8F ? smooth(0.8F, 1.0F, t) : t < 0.12F ? 1.0F - smooth(0.0F, 0.12F, t) : 0.0F;
                arrival = Math.max(arrival, closing);
            }
        }
        ringBand(c, pose, centre, fx.radius(), fx.width(), fx.color(), 0.0F, fx.alpha() * env * pulse(fx, time) * (1.0F + 0.6F * arrival));
    }

    private static float smooth(float edge0, float edge1, float x) {
        float t = Math.clamp((x - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static void disc(VertexConsumer c, PoseStack.Pose pose, Vec3 centre, RenderEffect fx, float env, float time) {
        int steps = 8;
        float a = fx.alpha() * env * pulse(fx, time);
        for (int k = 0; k < steps; k++) {
            float t0 = k / (float) steps, t1 = (k + 1) / (float) steps;
            ringBand(c, pose, centre, fx.radius() * t1, fx.radius() / steps, fx.color(), a * (1.0F - t0 * t0), a * (1.0F - t1 * t1));
        }
    }

    private static void ringBand(VertexConsumer c, PoseStack.Pose pose, Vec3 centre, double outer, double width, int rgb,
                                 float innerAlpha, float outerAlpha) {
        double inner = Math.max(0.0D, outer - width);
        int segments = Math.clamp((int) (outer * 10), 24, 96);
        double y = centre.y + 0.03D;
        for (int i = 0; i < segments; i++) {
            double a0 = Math.PI * 2 * i / segments, a1 = Math.PI * 2 * (i + 1) / segments;
            v(c, pose, centre.x + Math.cos(a0) * inner, y, centre.z + Math.sin(a0) * inner, rgb, innerAlpha);
            v(c, pose, centre.x + Math.cos(a0) * outer, y, centre.z + Math.sin(a0) * outer, rgb, outerAlpha);
            v(c, pose, centre.x + Math.cos(a1) * outer, y, centre.z + Math.sin(a1) * outer, rgb, outerAlpha);
            v(c, pose, centre.x + Math.cos(a1) * inner, y, centre.z + Math.sin(a1) * inner, rgb, innerAlpha);
        }
    }

    //slash
    private static Vec3 rotateAbout(Vec3 v, Vec3 axis, double angle) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        return v.scale(cos).add(axis.cross(v).scale(sin)).add(axis.scale(axis.dot(v) * (1.0D - cos)));
    }

    private static void slash(VertexConsumer c, PoseStack.Pose pose, Vec3 cam, RenderEffect fx, float elapsed, float env) {
        Vec3 dir = fx.direction().normalize();
        Vec3 right0 = Math.abs(dir.y) > 0.999D ? new Vec3(1, 0, 0) : new Vec3(-dir.z, 0.0D, dir.x).normalize();
        Vec3 up = rotateAbout(right0.cross(dir).normalize(), dir, fx.roll());
        Vec3 right = rotateAbout(right0, dir, fx.roll());
        Vec3 front = fx.position().add(dir.scale(fx.waveSpeed() * elapsed)).add(fx.offset()).subtract(cam);
        int segments = Math.clamp((int) (fx.radius() * 2.5F), 12, 48);
        int inner = fx.color(), outer = fx.outerColor() == 0 ? inner : fx.outerColor();
        float innerA = argbAlpha(inner), outerA = argbAlpha(outer);
        float[][] passes = {{2.6F, 0.35F}, {1.0F, 1.0F}};
        for (float[] pass : passes) {
            boolean glow = pass[0] > 1.5F;
            for (Vec3 axis : new Vec3[]{right, dir}) {
                for (int i = 0; i < segments; i++) {
                    float t0 = -1.0F + 2.0F * i / segments, t1 = -1.0F + 2.0F * (i + 1) / segments;
                    Vec3 p0 = bladePoint(front, up, dir, fx, t0), p1 = bladePoint(front, up, dir, fx, t1);
                    double w0 = fx.width() * pass[0] * 0.5D * Math.pow(Math.max(0.0D, 1.0D - t0 * t0), 0.6D);
                    double w1 = fx.width() * pass[0] * 0.5D * Math.pow(Math.max(0.0D, 1.0D - t1 * t1), 0.6D);
                    float tip0 = fx.alpha() * env * pass[1] * (1.0F - 0.6F * Math.abs(t0)), tip1 = fx.alpha() * env * pass[1] * (1.0F - 0.6F * Math.abs(t1));

                    int midColor = glow ? outer : inner, edgeColor = outer;
                    float mid0 = tip0 * (glow ? outerA : innerA), mid1 = tip1 * (glow ? outerA : innerA);
                    float edge0 = glow ? 0.0F : tip0 * outerA, edge1 = glow ? 0.0F : tip1 * outerA;
                    Vec3 l0 = p0.subtract(axis.scale(w0)), l1 = p1.subtract(axis.scale(w1));
                    Vec3 r0 = p0.add(axis.scale(w0)), r1 = p1.add(axis.scale(w1));
                    v(c, pose, l0.x, l0.y, l0.z, edgeColor, edge0);
                    v(c, pose, p0.x, p0.y, p0.z, midColor, mid0);
                    v(c, pose, p1.x, p1.y, p1.z, midColor, mid1);
                    v(c, pose, l1.x, l1.y, l1.z, edgeColor, edge1);
                    v(c, pose, p0.x, p0.y, p0.z, midColor, mid0);
                    v(c, pose, r0.x, r0.y, r0.z, edgeColor, edge0);
                    v(c, pose, r1.x, r1.y, r1.z, edgeColor, edge1);
                    v(c, pose, p1.x, p1.y, p1.z, midColor, mid1);
                }
            }
        }
    }

    private static float argbAlpha(int argb) {
        int a = argb >>> 24;
        return a == 0 ? 1.0F : a / 255.0F;
    }

    private static Vec3 bladePoint(Vec3 front, Vec3 up, Vec3 dir, RenderEffect fx, float t) {
        return front.add(up.scale(t * fx.radius() * 0.5F)).add(dir.scale(fx.height() * (1.0F - t * t)));
    }

    //column
    private static void column(VertexConsumer c, PoseStack.Pose pose, Vec3 centre, RenderEffect fx, float env, float time) {
        int rows = Math.clamp((int) (fx.height() * 5), 6, 48);
        int segments = Math.clamp((int) (fx.radius() * 8), 24, 96);
        float base = fx.alpha() * env * pulse(fx, time);
        for (int j = 0; j < rows; j++) {
            float f0 = j / (float) rows, f1 = (j + 1) / (float) rows;
            float a0 = base * columnFade(f0) * flow(fx, f0, time, fx.height());
            float a1 = base * columnFade(f1) * flow(fx, f1, time, fx.height());
            double y0 = centre.y + fx.height() * f0, y1 = centre.y + fx.height() * f1;
            for (int i = 0; i < segments; i++) {
                double t0 = Math.PI * 2 * i / segments, t1 = Math.PI * 2 * (i + 1) / segments;
                float s0 = streak(fx, t0, time), s1 = streak(fx, t1, time);
                v(c, pose, centre.x + Math.cos(t0) * fx.radius(), y0, centre.z + Math.sin(t0) * fx.radius(), fx.color(), a0 * s0);
                v(c, pose, centre.x + Math.cos(t1) * fx.radius(), y0, centre.z + Math.sin(t1) * fx.radius(), fx.color(), a0 * s1);
                v(c, pose, centre.x + Math.cos(t1) * fx.radius(), y1, centre.z + Math.sin(t1) * fx.radius(), fx.color(), a1 * s1);
                v(c, pose, centre.x + Math.cos(t0) * fx.radius(), y1, centre.z + Math.sin(t0) * fx.radius(), fx.color(), a1 * s0);
            }
        }
    }

    private static float columnFade(float fraction) {
        float inverse = 1.0F - fraction;
        return 0.3F * inverse + 0.7F * inverse * inverse;
    }

    private static float streak(RenderEffect fx, double angle, float time) {
        if (fx.streaks() <= 0) return 1.0F;
        return 0.55F + 0.45F * (float) Math.sin(fx.streaks() * angle + time * 0.8D * Math.signum(fx.flowSpeed() == 0 ? 1 : fx.flowSpeed()));
    }

    //wave in open ai
    private static void airWave(VertexConsumer c, PoseStack.Pose pose, Vec3 centre, RenderEffect fx, float elapsed) {
        float progress = Math.clamp(elapsed / Math.max(0.05F, fx.radius() / Math.max(fx.waveSpeed(), 0.001F)), 0.0F, 1.0F);
        if (progress >= 1.0F) return;
        float radius = waveRadius(fx, elapsed);
        float trail = Math.clamp(1.8F + fx.radius() * 0.025F, 2.0F, 4.25F), front = Math.clamp(0.32F + fx.radius() * 0.0025F, 0.36F, 0.52F);
        float alpha = fx.alpha() * (1.0F - progress * progress);
        Vec3 x = new Vec3(1, 0, 0), y = new Vec3(0, 1, 0), z = new Vec3(0, 0, 1);
        Vec3[][] planes = {{x, z}, {x, y}, {z, y}};
        for (Vec3[] plane : planes) {
            ringBandPlane(c, pose, centre, plane[0], plane[1], radius, trail, fx.color(), 0.0F, alpha * 0.5F);
            ringBandPlane(c, pose, centre, plane[0], plane[1], radius, front, fx.color(), alpha * 0.6F, alpha);
        }
    }

    private static void ringBandPlane(VertexConsumer c, PoseStack.Pose pose, Vec3 centre, Vec3 u, Vec3 w, double outer, double width, int rgb,
                                      float innerAlpha, float outerAlpha) {
        double inner = Math.max(0.0D, outer - width);
        int segments = Math.clamp((int) (outer * 10), 24, 96);
        for (int i = 0; i < segments; i++) {
            double a0 = Math.PI * 2 * i / segments, a1 = Math.PI * 2 * (i + 1) / segments;
            Vec3 d0 = u.scale(Math.cos(a0)).add(w.scale(Math.sin(a0))), d1 = u.scale(Math.cos(a1)).add(w.scale(Math.sin(a1)));
            Vec3 i0 = centre.add(d0.scale(inner)), o0 = centre.add(d0.scale(outer)), o1 = centre.add(d1.scale(outer)), i1 = centre.add(d1.scale(inner));
            v(c, pose, i0.x, i0.y, i0.z, rgb, innerAlpha);
            v(c, pose, o0.x, o0.y, o0.z, rgb, outerAlpha);
            v(c, pose, o1.x, o1.y, o1.z, rgb, outerAlpha);
            v(c, pose, i1.x, i1.y, i1.z, rgb, innerAlpha);
        }
    }

    //dome
    private static void dome(VertexConsumer c, PoseStack.Pose pose, Vec3 centre, RenderEffect fx, float env, float time) {
        int stacks = Math.clamp((int) (fx.radius() * 4), 8, 32), slices = Math.clamp((int) (fx.radius() * 8), 16, 64);
        double from = fx.hemisphere() ? 0.0D : -Math.PI / 2, to = Math.PI / 2;
        float base = fx.alpha() * env * pulse(fx, time);
        for (int j = 0; j < stacks; j++) {
            double p0 = from + (to - from) * j / stacks, p1 = from + (to - from) * (j + 1) / stacks;
            float f0 = j / (float) stacks, f1 = (j + 1) / (float) stacks;
            float a0 = base * flow(fx, f0, time, fx.radius() * 2), a1 = base * flow(fx, f1, time, fx.radius() * 2);
            for (int i = 0; i < slices; i++) {
                double t0 = Math.PI * 2 * i / slices, t1 = Math.PI * 2 * (i + 1) / slices;
                v(c, pose, centre.x + Math.cos(p0) * Math.cos(t0) * fx.radius(), centre.y + Math.sin(p0) * fx.radius(), centre.z + Math.cos(p0) * Math.sin(t0) * fx.radius(), fx.color(), a0);
                v(c, pose, centre.x + Math.cos(p0) * Math.cos(t1) * fx.radius(), centre.y + Math.sin(p0) * fx.radius(), centre.z + Math.cos(p0) * Math.sin(t1) * fx.radius(), fx.color(), a0);
                v(c, pose, centre.x + Math.cos(p1) * Math.cos(t1) * fx.radius(), centre.y + Math.sin(p1) * fx.radius(), centre.z + Math.cos(p1) * Math.sin(t1) * fx.radius(), fx.color(), a1);
                v(c, pose, centre.x + Math.cos(p1) * Math.cos(t0) * fx.radius(), centre.y + Math.sin(p1) * fx.radius(), centre.z + Math.cos(p1) * Math.sin(t0) * fx.radius(), fx.color(), a1);
            }
        }
    }

    //block outlines
    private static float waveRadius(RenderEffect fx, float elapsed) {
        float progress = Math.clamp(elapsed / Math.max(0.05F, fx.radius() / Math.max(fx.waveSpeed(), 0.001F)), 0.0F, 1.0F);
        return fx.radius() * Math.min(1.0F, progress + (float) Math.sin(Math.PI * progress) * PROPAGATION_SWELL);
    }

    private static void blockOutlines(Minecraft mc, MultiBufferSource.BufferSource buffers, PoseStack.Pose pose, RenderEffect fx,
                                      Active a, Vec3 cam, Vec3 centre) {
        if (fx.blocks().length == 0) return;
        float wave = waveRadius(fx, a.elapsed());
        float env = a.envelope();
        Map<Integer, Set<Long>> groups = new HashMap<>();
        float[] flares = new float[fx.blocks().length];
        boolean[] show = new boolean[fx.blocks().length];
        for (int i = 0; i < fx.blocks().length; i++) {
            BlockPos pos = BlockPos.of(fx.blocks()[i]);
            double dx = pos.getX() + 0.5D - centre.x, dy = pos.getY() + 0.5D - centre.y, dz = pos.getZ() + 0.5D - centre.z;
            float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist > wave) continue;
            if (pos.getCenter().distanceToSqr(cam) > MAX_DRAW_DISTANCE * MAX_DRAW_DISTANCE) continue;
            if (mc.level.getBlockState(pos).isAir()) continue;
            flares[i] = 1.0F - Math.clamp((wave - dist) / OUTLINE_FLARE_DISTANCE, 0.0F, 1.0F);
            show[i] = true;
            groups.computeIfAbsent(fx.blockColors()[i], k -> new HashSet<>()).add(fx.blocks()[i]);
        }
        VertexConsumer lines = buffers.getBuffer(ModRenderTypes.linesNoDepth());
        float pulse = (float) ((Math.sin(System.currentTimeMillis() / 380.0D) + 1.0D) / 2.0D);
        for (int i = 0; i < fx.blocks().length; i++) {
            if (!show[i]) continue;
            BlockPos pos = BlockPos.of(fx.blocks()[i]);
            int rgb = fx.blockColors()[i];
            float mix = flares[i] * 0.6F;
            int r = Math.round(channel(rgb, 16) + (255 - channel(rgb, 16)) * mix);
            int g = Math.round(channel(rgb, 8) + (255 - channel(rgb, 8)) * mix);
            int b = Math.round(channel(rgb, 0) + (255 - channel(rgb, 0)) * mix);
            int alpha = alphaByte(env * (0.6F + 0.4F * pulse));
            outline(lines, pose, groups.get(rgb), pos, pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z, r, g, b, alpha);
        }
        buffers.endLastBatch();
    }

    private static void outline(VertexConsumer lines, PoseStack.Pose pose, Set<Long> group, BlockPos pos, double ox, double oy, double oz,
                                int r, int g, int b, int a) {
        for (Direction face : Direction.values()) {
            if (group.contains(pos.relative(face).asLong())) continue;
            Direction[] uv = faceAxes(face);
            Direction u = uv[0], w = uv[1];
            edge(lines, pose, group, pos, face, u.getOpposite(), ox, oy, oz, 0, 0, 0, 1, u, w, r, g, b, a);
            edge(lines, pose, group, pos, face, u, ox, oy, oz, 1, 0, 1, 1, u, w, r, g, b, a);
            edge(lines, pose, group, pos, face, w.getOpposite(), ox, oy, oz, 0, 0, 1, 0, u, w, r, g, b, a);
            edge(lines, pose, group, pos, face, w, ox, oy, oz, 0, 1, 1, 1, u, w, r, g, b, a);
        }
    }

    private static Direction[] faceAxes(Direction face) {
        return switch (face) {
            case DOWN, UP -> new Direction[]{Direction.EAST, Direction.SOUTH};
            case NORTH, SOUTH -> new Direction[]{Direction.EAST, Direction.UP};
            case WEST, EAST -> new Direction[]{Direction.SOUTH, Direction.UP};
        };
    }

    private static double[] faceBase(Direction face) {
        return switch (face) {
            case DOWN, NORTH, WEST -> new double[]{0, 0, 0};
            case UP -> new double[]{0, 1, 0};
            case SOUTH -> new double[]{0, 0, 1};
            case EAST -> new double[]{1, 0, 0};
        };
    }

    private static void edge(VertexConsumer lines, PoseStack.Pose pose, Set<Long> group, BlockPos pos, Direction face, Direction neighborDir,
                             double ox, double oy, double oz, double u0, double v0, double u1, double v1, Direction uAxis, Direction vAxis,
                             int r, int g, int b, int a) {
        BlockPos neighbor = pos.relative(neighborDir);
        if (group.contains(neighbor.asLong()) && !group.contains(neighbor.relative(face).asLong())) return;
        double[] base = faceBase(face);
        double x0 = ox + base[0] + u0 * uAxis.getStepX() + v0 * vAxis.getStepX(), y0 = oy + base[1] + u0 * uAxis.getStepY() + v0 * vAxis.getStepY(), z0 = oz + base[2] + u0 * uAxis.getStepZ() + v0 * vAxis.getStepZ();
        double x1 = ox + base[0] + u1 * uAxis.getStepX() + v1 * vAxis.getStepX(), y1 = oy + base[1] + u1 * uAxis.getStepY() + v1 * vAxis.getStepY(), z1 = oz + base[2] + u1 * uAxis.getStepZ() + v1 * vAxis.getStepZ();
        float nx = (float) (x1 - x0), ny = (float) (y1 - y0), nz = (float) (z1 - z0);
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 0) {
            nx /= len;
            ny /= len;
            nz /= len;
        }
        lines.addVertex(pose, (float) x0, (float) y0, (float) z0).setColor(r, g, b, a).setNormal(pose, nx, ny, nz).setLineWidth(2.0F);
        lines.addVertex(pose, (float) x1, (float) y1, (float) z1).setColor(r, g, b, a).setNormal(pose, nx, ny, nz).setLineWidth(2.0F);
    }

    //wave
    private static void wave(Active a, Matrix4f viewMatrix, Matrix4f projectionMatrix) {
        RenderEffect fx = a.fx;
        Minecraft mc = Minecraft.getInstance();
        float elapsed = a.elapsed();
        if (fx.expandPeriod() > 0) {
            elapsed %= fx.expandPeriod() / 20.0F;
        }
        float progress = Math.clamp(elapsed / Math.max(0.05F, fx.radius() / Math.max(fx.waveSpeed(), 0.001F)), 0.0F, 1.0F);
        if (progress >= 1.0F) return;
        float radius = waveRadius(fx, elapsed);
        float trailWidth = Math.clamp(1.8F + fx.radius() * 0.025F, 2.0F, 4.25F);
        float frontWidth = Math.clamp(0.32F + fx.radius() * 0.0025F, 0.36F, 0.52F);
        Vec3 camera = mc.gameRenderer.getMainCamera().position();

        Vec3 center = fx.entityId() >= 0 && mc.level != null
                ? anchor(mc, fx, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false))
                : fx.position().add(fx.offset());
        if (center == null) return;
        float[] color = HexColorCodec.toFloats(fx.color());

        if (waveUniform == null) {
            waveUniform = new MappableRingBuffer(
                    () -> "Universal Wave UBO",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE,
                    new Std140SizeCalculator().putMat4f().putMat4f().putVec4().putVec4().putVec4().putVec4().get()
            );
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        waveUniform.rotate();
        try (GpuBuffer.MappedView view = encoder.mapBuffer(waveUniform.currentBuffer(), false, true)) {
            Std140Builder.intoBuffer(view.data())
                    .putMat4f(new Matrix4f(viewMatrix).invert())
                    .putMat4f(new Matrix4f(projectionMatrix).invert())
                    .putVec4(new Vector4f((float) camera.x, (float) camera.y, (float) camera.z, RenderSystem.getDevice().isZZeroToOne() ? 1.0F : 0.0F))
                    .putVec4(new Vector4f((float) center.x, (float) center.y, (float) center.z, radius))
                    .putVec4(new Vector4f(color[0], color[1], color[2], progress))
                    .putVec4(new Vector4f(elapsed, trailWidth, frontWidth, 0.0F));
        }
        FullscreenEffectPass.drawDepthEffect(encoder, ModRenderPipelines.DIVINE_SENSE_WAVE, ModRenderPipelines.DIVINE_SENSE_UNIFORM,
                waveUniform.currentBuffer(), ModRenderPipelines.WORLD_DEPTH_SAMPLER);
    }
}
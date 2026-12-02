package net.zic.ascension.impl.core.skill.castable.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.zic.ascension.AscensionCraft;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side of FxScreen (tint, vignette, shake, FOV, post-effect). The payload is registered in AscensionCraft.
 */
@EventBusSubscriber(modid = AscensionCraft.MOD_ID, value = Dist.CLIENT)
public final class FxScreenClient {
    private FxScreenClient() {
    }

    private static final List<Active> ACTIVE = new ArrayList<>();
    private static Identifier appliedShader;

    private static final class Active {
        final FxScreen.Payload p;
        int age;

        Active(FxScreen.Payload p) {
            this.p = p;
        }

        float envelope(float partial) {
            float t = age + partial;
            float in = p.fadeIn() <= 0 ? 1.0F : Math.min(1.0F, t / p.fadeIn());
            float out = p.fadeOut() <= 0 ? 1.0F : Math.min(1.0F, (p.duration() - t) / p.fadeOut());
            return Math.max(0.0F, Math.min(in, out)) * p.intensity();
        }
    }

    /** Called from FxScreen.Payload.handle (registered in AscensionCraft.ModEvents.registerPayloads), on the client thread. */
    static void receive(FxScreen.Payload payload) {
        ACTIVE.add(new Active(payload));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ACTIVE.removeIf(a -> ++a.age >= a.p.duration());
        Identifier wanted = null;
        for (Active a : ACTIVE) {
            if (a.p.shader().isPresent()) wanted = Identifier.tryParse(a.p.shader().get());
        }
        if (wanted == null ? appliedShader != null : !wanted.equals(appliedShader)) {
            ShaderBridge.apply(wanted);
            appliedShader = wanted;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
        if (appliedShader != null) {
            ShaderBridge.apply(null);
            appliedShader = null;
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float partial = (float) event.getPartialTick();
        float t = (Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime()) + partial;
        for (Active a : ACTIVE) {
            float amp = a.p.shake() * a.envelope(partial);
            if (amp <= 0.0F) continue;
            float s = t * a.p.shakeSpeed();
            event.setYaw(event.getYaw() + (float) Math.sin(s * 1.7F) * amp);
            event.setPitch(event.getPitch() + (float) Math.sin(s * 2.3F + 1.0F) * amp);
            event.setRoll(event.getRoll() + (float) Math.sin(s * 1.1F + 2.0F) * amp * 0.5F);
        }
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        for (Active a : ACTIVE) {
            event.setFOV(event.getFOV() + a.p.fovDelta() * a.envelope((float) event.getPartialTick()));
        }
    }

    /** Tint + vignette overlay. NOTE: uses GuiGraphics#fill; if your 26.1 GUI API differs, only this method needs adapting. */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        if (ACTIVE.isEmpty()) return;
        var g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        for (Active a : ACTIVE) {
            float env = a.envelope(event.getPartialTick().getGameTimeDeltaPartialTick(false));
            if (env <= 0.0F) continue;
            if ((a.p.tint() & 0xFFFFFF) != 0) {
                int alpha = Math.min(255, (int) (160 * env));
                g.fill(0, 0, w, h, (alpha << 24) | (a.p.tint() & 0xFFFFFF));
            }
            if (a.p.vignette() > 0.0F) {
                int steps = 10;
                for (int i = 0; i < steps; i++) {
                    int alpha = Math.min(255, (int) (a.p.vignette() * env * 28 * (steps - i) / steps * 2));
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

    /** The only place that touches the post-effect API. Adapt here if GameRenderer's post-effect methods differ in 26.1. */
    private static final class ShaderBridge {
        static void apply(Identifier id) {
            var renderer = Minecraft.getInstance().gameRenderer;
            if (id == null) renderer.clearPostEffect();
            else renderer.setPostEffect(id);
        }
    }
}
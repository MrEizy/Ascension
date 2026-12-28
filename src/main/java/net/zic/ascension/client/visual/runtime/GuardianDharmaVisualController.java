package net.zic.ascension.client.visual.runtime;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.runtime.RuntimeVisualState;
import net.zic.ascension.client.renderer.ModRenderTypes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class GuardianDharmaVisualController implements RuntimeVisualController {
    private static final RuntimeAssetModel MODEL = new RuntimeAssetModel(
            AscensionCraft.prefix("models/runtime/guardian_dharma.json")
    );

    private static final double MODEL_SCALE = 1.35D;
    private static final int FULL_BRIGHT = 0x00F000F0;

    private final Map<UUID, Motion> motions = new HashMap<>();

    public static void registerDefault() {
        ClientRuntimeVisuals.register(
                AscensionCraft.prefix("guardian_dharma_idol"),
                new GuardianDharmaVisualController()
        );
    }

    @Override
    public void onSpawn(RuntimeVisualState state) {
        MODEL.invalidate();
        motions.put(state.runtimeId(), new Motion(state.position(), state.position(), gameTime(), gameTime(), state.progress()));
    }

    @Override
    public void onUpdate(RuntimeVisualState previous, RuntimeVisualState current) {
        double time = gameTime();
        Motion motion = motions.get(current.runtimeId());
        Vec3 from = motion == null ? previous.position() : motion.position(time);
        if (from.distanceToSqr(current.position()) > 64.0D) {
            from = current.position();
        }
        motions.put(current.runtimeId(), new Motion(from, current.position(), time,
                motion == null ? time : motion.spawnedAt(), current.progress()));
    }

    @Override
    public void onRemove(RuntimeVisualState state) {
        motions.remove(state.runtimeId());
    }

    private static double gameTime() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0.0D : minecraft.level.getGameTime() + ClientRuntimeVisuals.partialTick();
    }

    @Override
    public void render(
            RuntimeVisualState state,
            RenderLevelStageEvent.AfterTranslucentFeatures event
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        float partialTick = ClientRuntimeVisuals.partialTick();
        Vec3 camera = minecraft.gameRenderer.getMainCamera().position();
        Motion motion = motions.get(state.runtimeId());
        double now = gameTime();
        Vec3 position = state.hasFlag(RuntimeVisualState.OWNER_RELATIVE) || motion == null
                ? ClientRuntimeVisuals.position(state, partialTick) : motion.position(now);
        Vec3 origin = position.subtract(camera);

        Player owner = state.ownerId() == null
                ? null
                : minecraft.level.getPlayerByUUID(state.ownerId());

        float ownerYaw = owner == null
                ? 0.0F
                : Mth.rotLerp(
                partialTick,
                owner.yRotO,
                owner.getYRot()
        );

        double time = minecraft.level.getGameTime()
                + partialTick
                + (state.seed() & 63L);
        double pulse = 1.0D + Math.sin(time * 0.11D) * 0.018D;
        double hover = Math.sin(time * 0.075D) * 0.09D;
        double age = motion == null ? 10.0D : now - motion.spawnedAt();
        double fade = Math.clamp(age / 10.0D, 0.0D, 1.0D);
        if (state.expiresAt() > 0L) {
            fade *= Math.clamp((state.expiresAt() - now) / 12.0D, 0.0D, 1.0D);
        }

        float stability = Math.clamp(state.progress(), 0.0F, 1.0F);
        int red = 255;
        int green = Math.clamp(
                Math.round(150.0F + stability * 105.0F),
                0,
                255
        );
        int blue = Math.clamp(
                Math.round(55.0F + stability * 155.0F),
                0,
                255
        );
        int alpha = Math.clamp(
                (int) Math.round((105.0F + stability * 95.0F) * fade),
                0,
                200
        );

        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers()
                .bufferSource();

        if (alpha <= 0) {
            return;
        }
        MODEL.render(
                event.getPoseStack().last(),
                buffers,
                origin.add(0.0D, hover, 0.0D),
                Math.toRadians(-ownerYaw),
                MODEL_SCALE * pulse * (0.75D + fade * 0.25D),
                red,
                green,
                blue,
                alpha,
                FULL_BRIGHT
        );

        buffers.endLastBatch();
        PoseStack.Pose pose = event.getPoseStack().last();
        VertexConsumer lines = buffers.getBuffer(ModRenderTypes.energyLines());
        Vec3 halo = origin.add(0.0D, 2.05D + hover, 0.0D);
        double yaw = Math.toRadians(-ownerYaw);
        drawHalo(lines, pose, halo, yaw, 0.62D, time * 0.025D, alpha, 48);
        drawHalo(lines, pose, halo, yaw, 0.76D, -time * 0.035D, alpha / 2, 12);
        buffers.endLastBatch();
    }
    private static void drawHalo(VertexConsumer lines, PoseStack.Pose pose, Vec3 center,
                                 double yaw, double radius, double phase, int alpha, int segments) {
        for (int index = 0; index < segments; index++) {
            double first = phase + index * Math.PI * 2.0D / segments;
            double second = first + Math.PI * 2.0D / segments * (segments == 12 ? 0.62D : 1.0D);
            Vec3 a = haloPoint(center, yaw, radius, first);
            Vec3 b = haloPoint(center, yaw, radius, second);
            Vec3 normal = b.subtract(a).normalize();
            for (Vec3 point : new Vec3[]{a, b}) {
                lines.addVertex(pose, (float) point.x, (float) point.y, (float) point.z)
                        .setColor(255, 216, 125, alpha)
                        .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z)
                        .setLineWidth(1.5F);
            }
        }
    }

    private static Vec3 haloPoint(Vec3 center, double yaw, double radius, double angle) {
        double x = Math.cos(angle) * radius;
        return center.add(x * Math.cos(yaw), Math.sin(angle) * radius, x * Math.sin(yaw));
    }

    private record Motion(Vec3 from, Vec3 to, double updatedAt, double spawnedAt, float stability) {
        private Vec3 position(double time) {
            return from.lerp(to, Math.clamp((time - updatedAt) / 2.0D, 0.0D, 1.0D));
        }
    }
}

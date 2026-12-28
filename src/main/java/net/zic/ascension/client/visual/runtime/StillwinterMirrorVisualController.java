package net.zic.ascension.client.visual.runtime;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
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

/**
 * TODO: Figure out a better way to do this - sortofSmart?
 */

public final class StillwinterMirrorVisualController implements RuntimeVisualController {
    private static final int SURFACE_RED = 164;
    private static final int SURFACE_GREEN = 210;
    private static final int SURFACE_BLUE = 240;
    private static final int FRAME_RED = 218;
    private static final int FRAME_GREEN = 244;
    private static final int FRAME_BLUE = 255;

    private final Map<UUID, Motion> motions = new HashMap<>();

    public static void registerDefault() {
        ClientRuntimeVisuals.register(
                AscensionCraft.prefix("stillwinter_mirror"),
                new StillwinterMirrorVisualController()
        );
    }

    @Override
    public void onSpawn(RuntimeVisualState state) {
        motions.put(state.runtimeId(), new Motion(state.position(), state.position(), gameTime(), gameTime()));
    }

    @Override
    public void onUpdate(RuntimeVisualState previous, RuntimeVisualState current) {
        double time = gameTime();
        Motion motion = motions.get(current.runtimeId());
        Vec3 from = motion == null ? previous.position() : motion.position(time);
        if (from.distanceToSqr(current.position()) > 64.0D) {
            from = current.position();
        }
        motions.put(current.runtimeId(), new Motion(from, current.position(), time, motion == null ? time : motion.spawnedAt()));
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
    public void render(RuntimeVisualState state, RenderLevelStageEvent.AfterTranslucentFeatures event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        float partialTick = ClientRuntimeVisuals.partialTick();
        Vec3 camera = minecraft.gameRenderer.getMainCamera().position();
        Motion motion = motions.get(state.runtimeId());
        double now = gameTime();
        Vec3 position = state.hasFlag(RuntimeVisualState.OWNER_RELATIVE) || motion == null
                ? ClientRuntimeVisuals.position(state, partialTick)
                : motion.position(now);
        Vec3 center = position.subtract(camera);

        Player owner = state.ownerId() == null ? null : minecraft.level.getPlayerByUUID(state.ownerId());
        float ownerYaw = owner == null ? 0.0F : Mth.rotLerp(partialTick, owner.yRotO, owner.getYRot());
        double yaw = Math.toRadians(-ownerYaw);
        double time = minecraft.level.getGameTime() + partialTick + (state.seed() & 63L);
        double pulse = 1.0D + Math.sin(time * 0.1D) * 0.02D;
        double hover = Math.sin(time * 0.07D) * 0.035D;
        double age = motion == null ? 10.0D : now - motion.spawnedAt();
        double fade = Math.clamp(age / 8.0D, 0.0D, 1.0D);
        if (state.expiresAt() > 0L) {
            fade *= Math.clamp((state.expiresAt() - now) / 14.0D, 0.0D, 1.0D);
        }

        float stability = Math.clamp(state.progress(), 0.0F, 1.0F);
        double width = (0.62D + stability * 0.08D) * pulse;
        double height = (0.86D + stability * 0.1D) * pulse;
        double depth = 0.025D + stability * 0.012D;
        int surfaceAlpha = Math.clamp((int) Math.round((44.0D + stability * 36.0D) * fade), 0, 110);
        int coreAlpha = Math.clamp((int) Math.round((22.0D + stability * 20.0D) * fade), 0, 75);
        int lineAlpha = Math.clamp((int) Math.round((120.0D + stability * 95.0D) * fade), 0, 235);
        int faintAlpha = Math.clamp(lineAlpha / 2, 0, 120);
        int crackAlpha = Math.clamp((int) Math.round((1.0D - stability) * 185.0D * fade), 0, 185);

        if (surfaceAlpha <= 0 && lineAlpha <= 0) {
            return;
        }

        center = center.add(0.0D, hover, 0.0D);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        PoseStack.Pose pose = event.getPoseStack().last();

        VertexConsumer surface = buffers.getBuffer(RenderTypes.debugQuads());
        drawSurface(surface, pose, center, yaw, width, height, depth, surfaceAlpha);
        drawSurface(surface, pose, center, yaw, width * 0.82D, height * 0.82D, depth * 0.35D, coreAlpha);
        buffers.endLastBatch();

        VertexConsumer lines = buffers.getBuffer(ModRenderTypes.energyLines());
        drawEllipse(lines, pose, center, yaw, width * 1.03D, height * 1.03D, depth, 54, lineAlpha, 2.25F);
        drawEllipse(lines, pose, center, yaw, width * 0.88D, height * 0.88D, 0.0D, 48, Math.min(255, lineAlpha + 10), 1.45F);
        drawEllipse(lines, pose, center, yaw, width * 0.72D, height * 0.72D, -depth * 0.3D, 36, faintAlpha, 1.0F);
        drawPolygon(lines, pose, center, yaw, width * 0.98D, height * 0.98D, depth * 0.85D, 6, Math.PI / 6.0D + time * 0.015D, faintAlpha, 1.15F);
        drawPolygon(lines, pose, center, yaw, width * 1.06D, height * 1.06D, -depth * 0.5D, 4, Math.PI / 4.0D - time * 0.012D, faintAlpha, 1.0F);
        drawCross(lines, pose, center, yaw, width * 0.38D, height * 0.38D, lineAlpha, 1.1F);
        drawSnowRune(lines, pose, center, yaw, width * 0.18D, height * 0.18D, Math.min(255, lineAlpha + 15), 1.0F);
        if (crackAlpha > 0) {
            drawCracks(lines, pose, center, yaw, width, height, crackAlpha);
        }
        buffers.endLastBatch();
    }

    private void drawSurface(
            VertexConsumer surface,
            PoseStack.Pose pose,
            Vec3 center,
            double yaw,
            double width,
            double height,
            double depth,
            int alpha
    ) {
        int segments = 28;
        Vec3 front = center.add(normal(yaw).scale(depth));
        Vec3 back = center.add(normal(yaw).scale(-depth));
        for (int index = 0; index < segments; index++) {
            double first = Math.PI * 2.0D * index / segments;
            double second = Math.PI * 2.0D * (index + 1) / segments;
            Vec3 a = ellipsePoint(front, yaw, width, height, first, 0.0D);
            Vec3 b = ellipsePoint(front, yaw, width, height, second, 0.0D);
            quad(surface, pose, front, a, b, front, SURFACE_RED, SURFACE_GREEN, SURFACE_BLUE, alpha);
            Vec3 c = ellipsePoint(back, yaw, width, height, second, 0.0D);
            Vec3 d = ellipsePoint(back, yaw, width, height, first, 0.0D);
            quad(surface, pose, back, c, d, back, SURFACE_RED, SURFACE_GREEN, SURFACE_BLUE, Math.max(4, alpha / 2));
        }
    }

    private void drawEllipse(
            VertexConsumer lines,
            PoseStack.Pose pose,
            Vec3 center,
            double yaw,
            double width,
            double height,
            double depth,
            int segments,
            int alpha,
            float lineWidth
    ) {
        for (int index = 0; index < segments; index++) {
            double first = Math.PI * 2.0D * index / segments;
            double second = Math.PI * 2.0D * (index + 1) / segments;
            line(lines, pose,
                    ellipsePoint(center, yaw, width, height, first, depth),
                    ellipsePoint(center, yaw, width, height, second, depth),
                    alpha, lineWidth);
        }
    }

    private void drawPolygon(
            VertexConsumer lines,
            PoseStack.Pose pose,
            Vec3 center,
            double yaw,
            double width,
            double height,
            double depth,
            int sides,
            double phase,
            int alpha,
            float lineWidth
    ) {
        for (int index = 0; index < sides; index++) {
            double first = phase + Math.PI * 2.0D * index / sides;
            double second = phase + Math.PI * 2.0D * (index + 1) / sides;
            line(lines, pose,
                    ellipsePoint(center, yaw, width, height, first, depth),
                    ellipsePoint(center, yaw, width, height, second, depth),
                    alpha, lineWidth);
        }
    }

    private void drawCross(VertexConsumer lines, PoseStack.Pose pose, Vec3 center, double yaw, double width, double height, int alpha, float lineWidth) {
        line(lines, pose,
                ellipsePoint(center, yaw, 0.0D, height, -Math.PI / 2.0D, 0.0D),
                ellipsePoint(center, yaw, 0.0D, height, Math.PI / 2.0D, 0.0D),
                alpha, lineWidth);
        line(lines, pose,
                ellipsePoint(center, yaw, width, 0.0D, Math.PI, 0.0D),
                ellipsePoint(center, yaw, width, 0.0D, 0.0D, 0.0D),
                alpha, lineWidth);
    }

    private void drawSnowRune(VertexConsumer lines, PoseStack.Pose pose, Vec3 center, double yaw, double width, double height, int alpha, float lineWidth) {
        for (int index = 0; index < 3; index++) {
            double angle = index * Math.PI / 3.0D;
            Vec3 a = ellipsePoint(center, yaw, width, height, angle + Math.PI, 0.0D);
            Vec3 b = ellipsePoint(center, yaw, width, height, angle, 0.0D);
            line(lines, pose, a, b, alpha, lineWidth);
        }
    }

    private void drawCracks(VertexConsumer lines, PoseStack.Pose pose, Vec3 center, double yaw, double width, double height, int alpha) {
        Vec3 upper = ellipsePoint(center, yaw, width * 0.08D, height * 0.62D, -Math.PI / 2.0D, 0.0D);
        Vec3 mid = center.add(right(yaw).scale(width * 0.08D)).add(0.0D, height * 0.04D, 0.0D);
        Vec3 lower = ellipsePoint(center, yaw, width * 0.14D, height * 0.55D, Math.PI / 2.0D, 0.0D);
        Vec3 branch = center.add(right(yaw).scale(-width * 0.22D)).add(0.0D, height * 0.1D, 0.0D);
        Vec3 branch2 = center.add(right(yaw).scale(width * 0.18D)).add(0.0D, -height * 0.18D, 0.0D);
        line(lines, pose, upper, mid, alpha, 1.8F);
        line(lines, pose, mid, lower, alpha, 1.8F);
        line(lines, pose, mid, branch, Math.max(0, alpha - 18), 1.35F);
        line(lines, pose, lower, branch2, Math.max(0, alpha - 34), 1.2F);
    }

    private Vec3 ellipsePoint(Vec3 center, double yaw, double width, double height, double angle, double depth) {
        Vec3 right = right(yaw).scale(Math.cos(angle) * width);
        Vec3 up = new Vec3(0.0D, Math.sin(angle) * height, 0.0D);
        Vec3 normal = normal(yaw).scale(depth);
        return center.add(right).add(up).add(normal);
    }

    private Vec3 right(double yaw) {
        return new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw));
    }

    private Vec3 normal(double yaw) {
        return new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
    }

    private void quad(
            VertexConsumer surface,
            PoseStack.Pose pose,
            Vec3 first,
            Vec3 second,
            Vec3 third,
            Vec3 fourth,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        vertex(surface, pose, first, red, green, blue, alpha);
        vertex(surface, pose, second, red, green, blue, alpha);
        vertex(surface, pose, third, red, green, blue, alpha);
        vertex(surface, pose, fourth, red, green, blue, alpha);
        vertex(surface, pose, fourth, red, green, blue, alpha);
        vertex(surface, pose, third, red, green, blue, alpha);
        vertex(surface, pose, second, red, green, blue, alpha);
        vertex(surface, pose, first, red, green, blue, alpha);
    }

    private void vertex(VertexConsumer surface, PoseStack.Pose pose, Vec3 point, int red, int green, int blue, int alpha) {
        surface.addVertex(pose, (float) point.x, (float) point.y, (float) point.z)
                .setColor(red, green, blue, alpha);
    }

    private void line(VertexConsumer lines, PoseStack.Pose pose, Vec3 first, Vec3 second, int alpha, float width) {
        float nx = (float) (second.x - first.x);
        float ny = (float) (second.y - first.y);
        float nz = (float) (second.z - first.z);
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 0.0F) {
            nx /= length;
            ny /= length;
            nz /= length;
        }
        lines.addVertex(pose, (float) first.x, (float) first.y, (float) first.z)
                .setColor(FRAME_RED, FRAME_GREEN, FRAME_BLUE, alpha)
                .setNormal(pose, nx, ny, nz)
                .setLineWidth(width);
        lines.addVertex(pose, (float) second.x, (float) second.y, (float) second.z)
                .setColor(FRAME_RED, FRAME_GREEN, FRAME_BLUE, alpha)
                .setNormal(pose, nx, ny, nz)
                .setLineWidth(width);
    }

    private record Motion(Vec3 from, Vec3 to, double updatedAt, double spawnedAt) {
        private Vec3 position(double time) {
            return from.lerp(to, Math.clamp((time - updatedAt) / 2.0D, 0.0D, 1.0D));
        }
    }
}

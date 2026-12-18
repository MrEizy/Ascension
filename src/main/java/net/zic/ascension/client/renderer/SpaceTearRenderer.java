package net.zic.ascension.client.renderer;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.world.phys.Vec3;
import net.zic.ascension.client.visual.SpaceTearClientState;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.Comparator;
import java.util.List;

public enum SpaceTearRenderer {
    INSTANCE;

    private static final int MAX_RENDERED_TEARS = 8;
    private static final double MAX_VIEW_DISTANCE = 256.0D;
    // Must cover the tear and the smoke sheets around it (about 2.5 radii in space_tear.fsh).
    private static final float BOUND_SCALE = 2.6F;

    private final MappableRingBuffer[] tearUniforms = new MappableRingBuffer[MAX_RENDERED_TEARS];

    public static void renderTears(Matrix4f viewMatrix, Matrix4f projectionMatrix) {
        INSTANCE.render(viewMatrix, projectionMatrix);
    }

    private void render(Matrix4f viewMatrix, Matrix4f projectionMatrix) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            SpaceTearClientState.get().clear();
            return;
        }
        List<SpaceTearClientState.Snapshot> snapshots = SpaceTearClientState.get()
                .snapshots(minecraft.level.dimension().identifier());
        if (snapshots.isEmpty()) {
            return;
        }

        Vec3 camera = minecraft.gameRenderer.getMainCamera().position();
        FrustumIntersection frustum = new FrustumIntersection(new Matrix4f(projectionMatrix).mul(new Matrix4f(viewMatrix).setTranslation(0.0F, 0.0F, 0.0F)));
        snapshots.removeIf(snapshot -> {
            Vec3 center = snapshot.center();
            float bound = snapshot.radius() * BOUND_SCALE;
            double maxDistance = MAX_VIEW_DISTANCE + bound;
            return camera.distanceToSqr(center) > maxDistance * maxDistance || !frustum.testSphere((float) (center.x - camera.x), (float) (center.y - camera.y), (float) (center.z - camera.z), bound);
        });
        if (snapshots.isEmpty()) {
            return;
        }
        snapshots.sort(Comparator.comparingDouble(snapshot -> camera.distanceToSqr(snapshot.center())));
        int visibleCount = Math.min(snapshots.size(), MAX_RENDERED_TEARS);
        snapshots.subList(0, visibleCount).sort(
                Comparator.comparingDouble((SpaceTearClientState.Snapshot snapshot) ->
                        camera.distanceToSqr(snapshot.center())).reversed()
        );

        TextureManager textures = minecraft.getTextureManager();
        GpuSampler repeat = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
        FullscreenEffectPass.SamplerBinding endSky = new FullscreenEffectPass.SamplerBinding(
                ModRenderPipelines.END_SKY_SAMPLER,
                textures.getTexture(AbstractEndPortalRenderer.END_SKY_LOCATION).getTextureView(), repeat);
        FullscreenEffectPass.SamplerBinding endPortal = new FullscreenEffectPass.SamplerBinding(
                ModRenderPipelines.END_PORTAL_SAMPLER,
                textures.getTexture(AbstractEndPortalRenderer.END_PORTAL_LOCATION).getTextureView(), repeat);
        float portalTime = ((float) (minecraft.level.getGameTime() % 24000L)
                + minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 24000.0F;

        Matrix4f inverseView = new Matrix4f(viewMatrix).invert();
        Matrix4f inverseProjection = new Matrix4f(projectionMatrix).invert();
        float depthMode = RenderSystem.getDevice().isZZeroToOne() ? 1.0F : 0.0F;
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

        for (int index = 0; index < visibleCount; index++) {
            SpaceTearClientState.Snapshot snapshot = snapshots.get(index);
            final int slot = index;
            MappableRingBuffer buffer = tearUniforms[index];
            if (buffer == null) {
                buffer = new MappableRingBuffer(
                        () -> "Space Tear UBO " + slot,
                        GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE,
                        new Std140SizeCalculator()
                                .putMat4f()
                                .putMat4f()
                                .putVec4()
                                .putVec4()
                                .putVec4()
                                .putVec4()
                                .putVec4()
                                .get()
                );
                tearUniforms[index] = buffer;
            }
            Vec3 center = snapshot.center();
            Vec3 right = snapshot.right();
            Vec3 up = snapshot.up();
            buffer.rotate();
            try (GpuBuffer.MappedView mapped = encoder.mapBuffer(buffer.currentBuffer(), false, true)) {
                Std140Builder.intoBuffer(mapped.data())
                        .putMat4f(inverseView)
                        .putMat4f(inverseProjection)
                        .putVec4(new Vector4f((float) camera.x, (float) camera.y, (float) camera.z, depthMode))
                        .putVec4(new Vector4f((float) center.x, (float) center.y, (float) center.z, snapshot.radius()))
                        .putVec4(new Vector4f((float) right.x, (float) right.y, (float) right.z, snapshot.time()))
                        .putVec4(new Vector4f((float) up.x, (float) up.y, (float) up.z, snapshot.seed()))
                        .putVec4(new Vector4f(snapshot.rip(), 0.0F, snapshot.fade(), portalTime));
            }
            FullscreenEffectPass.drawDepthEffect(
                    encoder,
                    ModRenderPipelines.SPACE_TEAR,
                    ModRenderPipelines.SPACE_TEAR_UNIFORM,
                    buffer.currentBuffer(),
                    ModRenderPipelines.WORLD_DEPTH_SAMPLER,
                    endSky,
                    endPortal
            );
        }
    }
}
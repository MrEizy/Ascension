package net.zic.ascension.world_protection.effect.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.world_protection.effect.RestorationEffectsPayload;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID, value = Dist.CLIENT)
public final class RestorationEffectsClient {
    private static final Direction[] FACES = Direction.values();
    private static final int MAX_LIFETIME = 30;
    private static final int[] EXPIRATIONS = new int[MAX_LIFETIME + 2];
    private static ClientLevel currentLevel;
    private static int emitted;
    private static int active;
    private static int expirationIndex;
    private static int soundCooldown;

    private RestorationEffectsClient() {
    }

    @SubscribeEvent
    public static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(RestorationEffectsPayload.TYPE, RestorationEffectsClient::handle);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        syncLevel(Minecraft.getInstance().level);
        emitted = 0;
        expirationIndex = (expirationIndex + 1) % EXPIRATIONS.length;
        active -= EXPIRATIONS[expirationIndex];
        EXPIRATIONS[expirationIndex] = 0;
        if (soundCooldown > 0) {
            soundCooldown--;
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        syncLevel(null);
    }

    private static void syncLevel(ClientLevel level) {
        if (currentLevel != level) {
            currentLevel = level;
            emitted = 0;
            active = 0;
            expirationIndex = 0;
            Arrays.fill(EXPIRATIONS, 0);
            soundCooldown = 0;
        }
    }

    private static void handle(RestorationEffectsPayload payload, IPayloadContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || !level.dimension().identifier().equals(payload.dimension())) {
            return;
        }
        syncLevel(level);
        if (payload.sounds() && soundCooldown == 0) {
            playSound(minecraft, level, payload);
        }
        if (!payload.visuals()) {
            return;
        }
        int fps = minecraft.getFps();
        int budget = fps < 25 ? 4 : fps < 45 ? 12 : 24;
        int activeLimit = fps < 25 ? 48 : fps < 45 ? 144 : 336;
        switch (minecraft.options.particles().get().name()) {
            case "MINIMAL" -> {
                return;
            }
            case "DECREASED" -> {
                budget = Math.min(budget, 8);
                activeLimit = Math.min(activeLimit, 96);
            }
        }
        int remaining = Math.min(budget - emitted, activeLimit - active);
        if (remaining <= 0) {
            return;
        }
        var random = ThreadLocalRandom.current();
        var detailed = new ArrayList<VisualSample>();
        for (var sample : payload.samples()) {
            if (remaining <= 0) {
                break;
            }
            BlockPos pos = BlockPos.of(sample.position());
            if (!level.hasChunkAt(pos)) {
                continue;
            }
            BlockState state = Block.stateById(sample.stateId());
            if (state.isAir()) {
                continue;
            }
            Direction face = exposedFace(level, pos, random.nextInt(FACES.length));
            if (face == null) {
                continue;
            }
            double distance = minecraft.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            var visual = new VisualSample(pos, state, face, distance);
            emit(minecraft, level, visual);
            remaining--;
            if (fps >= 45 && distance <= 24.0 * 24.0) {
                detailed.add(visual);
            }
        }
        for (var visual : detailed) {
            if (remaining <= 0) {
                break;
            }
            emit(minecraft, level, visual);
            remaining--;
        }
    }

    private static void emit(Minecraft minecraft, ClientLevel level, VisualSample visual) {
        var random = ThreadLocalRandom.current();
        boolean distant = visual.distance() > 64.0 * 64.0;
        boolean nearby = visual.distance() <= 24.0 * 24.0;
        Direction face = visual.face();
        Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
        Vec3 tangent = new Vec3(normal.x == 0 ? random.nextDouble(-0.32, 0.32) : 0,
                normal.y == 0 ? random.nextDouble(-0.32, 0.32) : 0,
                normal.z == 0 ? random.nextDouble(-0.32, 0.32) : 0);
        Vec3 target = Vec3.atCenterOf(visual.pos()).add(normal.scale(0.53)).add(tangent);
        Vec3 origin = target.add(normal.scale(random.nextDouble(nearby ? 0.65 : 1.0, distant ? 2.8 : 1.8)))
                .add(tangent.scale(distant ? 3.0 : 2.0));
        int duration = random.nextInt(distant ? 22 : 15, distant ? MAX_LIFETIME + 1 : 25);
        float size = (float) random.nextDouble(nearby ? 0.12 : distant ? 0.34 : 0.22,
                nearby ? 0.26 : distant ? 0.55 : 0.38);
        minecraft.particleEngine.add(new RestorationFragmentParticle(level, visual.pos(), visual.state(), origin, target,
                duration, size, (float) random.nextDouble(-2.0, 2.0)));
        emitted++;
        active++;
        EXPIRATIONS[(expirationIndex + duration + 1) % EXPIRATIONS.length]++;
    }

    private static void playSound(Minecraft minecraft, ClientLevel level, RestorationEffectsPayload payload) {
        var random = ThreadLocalRandom.current();
        RestorationEffectsPayload.Sample selected = null;
        int count = 0;
        for (var sample : payload.samples()) {
            BlockPos pos = BlockPos.of(sample.position());
            if (level.hasChunkAt(pos) && !Block.stateById(sample.stateId()).isAir()
                    && minecraft.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 16.0 * 16.0
                    && random.nextInt(++count) == 0) {
                selected = sample;
            }
        }
        if (selected != null) {
            Vec3 center = Vec3.atCenterOf(BlockPos.of(selected.position()));
            BlockState state = Block.stateById(selected.stateId());
            level.playLocalSound(center.x, center.y, center.z, state.getSoundType().getPlaceSound(),
                    SoundSource.BLOCKS, 0.45F, 0.7F + random.nextFloat() * 0.15F, false);
            soundCooldown = 8;
        }
    }

    private static Direction exposedFace(ClientLevel level, BlockPos pos, int offset) {
        for (int i = 0; i < FACES.length; i++) {
            Direction face = FACES[(i + offset) % FACES.length];
            BlockPos neighbour = pos.relative(face);
            if (level.hasChunkAt(neighbour) && !level.getBlockState(neighbour).isSolid()) {
                return face;
            }
        }
        return null;
    }

    private record VisualSample(BlockPos pos, BlockState state, Direction face, double distance) {
    }
}

package net.zic.ascension.world_protection.effect;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;
import net.zic.ascension.world_protection.snapshot.BlockSnapshot;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class RestorationEffects {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int CELL_SLOTS = 128;
    private static final int CELL_SHIFT = 3;
    private static final int CANDIDATES_PER_CELL = 2;
    private static final double VIEW_RANGE_SQUARED = 128.0 * 128.0;
    private static final double SOUND_RANGE_SQUARED = 16.0 * 16.0;
    private static final Direction[] FACES = Direction.values();
    private final boolean visuals = WorldProtectionConfig.RESTORATION_VISUALS.get();
    private final boolean sounds = WorldProtectionConfig.RESTORATION_SOUNDS.get();
    private final Map<ServerLevel, Samples> levels = new IdentityHashMap<>();
    private boolean failed;

    public void record(BlockSnapshot snapshot) {
        if (failed || (!visuals && !sounds) || snapshot.originalState().isAir()) {
            return;
        }
        try {
            ServerLevel level = snapshot.level();
            if (level.players().isEmpty()) {
                return;
            }
            Samples samples = levels.computeIfAbsent(level, ignored -> new Samples());
            BlockPos pos = snapshot.position();
            int cell = samples.cell(pos);
            int seen = ++samples.seen[cell];
            int index = seen <= CANDIDATES_PER_CELL ? seen - 1 : ThreadLocalRandom.current().nextInt(seen);
            if (index < CANDIDATES_PER_CELL) {
                samples.entries[cell * CANDIDATES_PER_CELL + index] = new RestorationEffectsPayload.Sample(
                        snapshot.packedPosition(), Block.getId(snapshot.originalState()));
            }
        } catch (RuntimeException exception) {
            failed = true;
            LOGGER.warn("Could not sample WSPE restoration effects", exception);
        }
    }

    public void flush() {
        try {
            if (failed) {
                return;
            }
            for (var entry : levels.entrySet()) {
                ServerLevel level = entry.getKey();
                List<RestorationEffectsPayload.Sample> exposed = entry.getValue().exposed(level);
                if (exposed.isEmpty()) {
                    continue;
                }
                for (ServerPlayer player : level.players()) {
                    send(level, player, exposed);
                }
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not send WSPE restoration effects", exception);
        } finally {
            levels.clear();
        }
    }

    private void send(ServerLevel level, ServerPlayer player, List<RestorationEffectsPayload.Sample> exposed) {
        List<RestorationEffectsPayload.Sample> nearby = new ArrayList<>(RestorationEffectsPayload.MAX_SAMPLES);
        RestorationEffectsPayload.Sample audio = null;
        int audible = 0;
        var random = ThreadLocalRandom.current();
        for (var sample : exposed) {
            double distance = distanceSquared(player, sample);
            if (visuals && distance <= VIEW_RANGE_SQUARED && nearby.size() < RestorationEffectsPayload.MAX_SAMPLES) {
                nearby.add(sample);
            }
            if (sounds && distance <= SOUND_RANGE_SQUARED && random.nextInt(++audible) == 0) {
                audio = sample;
            }
        }
        if (audio != null && nearby.size() == RestorationEffectsPayload.MAX_SAMPLES) {
            nearby.removeLast();
        }
        if (!nearby.isEmpty()) {
            PacketDistributor.sendToPlayer(player, new RestorationEffectsPayload(level.dimension().identifier(),
                    true, false, nearby));
        }
        if (audio != null) {
            PacketDistributor.sendToPlayer(player, new RestorationEffectsPayload(level.dimension().identifier(),
                    false, true, List.of(audio)));
        }
    }

    private static double distanceSquared(ServerPlayer player, RestorationEffectsPayload.Sample sample) {
        BlockPos pos = BlockPos.of(sample.position());
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    private static boolean exposed(ServerLevel level, BlockPos pos) {
        for (Direction face : FACES) {
            BlockPos neighbour = pos.relative(face);
            var chunk = level.getChunkSource().getChunkNow(neighbour.getX() >> 4, neighbour.getZ() >> 4);
            if (chunk != null && !chunk.getBlockState(neighbour).isSolid()) {
                return true;
            }
        }
        return false;
    }

    private static final class Samples {
        private final int[] seen = new int[CELL_SLOTS];
        private final RestorationEffectsPayload.Sample[] entries =
                new RestorationEffectsPayload.Sample[CELL_SLOTS * CANDIDATES_PER_CELL];
        private final long salt = ThreadLocalRandom.current().nextLong();

        private int cell(BlockPos pos) {
            long hash = salt ^ ((long) (pos.getX() >> CELL_SHIFT) * 0x9E3779B97F4A7C15L)
                    ^ ((long) (pos.getY() >> CELL_SHIFT) * 0xC2B2AE3D27D4EB4FL)
                    ^ ((long) (pos.getZ() >> CELL_SHIFT) * 0x165667B19E3779F9L);
            hash ^= hash >>> 33;
            hash *= 0xff51afd7ed558ccdL;
            hash ^= hash >>> 33;
            return (int) hash & (CELL_SLOTS - 1);
        }

        private List<RestorationEffectsPayload.Sample> exposed(ServerLevel level) {
            var random = ThreadLocalRandom.current();
            int start = random.nextInt(CELL_SLOTS);
            int stride = random.nextInt(CELL_SLOTS) | 1;
            List<RestorationEffectsPayload.Sample> first = new ArrayList<>(CELL_SLOTS);
            List<RestorationEffectsPayload.Sample> extra = new ArrayList<>(CELL_SLOTS);
            for (int i = 0; i < CELL_SLOTS; i++) {
                int cell = ((start + i * stride) & (CELL_SLOTS - 1)) * CANDIDATES_PER_CELL;
                boolean found = false;
                for (int j = 0; j < CANDIDATES_PER_CELL; j++) {
                    var sample = entries[cell + j];
                    if (sample != null && RestorationEffects.exposed(level, BlockPos.of(sample.position()))) {
                        (found ? extra : first).add(sample);
                        found = true;
                    }
                }
            }
            first.addAll(extra);
            return first;
        }
    }
}

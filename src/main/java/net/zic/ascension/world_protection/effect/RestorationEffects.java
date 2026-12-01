package net.zic.ascension.world_protection.effect;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;
import net.zic.ascension.world_protection.snapshot.BlockSnapshot;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class RestorationEffects {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int LEVEL_SAMPLE_LIMIT = 96;
    private static final double VIEW_RANGE_SQUARED = 48.0 * 48.0;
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
            int seen = ++samples.seen;
            int index = seen <= LEVEL_SAMPLE_LIMIT ? seen - 1 : ThreadLocalRandom.current().nextInt(seen);
            if (index < LEVEL_SAMPLE_LIMIT) {
                var sample = new RestorationEffectsPayload.Sample(snapshot.packedPosition(), Block.getId(snapshot.originalState()));
                if (index < samples.entries.size()) {
                    samples.entries.set(index, sample);
                } else {
                    samples.entries.add(sample);
                }
            }
        } catch (RuntimeException exception) {
            failed = true;
            LOGGER.warn("Could not sample WSPE restoration effects", exception);
        }
    }

    public void flush() {
        if (failed) {
            return;
        }
        try {
            for (var entry : levels.entrySet()) {
                ServerLevel level = entry.getKey();
                for (ServerPlayer player : level.players()) {
                    List<RestorationEffectsPayload.Sample> nearby = new ArrayList<>();
                    for (var sample : entry.getValue().entries) {
                        if (distanceSquared(player, sample) <= VIEW_RANGE_SQUARED) {
                            nearby.add(sample);
                        }
                    }
                    if (nearby.isEmpty()) {
                        continue;
                    }
                    nearby.sort(Comparator.comparingDouble(sample -> distanceSquared(player, sample)));
                    int count = Math.min(nearby.size(), RestorationEffectsPayload.MAX_SAMPLES);
                    PacketDistributor.sendToPlayer(player, new RestorationEffectsPayload(level.dimension().identifier(),
                            visuals, sounds, nearby.subList(0, count)));
                }
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not send WSPE restoration effects", exception);
        } finally {
            levels.clear();
        }
    }

    private static double distanceSquared(ServerPlayer player, RestorationEffectsPayload.Sample sample) {
        BlockPos pos = BlockPos.of(sample.position());
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    private static final class Samples {
        private int seen;
        private final List<RestorationEffectsPayload.Sample> entries = new ArrayList<>(LEVEL_SAMPLE_LIMIT);
    }
}

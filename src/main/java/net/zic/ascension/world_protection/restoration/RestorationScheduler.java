package net.zic.ascension.world_protection.restoration;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.zic.ascension.world_protection.snapshot.BlockSnapshot;
import net.zic.ascension.world_protection.snapshot.SnapshotStore;
import org.slf4j.Logger;

public final class RestorationScheduler {
    private static final int UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long RETRY_DELAY_TICKS = 20L;
    private static final long ERROR_RETRY_DELAY_TICKS = 200L;

    private RestorationScheduler() {
    }

    public static void tick(SnapshotStore snapshots, long tick, int budget) {
        boolean measuring = snapshots.isBenchmarking();
        long start = measuring ? System.nanoTime() : 0;
        int attempts = 0, restored = 0, discarded = 0, retried = 0;
        for (int i = 0; i < budget; i++) {
            BlockSnapshot snapshot = snapshots.nextDue(tick);
            if (snapshot == null) {
                break;
            }
            attempts++;
            try {
                switch (restore(snapshots, snapshot, tick)) {
                    case RESTORED -> restored++;
                    case DISCARDED -> discarded++;
                    case RETRIED -> retried++;
                }
            } catch (RuntimeException exception) {
                LOGGER.error("Failed to restore temporary world modification at {} in {}", snapshot.position(),
                        snapshot.level().dimension(), exception);
                snapshots.reschedule(snapshot, tick + ERROR_RETRY_DELAY_TICKS);
                retried++;
            }
        }
        if (measuring && attempts != 0) {
            snapshots.recordRestoration(attempts, restored, discarded, retried, System.nanoTime() - start);
        }
    }

    private static Outcome restore(SnapshotStore snapshots, BlockSnapshot snapshot, long tick) {
        ServerLevel level = snapshot.level();
        var position = snapshot.position();
        if (!level.hasChunkAt(position)) {
            snapshots.reschedule(snapshot, tick + RETRY_DELAY_TICKS);
            return Outcome.RETRIED;
        }
        var current = level.getBlockState(position);
        if (!current.equals(snapshot.temporaryState()) || current.equals(snapshot.originalState())) {
            snapshots.remove(snapshot);
            return Outcome.DISCARDED;
        }
        if (level.getBlockEntity(position) != null) {
            snapshots.remove(snapshot);
            return Outcome.DISCARDED;
        }
        if (level.setBlock(position, snapshot.originalState(), UPDATE_FLAGS)
                && level.getBlockState(position).equals(snapshot.originalState())) {
            snapshots.remove(snapshot);
            return Outcome.RESTORED;
        }
        snapshots.reschedule(snapshot, tick + RETRY_DELAY_TICKS);
        return Outcome.RETRIED;
    }

    private enum Outcome {
        RESTORED, DISCARDED, RETRIED
    }
}

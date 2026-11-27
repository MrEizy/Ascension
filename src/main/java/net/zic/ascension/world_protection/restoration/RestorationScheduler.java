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
        for (int i = 0; i < budget; i++) {
            BlockSnapshot snapshot = snapshots.nextDue(tick);
            if (snapshot == null) {
                return;
            }
            try {
                restore(snapshots, snapshot, tick);
            } catch (RuntimeException exception) {
                LOGGER.error("Failed to restore temporary world modification at {} in {}", snapshot.position(),
                        snapshot.level().dimension(), exception);
                snapshots.put(snapshot.reschedule(tick + ERROR_RETRY_DELAY_TICKS));
            }
        }
    }

    private static void restore(SnapshotStore snapshots, BlockSnapshot snapshot, long tick) {
        ServerLevel level = snapshot.level();
        var position = snapshot.position();
        if (!level.hasChunkAt(position)) {
            snapshots.put(snapshot.reschedule(tick + RETRY_DELAY_TICKS));
            return;
        }
        var current = level.getBlockState(position);
        if (!current.equals(snapshot.temporaryState()) || current.equals(snapshot.originalState())) {
            snapshots.remove(snapshot);
            return;
        }
        if (level.getBlockEntity(position) != null) {
            snapshots.remove(snapshot);
            return;
        }
        if (level.setBlock(position, snapshot.originalState(), UPDATE_FLAGS)
                && level.getBlockState(position).equals(snapshot.originalState())) {
            snapshots.remove(snapshot);
        } else {
            snapshots.put(snapshot.reschedule(tick + RETRY_DELAY_TICKS));
        }
    }
}

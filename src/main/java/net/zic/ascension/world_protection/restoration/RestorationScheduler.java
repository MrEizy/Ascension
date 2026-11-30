package net.zic.ascension.world_protection.restoration;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.zic.ascension.world_protection.snapshot.BlockSnapshot;
import net.zic.ascension.world_protection.snapshot.SnapshotStore;
import net.zic.ascension.world_protection.storage.WorldProtectionStorage;
import org.slf4j.Logger;

public final class RestorationScheduler {
    private static final int UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long RETRY_DELAY_TICKS = 20L;
    private static final long ERROR_RETRY_DELAY_TICKS = 200L;

    private RestorationScheduler() {
    }

    public static void tick(SnapshotStore snapshots, long tick, int budget) {
        snapshots.beginTick(tick);
        boolean measuring = snapshots.isBenchmarking();
        long start = measuring ? System.nanoTime() : 0;
        int attempts = 0, restored = 0, alreadyRestored = 0, stateConflicts = 0;
        int blockEntityConflicts = 0, unloadedChunks = 0, retried = 0;
        for (int i = 0; i < budget; i++) {
            BlockSnapshot snapshot = snapshots.nextDue(tick);
            if (snapshot == null) {
                break;
            }
            attempts++;
            try {
                switch (restore(snapshots, snapshot, tick)) {
                    case RESTORED -> restored++;
                    case ALREADY_RESTORED -> alreadyRestored++;
                    case STATE_CONFLICT -> stateConflicts++;
                    case BLOCK_ENTITY_CONFLICT -> blockEntityConflicts++;
                    case UNLOADED_CHUNK -> unloadedChunks++;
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
            snapshots.recordRestoration(attempts, restored, alreadyRestored, stateConflicts,
                    blockEntityConflicts, unloadedChunks, retried, System.nanoTime() - start);
        }
    }

    private static Outcome restore(SnapshotStore snapshots, BlockSnapshot snapshot, long tick) {
        ServerLevel level = snapshot.level();
        var position = snapshot.position();
        var chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
        if (chunk == null) {
            snapshots.suspend(snapshot);
            return Outcome.UNLOADED_CHUNK;
        }
        var current = level.getBlockState(position);
        if (current.equals(snapshot.originalState())) {
            WorldProtectionStorage.remove(chunk, snapshot.packedPosition());
            snapshots.remove(snapshot);
            return Outcome.ALREADY_RESTORED;
        }
        if (level.getBlockEntity(position) != null || current.hasBlockEntity()) {
            WorldProtectionStorage.remove(chunk, snapshot.packedPosition());
            snapshots.remove(snapshot);
            return Outcome.BLOCK_ENTITY_CONFLICT;
        }
        if (!current.equals(snapshot.temporaryState())) {
            WorldProtectionStorage.remove(chunk, snapshot.packedPosition());
            snapshots.remove(snapshot);
            return Outcome.STATE_CONFLICT;
        }
        if (level.setBlock(position, snapshot.originalState(), UPDATE_FLAGS)
                && level.getBlockState(position).equals(snapshot.originalState())) {
            WorldProtectionStorage.remove(chunk, snapshot.packedPosition());
            snapshots.remove(snapshot);
            return Outcome.RESTORED;
        }
        snapshots.reschedule(snapshot, tick + RETRY_DELAY_TICKS);
        return Outcome.RETRIED;
    }

    private enum Outcome {
        RESTORED, ALREADY_RESTORED, STATE_CONFLICT, BLOCK_ENTITY_CONFLICT, UNLOADED_CHUNK, RETRIED
    }
}

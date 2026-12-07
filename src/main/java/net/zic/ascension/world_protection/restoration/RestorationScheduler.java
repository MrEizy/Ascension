package net.zic.ascension.world_protection.restoration;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.zic.ascension.world_protection.snapshot.BlockSnapshot;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;
import net.zic.ascension.world_protection.performance.AdaptiveBudget;
import net.zic.ascension.world_protection.snapshot.SnapshotStore;
import net.zic.ascension.world_protection.storage.WorldProtectionStorage;
import net.zic.ascension.world_protection.storage.ChunkRestorationData;
import net.minecraft.world.level.chunk.LevelChunk;
import net.zic.ascension.world_protection.effect.RestorationEffects;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;
import net.zic.ascension.world_protection.protection.ProtectionRules;

import java.util.Optional;
import org.slf4j.Logger;

public final class RestorationScheduler {
    private static final int UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long RETRY_DELAY_TICKS = 20L;
    private static final long ERROR_RETRY_DELAY_TICKS = 200L;

    private RestorationScheduler() {
    }

    public static void tick(SnapshotStore snapshots, long tick, long budgetNanos) {
        if (budgetNanos <= 0) {
            return;
        }
        long start = System.nanoTime();
        snapshots.beginTick(tick);
        var occupancy = new RestorationOccupancy();
        var effects = new RestorationEffects();
        int attempts = 0, restored = 0, alreadyRestored = 0, stateConflicts = 0;
        int blockEntityConflicts = 0, unloadedChunks = 0, retried = 0, flowingFluidRestored = 0;
        int supportDeferred = 0, supportConflicts = 0, entityDeferred = 0;
        for (int i = 0; i < AdaptiveBudget.MAX_ATTEMPTS; i++) {
            if (i != 0 && System.nanoTime() - start >= budgetNanos) {
                break;
            }
            BlockSnapshot snapshot = snapshots.nextDue(tick);
            if (snapshot == null) {
                break;
            }
            attempts++;
            try {
                switch (restore(snapshots, snapshot, tick, occupancy)) {
                    case RESTORED -> {
                        restored++;
                        effects.record(snapshot);
                    }
                    case FLOWING_FLUID_RESTORED -> {
                        restored++;
                        flowingFluidRestored++;
                        effects.record(snapshot);
                    }
                    case ALREADY_RESTORED -> alreadyRestored++;
                    case STATE_CONFLICT, STALE_RECORD -> stateConflicts++;
                    case BLOCK_ENTITY_CONFLICT -> blockEntityConflicts++;
                    case UNLOADED_CHUNK -> unloadedChunks++;
                    case RETRIED -> retried++;
                    case SUPPORT_DEFERRED -> supportDeferred++;
                    case ENTITY_DEFERRED -> {
                        retried++;
                        entityDeferred++;
                    }
                    case SUPPORT_CONFLICT -> {
                        supportConflicts++;
                        stateConflicts++;
                    }
                }
            } catch (RuntimeException exception) {
                LOGGER.error("Failed to restore temporary world modification at {} in {}", snapshot.position(),
                        snapshot.level().dimension(), exception);
                try {
                    retry(snapshots, snapshot, tick + ERROR_RETRY_DELAY_TICKS);
                } catch (RuntimeException retryException) {
                    LOGGER.error("Failed to persist WSPE restoration retry at {}", snapshot.position(), retryException);
                }
                retried++;
            }
        }
        effects.flush();
        if (attempts != 0) {
            snapshots.recordRestoration(attempts, restored, alreadyRestored, stateConflicts,
                    blockEntityConflicts, unloadedChunks, retried, flowingFluidRestored,
                    supportDeferred, supportConflicts, entityDeferred, System.nanoTime() - start);
        }
    }

    private static Outcome restore(SnapshotStore snapshots, BlockSnapshot snapshot, long tick,
                                   RestorationOccupancy occupancy) {
        ServerLevel level = snapshot.level();
        var position = snapshot.position();
        var chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
        if (chunk == null) {
            snapshots.suspend(snapshot);
            return Outcome.UNLOADED_CHUNK;
        }
        var data = WorldProtectionStorage.existing(chunk);
        var record = data == null || !data.isReadable() ? null : data.get(snapshot.packedPosition());
        if (record == null || record.conflicted()) {
            snapshots.remove(snapshot);
            return Outcome.STALE_RECORD;
        }
        if (!record.originalState().equals(snapshot.originalState())
                || !record.temporaryState().equals(snapshot.temporaryState())
                || record.restoreAt() != snapshot.restoreAt()) {
            data.markUnhydrated();
            WorldProtectionEngine.onChunkLoad(level, chunk);
            return Outcome.STALE_RECORD;
        }
        var current = level.getBlockState(position);
        if (current.equals(snapshot.originalState())) {
            WorldProtectionStorage.remove(chunk, snapshot.packedPosition());
            snapshots.remove(snapshot);
            resumeFluids(level, position, snapshot);
            return Outcome.ALREADY_RESTORED;
        }
        if (level.getBlockEntity(position) != null || current.hasBlockEntity()) {
            retainConflict(snapshots, snapshot, chunk);
            logConflict(snapshots, snapshot, current, true, "block_entity");
            return Outcome.BLOCK_ENTITY_CONFLICT;
        }
        boolean mismatch = !current.equals(snapshot.temporaryState());
        boolean flowingFluid = mismatch && RestorationConflictPolicy.canRestoreThroughFlow(
                snapshot.originalState(), snapshot.temporaryState(), current,
                WorldProtectionConfig.PROTECT_PENDING_BLOCKS.get());
        if (mismatch && !flowingFluid) {
            retainConflict(snapshots, snapshot, chunk);
            logConflict(snapshots, snapshot, current, false, "state");
            return Outcome.STATE_CONFLICT;
        }
        var support = RestorationSupportPolicy.evaluate(snapshots, snapshot, chunk, position, tick);
        if (support.unsupported()) {
            retainConflict(snapshots, snapshot, chunk);
            logConflict(snapshots, snapshot, current, false, "unsupported");
            return Outcome.SUPPORT_CONFLICT;
        }
        if (support.retryAt() >= 0L) {
            retry(snapshots, snapshot, support.retryAt());
            return Outcome.SUPPORT_DEFERRED;
        }
        if (occupancy.blocked(level, position, snapshot.originalState())) {
            retry(snapshots, snapshot, tick + 40L);
            return Outcome.ENTITY_DEFERRED;
        }
        if (!current.isAir() && ProtectionRules.hasInventory(level, position)) {
            retainConflict(snapshots, snapshot, chunk);
            logConflict(snapshots, snapshot, current, true, "inventory");
            return Outcome.BLOCK_ENTITY_CONFLICT;
        }
        if (level.setBlock(position, snapshot.originalState(), UPDATE_FLAGS)
                && level.getBlockState(position).equals(snapshot.originalState())) {
            WorldProtectionStorage.remove(chunk, snapshot.packedPosition());
            snapshots.remove(snapshot);
            resumeFluids(level, position, snapshot);
            return flowingFluid ? Outcome.FLOWING_FLUID_RESTORED : Outcome.RESTORED;
        }
        retry(snapshots, snapshot, tick + RETRY_DELAY_TICKS);
        return Outcome.RETRIED;
    }

    private static void resumeFluids(ServerLevel level, BlockPos position, BlockSnapshot snapshot) {
        if (snapshot.originalState().getFluidState().isEmpty() && snapshot.temporaryState().getFluidState().isEmpty()) return;
        scheduleFluid(level, position);
        for (Direction direction : Direction.values()) scheduleFluid(level, position.relative(direction));
    }

    private static void scheduleFluid(ServerLevel level, BlockPos position) {
        if (!level.isInWorldBounds(position)) return;
        var chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
        if (chunk == null) return;
        var fluid = chunk.getBlockState(position).getFluidState();
        if (!fluid.isEmpty()) level.scheduleTick(position, fluid.getType(), fluid.getType().getTickDelay(level));
    }

    private static void retainConflict(SnapshotStore snapshots, BlockSnapshot snapshot, LevelChunk chunk) {
        WorldProtectionStorage.put(chunk, new ChunkRestorationData.SavedBlock(snapshot.packedPosition(),
                snapshot.originalState(), snapshot.temporaryState(), snapshot.restoreAt(), Optional.empty(), 0L, true));
        snapshots.remove(snapshot);
    }

    private static void logConflict(SnapshotStore snapshots, BlockSnapshot snapshot,
                                    net.minecraft.world.level.block.state.BlockState current, boolean blockEntity, String reason) {
        if (snapshots.shouldLogConflict(blockEntity)) {
            LOGGER.warn("WSPE conflict | reason={} | dimension={} | pos={} | original={} | expected={} | encountered={}",
                    reason, snapshot.level().dimension(), snapshot.position(),
                    snapshot.originalState(), snapshot.temporaryState(), current);
        }
    }

    private static void retry(SnapshotStore snapshots, BlockSnapshot snapshot, long deadline) {
        snapshots.reschedule(snapshot, deadline);
        BlockSnapshot updated = snapshots.peek(snapshot.level(), snapshot.packedPosition());
        var pos = snapshot.position();
        var chunk = snapshot.level().getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (updated != null && chunk != null) {
            WorldProtectionStorage.put(chunk, updated);
        }
    }

    private enum Outcome {
        RESTORED, FLOWING_FLUID_RESTORED, ALREADY_RESTORED, STATE_CONFLICT, BLOCK_ENTITY_CONFLICT, UNLOADED_CHUNK, RETRIED, SUPPORT_DEFERRED, SUPPORT_CONFLICT, ENTITY_DEFERRED, STALE_RECORD
    }
}

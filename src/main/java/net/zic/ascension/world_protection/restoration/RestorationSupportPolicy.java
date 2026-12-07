package net.zic.ascension.world_protection.restoration;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.zic.ascension.world_protection.snapshot.BlockSnapshot;
import net.zic.ascension.world_protection.snapshot.SnapshotStore;

final class RestorationSupportPolicy {
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int MAX_SUPPORT_WAITS = 12;
    private static final long RETRY_TICKS = 20L;

    private RestorationSupportPolicy() {
    }

    static Decision evaluate(SnapshotStore snapshots, BlockSnapshot snapshot, LevelChunk chunk,
                             BlockPos position, long tick) {
        var original = snapshot.originalState();
        var level = snapshot.level();
        boolean gravity = original.getBlock() instanceof FallingBlock;
        if (!gravity && (original.isAir() || original.isSolid() || original.getBlock() instanceof LiquidBlock)) {
            return Decision.READY;
        }
        if (gravity) {
            BlockPos below = position.below();
            if (!level.isInWorldBounds(below)) {
                return Decision.UNSUPPORTED;
            }
            var current = chunk.getBlockState(below);
            if (!FallingBlock.isFree(current)) {
                return Decision.READY;
            }
            BlockSnapshot support = snapshots.peek(level, below.asLong());
            if (support != null && !FallingBlock.isFree(support.originalState())) {
                return new Decision(Math.max(tick + RETRY_TICKS, support.restoreAt()), false);
            }
            return boundedWait(snapshot, tick + RETRY_TICKS);
        }
        long earliest = Long.MAX_VALUE;
        for (Direction direction : DIRECTIONS) {
            BlockPos neighbour = position.relative(direction);
            if (!level.isInWorldBounds(neighbour)) {
                continue;
            }
            var neighbourChunk = level.getChunkSource().getChunkNow(neighbour.getX() >> 4, neighbour.getZ() >> 4);
            if (neighbourChunk == null) {
                return boundedWait(snapshot, tick + RETRY_TICKS);
            }
            BlockSnapshot support = snapshots.peek(level, neighbour.asLong());
            if (support != null && !support.originalState().isAir()
                    && !support.originalState().equals(neighbourChunk.getBlockState(neighbour))) {
                earliest = Math.min(earliest, support.restoreAt());
            }
        }
        if (original.canSurvive(level, position)) {
            return Decision.READY;
        }
        return boundedWait(snapshot, earliest == Long.MAX_VALUE ? tick + RETRY_TICKS
                : Math.max(tick + RETRY_TICKS, earliest));
    }

    private static Decision boundedWait(BlockSnapshot snapshot, long retryAt) {
        if (snapshot.supportWaits() >= MAX_SUPPORT_WAITS) {
            return Decision.UNSUPPORTED;
        }
        snapshot.recordSupportWait();
        return new Decision(retryAt, false);
    }

    record Decision(long retryAt, boolean unsupported) {
        static final Decision READY = new Decision(-1L, false);
        static final Decision UNSUPPORTED = new Decision(-1L, true);
    }
}

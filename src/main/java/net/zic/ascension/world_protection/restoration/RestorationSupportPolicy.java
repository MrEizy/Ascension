package net.zic.ascension.world_protection.restoration;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.zic.ascension.world_protection.snapshot.BlockSnapshot;
import net.zic.ascension.world_protection.snapshot.SnapshotStore;

final class RestorationSupportPolicy {
    private RestorationSupportPolicy() {
    }

    static Decision evaluate(SnapshotStore snapshots, BlockSnapshot snapshot, LevelChunk chunk,
                             BlockPos position, boolean progressive, long tick) {
        var original = snapshot.originalState();
        boolean gravity = original.getBlock() instanceof FallingBlock;
        if (!gravity && (!progressive || original.isAir() || original.isSolid())) {
            return Decision.READY;
        }
        BlockPos below = position.below();
        if (!snapshot.level().isInWorldBounds(below)) {
            return gravity ? Decision.UNSUPPORTED : Decision.READY;
        }
        var currentSupport = chunk.getBlockState(below);
        if (gravity && !FallingBlock.isFree(currentSupport)) {
            return Decision.READY;
        }
        BlockSnapshot support = snapshots.peek(snapshot.level(), below.asLong());
        if (support != null && !support.originalState().equals(currentSupport)
                && !support.originalState().isAir()
                && (!gravity || !FallingBlock.isFree(support.originalState()))) {
            return new Decision(Math.max(tick + 5L, support.restoreAt()), false);
        }
        return gravity ? Decision.UNSUPPORTED : Decision.READY;
    }

    record Decision(long retryAt, boolean unsupported) {
        static final Decision READY = new Decision(-1L, false);
        static final Decision UNSUPPORTED = new Decision(-1L, true);
    }
}

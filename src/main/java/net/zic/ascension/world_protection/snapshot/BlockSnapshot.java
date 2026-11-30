package net.zic.ascension.world_protection.snapshot;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.world_protection.storage.RestorationRecord;

public final class BlockSnapshot implements RestorationRecord {
    final SnapshotStore.ChunkQueue chunk;
    private final long packedPosition;
    private final BlockState originalState;
    private final BlockState temporaryState;
    private final long restoreAt;
    BlockSnapshot previous;
    BlockSnapshot next;
    SnapshotStore.DeadlineBucket bucket;

    BlockSnapshot(SnapshotStore.ChunkQueue chunk, long packedPosition, BlockState originalState,
                  BlockState temporaryState, long restoreAt) {
        this.chunk = chunk;
        this.packedPosition = packedPosition;
        this.originalState = originalState;
        this.temporaryState = temporaryState;
        this.restoreAt = restoreAt;
    }

    public ServerLevel level() {
        return chunk.dimension.level;
    }

    public long packedPosition() {
        return packedPosition;
    }

    public BlockPos position() {
        return BlockPos.of(packedPosition);
    }

    public BlockState originalState() {
        return originalState;
    }

    public BlockState temporaryState() {
        return temporaryState;
    }

    public long restoreAt() {
        return restoreAt;
    }
}

package net.zic.ascension.world_protection.snapshot;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public record BlockSnapshot(
        ServerLevel level,
        BlockPos position,
        BlockState originalState,
        BlockState temporaryState,
        long restoreAt
) {
    public BlockSnapshot {
        position = position.immutable();
    }

    public BlockSnapshot reschedule(long restoreAt) {
        return new BlockSnapshot(level, position, originalState, temporaryState, restoreAt);
    }
}

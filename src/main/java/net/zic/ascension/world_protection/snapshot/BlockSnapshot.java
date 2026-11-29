package net.zic.ascension.world_protection.snapshot;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public record BlockSnapshot(
        ServerLevel level,
        long packedPosition,
        BlockState originalState,
        BlockState temporaryState,
        long restoreAt,
        long sequence
) {
    public BlockPos position() {
        return BlockPos.of(packedPosition);
    }
}

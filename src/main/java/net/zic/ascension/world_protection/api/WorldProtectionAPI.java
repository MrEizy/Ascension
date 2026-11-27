package net.zic.ascension.world_protection.api;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;

import java.util.List;
import java.util.concurrent.CompletionStage;

public final class WorldProtectionAPI {
    public static final long DEFAULT_RESTORATION_DELAY_TICKS = 2400L;

    private WorldProtectionAPI() {
    }

    public static CompletionStage<WorldModificationResult> destroy(ServerLevel level, Identifier source,
                                                                    BlockPos position, long delayTicks) {
        return replace(level, source, position, Blocks.AIR.defaultBlockState(), delayTicks);
    }

    public static CompletionStage<WorldModificationResult> destroy(ServerLevel level, Identifier source,
                                                                    Iterable<BlockPos> positions, long delayTicks) {
        return replace(level, source, positions, Blocks.AIR.defaultBlockState(), delayTicks);
    }

    public static CompletionStage<WorldModificationResult> replace(ServerLevel level, Identifier source,
                                                                    BlockPos position, BlockState replacement,
                                                                    long delayTicks) {
        return replace(level, source, List.of(position.immutable()), replacement, delayTicks);
    }

    public static CompletionStage<WorldModificationResult> replace(ServerLevel level, Identifier source,
                                                                    Iterable<BlockPos> positions, BlockState replacement,
                                                                    long delayTicks) {
        return modify(level, new WorldModificationRequest(source, positions, replacement, delayTicks));
    }

    public static CompletionStage<WorldModificationResult> modify(ServerLevel level, WorldModificationRequest request) {
        return WorldProtectionEngine.submit(level, request);
    }

    public static boolean isPending(ServerLevel level, BlockPos position) {
        return WorldProtectionEngine.isPending(level, position);
    }
}

package net.zic.ascension.world_protection.api;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;

public final class WorldProtectionAPI {
    public static final long DEFAULT_RESTORATION_DELAY_TICKS = WorldProtectionConfig.DEFAULT_RESTORATION_DELAY_TICKS;

    private WorldProtectionAPI() {
    }

    public static ModificationTicket beginModification(ServerLevel level, Identifier source, BlockPos position,
                                                        BlockState expectedState, long delayTicks) {
        return WorldProtectionEngine.beginModification(level, source, position, expectedState, delayTicks);
    }

    public static ModificationTicket beginModification(ServerLevel level, Identifier source, BlockPos position,
                                                        BlockState expectedState) {
        return beginModification(level, source, position, expectedState, WorldProtectionConfig.RESTORATION_DELAY_TICKS.get());
    }

    public static boolean isEnabled() {
        return WorldProtectionConfig.ENABLED.get();
    }

    public static long effectiveRestorationDelayTicks(long requestedDelayTicks) {
        return WorldProtectionConfig.effectiveDelay(requestedDelayTicks);
    }

    public static boolean isTracked(ServerLevel level, BlockPos position) {
        return WorldProtectionEngine.isTracked(level, position);
    }

    public static boolean isMutationBlocked(ServerLevel level, BlockPos position) {
        return WorldProtectionEngine.isMutationBlocked(level, position, true);
    }

    public static boolean isProtectedPosition(ServerLevel level, BlockPos position) {
        return WorldProtectionEngine.isMutationBlocked(level, position, WorldProtectionConfig.PROTECT_PENDING_BLOCKS.get());
    }

    public static boolean isPending(ServerLevel level, BlockPos position) {
        return WorldProtectionEngine.isPending(level, position);
    }
}

package net.zic.ascension.world_protection.api;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;

public final class WorldProtectionAPI {
    public static final long DEFAULT_RESTORATION_DELAY_TICKS = 2400L;

    private WorldProtectionAPI() {
    }

    public static ModificationTicket beginModification(ServerLevel level, Identifier source, BlockPos position,
                                                        BlockState expectedState, long delayTicks) {
        return WorldProtectionEngine.beginModification(level, source, position, expectedState, delayTicks);
    }

    public static boolean isPending(ServerLevel level, BlockPos position) {
        return WorldProtectionEngine.isPending(level, position);
    }
}

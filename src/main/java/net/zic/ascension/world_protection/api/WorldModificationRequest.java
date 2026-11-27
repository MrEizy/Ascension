package net.zic.ascension.world_protection.api;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Objects;

public record WorldModificationRequest(
        Identifier source,
        Iterable<BlockPos> positions,
        BlockState replacement,
        long restorationDelayTicks
) {
    public WorldModificationRequest {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(replacement, "replacement");
        if (restorationDelayTicks < 1 || restorationDelayTicks > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Restoration delay must be between 1 and Integer.MAX_VALUE ticks");
        }
    }
}

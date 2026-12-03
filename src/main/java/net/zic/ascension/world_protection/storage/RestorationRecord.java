package net.zic.ascension.world_protection.storage;

import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

public interface RestorationRecord {
    long packedPosition();

    BlockState originalState();

    BlockState temporaryState();

    long restoreAt();

    default boolean conflicted() {
        return false;
    }

    default Optional<BlockState> fallbackState() {
        return Optional.empty();
    }

    default long fallbackRestoreAt() {
        return 0;
    }
}

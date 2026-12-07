package net.zic.ascension.world_protection.restoration;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class RestorationConflictPolicy {
    private RestorationConflictPolicy() {
    }

    public static boolean canRestoreThroughFlow(BlockState original, BlockState temporary,
                                                BlockState current, boolean protectPending) {
        if (!protectPending || !temporary.isAir() || original.isAir() || original.hasBlockEntity()
                || current.hasBlockEntity()) {
            return false;
        }
        if (!(current.is(Blocks.WATER) || current.is(Blocks.LAVA))
                || current.getFluidState().isEmpty() || current.getFluidState().isSource()) {
            return false;
        }
        return original.getFluidState().isEmpty()
                || (original.is(Blocks.WATER) && current.is(Blocks.WATER))
                || (original.is(Blocks.LAVA) && current.is(Blocks.LAVA));
    }
}

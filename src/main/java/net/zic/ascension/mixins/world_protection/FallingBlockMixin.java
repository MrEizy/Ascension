package net.zic.ascension.mixins.world_protection;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlock.class)
public abstract class FallingBlockMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void wspe$deferSecondaryFall(BlockState state, ServerLevel level, BlockPos position,
                                         RandomSource random, CallbackInfo callback) {
        if (WorldProtectionEngine.shouldDeferSecondaryFall(level, position.below())) {
            level.scheduleTick(position, state.getBlock(), 20);
            callback.cancel();
        }
    }
}

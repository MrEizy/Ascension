package net.zic.ascension.mixins.world_protection;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
    @Inject(method = "getNewLiquid", at = @At("RETURN"), cancellable = true)
    private void wspe$preventTemporarySource(ServerLevel level, BlockPos position, BlockState state,
                                             CallbackInfoReturnable<FluidState> callback) {
        FluidState result = callback.getReturnValue();
        if (result.isSource() && (result.getType() == Fluids.WATER || result.getType() == Fluids.LAVA)
                && !state.getFluidState().isSource() && WorldProtectionEngine.preventsFluidSource(level, position)) {
            callback.setReturnValue(((FlowingFluid) (Object) this).getFlowing(7, false));
        }
    }
}

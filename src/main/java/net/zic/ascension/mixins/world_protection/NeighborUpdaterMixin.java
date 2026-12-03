package net.zic.ascension.mixins.world_protection;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.NeighborUpdater;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NeighborUpdater.class)
public interface NeighborUpdaterMixin {
    @WrapOperation(method = "executeShapeUpdate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;updateOrDestroy(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;II)V"))
    private static void wspe$captureSupportLoss(BlockState oldState, BlockState newState, LevelAccessor access,
                                                BlockPos position, int flags, int limit, Operation<Void> original,
                                                LevelAccessor level, Direction direction, BlockPos target,
                                                BlockPos neighbour, BlockState neighbourState, int updateFlags, int updateLimit) {
        if (access instanceof ServerLevel server && newState.isAir() && !oldState.isAir()
                && neighbourState.isAir() && WorldProtectionEngine.hasTrackedPositions(server.getServer())
                && wspe$isSimpleAttachment(oldState)) {
            try (var ticket = WorldProtectionEngine.beginSecondarySupportLoss(server, position, neighbour, oldState, newState)) {
                if (ticket.allowed()) {
                    original.call(oldState, newState, access, position, flags | Block.UPDATE_SUPPRESS_DROPS, limit);
                    ticket.commit();
                    return;
                }
            }
        }
        original.call(oldState, newState, access, position, flags, limit);
    }

    private static boolean wspe$isSimpleAttachment(BlockState state) {
        return state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH)
                || state.is(Blocks.SOUL_TORCH) || state.is(Blocks.SOUL_WALL_TORCH)
                || state.is(Blocks.REDSTONE_TORCH) || state.is(Blocks.REDSTONE_WALL_TORCH)
                || state.is(Blocks.LADDER) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN)
                || state.is(Blocks.DEAD_BUSH)
                || (state.getBlock() instanceof FlowerBlock
                && BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("minecraft"));
    }
}

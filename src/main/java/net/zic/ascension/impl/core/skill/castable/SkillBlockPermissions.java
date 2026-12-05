package net.zic.ascension.impl.core.skill.castable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

public final class SkillBlockPermissions {
    private SkillBlockPermissions() {
    }

    public static boolean allows(ServerLevel level, Entity actor, BlockPos position, LevelChunk chunk, BlockState state) {
        if (actor instanceof ServerPlayer player) {
            if (player.isRemoved() || player.level() != level || !level.mayInteract(player, position)
                    || player.blockActionRestricted(level, position, player.gameMode.getGameModeForPlayer())
                    || (state.getBlock() instanceof GameMasterBlock && !player.canUseGameMasterBlocks())
                    || (!state.isAir() && NeoForge.EVENT_BUS.post(new BreakBlockEvent(level, position, state, player)).isCanceled())) {
                return false;
            }
        }
        return level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4) == chunk
                && chunk.getBlockState(position).equals(state);
    }
}

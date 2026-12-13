package net.zic.ascension.common.item.artifacts.permanent.talisman;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.zic.ascension.common.item.artifacts.base_templates.BaseTeleportTalisman;

import java.util.concurrent.CompletableFuture;

public class SoulsteadReturnTalisman extends BaseTeleportTalisman {
    private static final int COOLDOWN_TICKS = 5 * 60 * 20;
    private static final double QI_COST = 150.0D;

    public SoulsteadReturnTalisman(Properties properties) {
        super(properties.rarity(Rarity.UNCOMMON));
    }

    @Override public double getQiCost() { return QI_COST; }
    @Override public int getCooldownTicks() { return COOLDOWN_TICKS; }
    @Override protected String getSuccessMessageKey() { return "ascension.soulsteadreturn.teleported"; }

    @Override
    public CompletableFuture<Boolean> teleport(ServerPlayer player, ItemStack stack) {
        var server = player.level().getServer();
        ServerLevel targetLevel = server.overworld();
        BlockPos pos = null;

        ServerPlayer.RespawnConfig config = player.getRespawnConfig();
        if (config != null) {
            ResourceKey<Level> dimension = config.respawnData().dimension();
            ServerLevel respawnLevel = server.getLevel(dimension);
            if (respawnLevel != null) {
                targetLevel = respawnLevel;
                pos = config.respawnData().pos();
            }
        }

        if (pos == null) {
            pos = WorldAxisTalisman.worldSpawn(targetLevel);
            pos = targetLevel.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        } else {
            while ((!targetLevel.isEmptyBlock(pos) || !targetLevel.isEmptyBlock(pos.above()))
                    && pos.getY() < targetLevel.getMaxY()) {
                pos = pos.above();
            }
        }

        moveTo(player, targetLevel, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        return CompletableFuture.completedFuture(true);
    }
}

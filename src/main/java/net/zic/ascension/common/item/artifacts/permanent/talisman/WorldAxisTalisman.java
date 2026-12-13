package net.zic.ascension.common.item.artifacts.permanent.talisman;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.zic.ascension.common.item.artifacts.base_templates.BaseTeleportTalisman;

import java.util.concurrent.CompletableFuture;

public class WorldAxisTalisman extends BaseTeleportTalisman {
    private static final int COOLDOWN_TICKS = 5 * 60 * 20;
    private static final double QI_COST = 200.0D;

    public WorldAxisTalisman(Properties properties) {
        super(properties.rarity(Rarity.RARE));
    }

    @Override public double getQiCost() { return QI_COST; }
    @Override public int getCooldownTicks() { return COOLDOWN_TICKS; }
    @Override protected String getSuccessMessageKey() { return "ascension.worldaxis.teleported"; }

    @Override
    public CompletableFuture<Boolean> teleport(ServerPlayer player, ItemStack stack) {
        ServerLevel overworld = player.level().getServer().overworld();
        if (overworld == null) {
            return CompletableFuture.completedFuture(false);
        }
        BlockPos spawn = worldSpawn(overworld);
        BlockPos surface = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
        moveTo(player, overworld, surface.getX() + 0.5D, surface.getY(), surface.getZ() + 0.5D);
        return CompletableFuture.completedFuture(true);
    }

    static BlockPos worldSpawn(ServerLevel level) {
        return level.getRespawnData().pos();
    }
}

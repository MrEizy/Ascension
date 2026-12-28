package net.zic.ascension.worldgen.dimension.inheritance;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class InheritanceCompat {
    private InheritanceCompat() {
    }

    public static BlockPos worldSpawn(MinecraftServer server) {
        return server.overworld().getRespawnData().pos();
    }

    public static Vec3 worldSpawnStanding(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        BlockPos spawn = worldSpawn(server);
        overworld.getChunk(spawn.getX() >> 4, spawn.getZ() >> 4);
        BlockPos top = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
        return new Vec3(top.getX() + 0.5D, top.getY(), top.getZ() + 0.5D);
    }

    public static void actionBar(ServerPlayer player, Component message) {
        player.sendSystemMessage(message, true);
    }
}

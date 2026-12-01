package net.zic.ascension.world_protection.restoration;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class RestorationOccupancy {
    private final Map<ServerLevel, Long2ObjectOpenHashMap<List<LivingEntity>>> entities = new IdentityHashMap<>();

    boolean blocked(ServerLevel level, BlockPos position, BlockState state) {
        if (state.isAir()) {
            return false;
        }
        int x = position.getX() >> 4;
        int z = position.getZ() >> 4;
        var chunks = entities.computeIfAbsent(level, ignored -> new Long2ObjectOpenHashMap<>());
        long key = ChunkPos.pack(x, z);
        var candidates = chunks.get(key);
        if (candidates == null) {
            candidates = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(x * 16.0 - 2, level.getMinY() - 2.0, z * 16.0 - 2,
                            x * 16.0 + 18, level.getMaxY() + 2.0, z * 16.0 + 18),
                    entity -> entity.isAlive() && !entity.isSpectator());
            chunks.put(key, candidates);
        }
        if (candidates.isEmpty()) {
            return false;
        }
        AABB nearby = new AABB(position).inflate(1.0);
        for (LivingEntity entity : candidates) {
            if (!entity.isAlive() || entity.isSpectator() || !entity.getBoundingBox().intersects(nearby)) {
                continue;
            }
            for (AABB box : state.getCollisionShape(level, position).toAabbs()) {
                if (box.move(position.getX(), position.getY(), position.getZ()).intersects(entity.getBoundingBox())) {
                    return true;
                }
            }
        }
        return false;
    }
}

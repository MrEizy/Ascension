package net.zic.ascension.impl.core.skill.castable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Finds the highlighted blocks around a point. Skips chunk sections that cannot contain any, and never loads chunks. */
public final class TremorSenseScanner {
    private TremorSenseScanner() {
    }

    public record Hit(BlockPos pos, int color, double distanceSqr) {
    }

    public static List<Hit> scan(ServerLevel level, Vec3 center, double radius, BlockHighlights.Matcher matcher, int max) {
        List<Hit> hits = new ArrayList<>();
        if (matcher.isEmpty()) return hits;
        int r = (int) Math.ceil(radius);
        double r2 = radius * radius;
        BlockPos c = BlockPos.containing(center);
        int minSectionY = Math.max(level.getMinSectionY(), (c.getY() - r) >> 4);
        int maxSectionY = Math.min(level.getMaxSectionY(), (c.getY() + r) >> 4);
        for (int cx = (c.getX() - r) >> 4; cx <= (c.getX() + r) >> 4; cx++) {
            for (int cz = (c.getZ() - r) >> 4; cz <= (c.getZ() + r) >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (int sy = minSectionY; sy <= maxSectionY; sy++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
                    if (section.hasOnlyAir() || !section.maybeHas(matcher::matches)) continue;
                    for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) {
                            for (int z = 0; z < 16; z++) {
                                BlockState state = section.getBlockState(x, y, z);
                                int color = matcher.colorOf(state);
                                if (color < 0) continue;
                                int wx = (cx << 4) + x, wy = (sy << 4) + y, wz = (cz << 4) + z;
                                double dx = wx + 0.5D - center.x, dy = wy + 0.5D - center.y, dz = wz + 0.5D - center.z;
                                double d2 = dx * dx + dy * dy + dz * dz;
                                if (d2 <= r2) hits.add(new Hit(new BlockPos(wx, wy, wz), color, d2));
                            }
                        }
                    }
                }
            }
        }
        hits.sort(Comparator.comparingDouble(Hit::distanceSqr));
        return max > 0 && hits.size() > max ? new ArrayList<>(hits.subList(0, max)) : hits;
    }
}
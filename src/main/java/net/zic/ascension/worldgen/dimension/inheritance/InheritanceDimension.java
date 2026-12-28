package net.zic.ascension.worldgen.dimension.inheritance;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.zic.ascension.AscensionCraft;

public final class InheritanceDimension {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "inheritance"));

    private static final int PLATFORM_HALF = 5;

    private InheritanceDimension() {
    }

    public static boolean is(Level level) {
        return level.dimension().equals(KEY);
    }

    public static void ensurePlatform(ServerLevel level, BlockPos origin) {
        for (int cx = (origin.getX() - PLATFORM_HALF) >> 4; cx <= (origin.getX() + PLATFORM_HALF) >> 4; cx++) {
            for (int cz = (origin.getZ() - PLATFORM_HALF) >> 4; cz <= (origin.getZ() + PLATFORM_HALF) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        for (int dx = -PLATFORM_HALF; dx <= PLATFORM_HALF; dx++) {
            for (int dz = -PLATFORM_HALF; dz <= PLATFORM_HALF; dz++) {
                boolean edge = Math.abs(dx) == PLATFORM_HALF || Math.abs(dz) == PLATFORM_HALF;
                level.setBlock(origin.offset(dx, 0, dz),
                        (edge ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState(), 2);
            }
        }
    }
}

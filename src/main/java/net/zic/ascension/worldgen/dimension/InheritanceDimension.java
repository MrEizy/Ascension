package net.zic.ascension.worldgen.dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.zic.ascension.AscensionCraft;

/**
 * The Inheritance dimension: an empty void that hosts structures. It has no portal of its own the only way in is a
 * space tear opened with /spacetear inheritance or event near you, and the only way out is the return tear on the arrival platform.
 */
public final class InheritanceDimension {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "inheritance"));

    private static final int PLATFORM_Y = 64;
    private static final int PLATFORM_HALF = 5;

    public static final Vec3 ARRIVAL = new Vec3(0.5D, PLATFORM_Y + 1.0D, -1.5D);
    public static final Vec3 RETURN_TEAR_CENTER = new Vec3(0.5D, PLATFORM_Y + 1.0D + 1.7D * 0.85D, 4.5D);
    public static final Vec3 RETURN_TEAR_NORMAL = new Vec3(0.0D, 0.0D, -1.0D);

    private InheritanceDimension() {
    }

    public static boolean is(Level level) {
        return level.dimension().equals(KEY);
    }

    public static void ensureArrivalPlatform(ServerLevel level) {
        for (int cx = -1; cx <= 0; cx++) {
            for (int cz = -1; cz <= 0; cz++) {
                level.getChunk(cx, cz);
            }
        }
        if (!level.getBlockState(new BlockPos(0, PLATFORM_Y, 0)).isAir()) {
            return;
        }
        for (int dx = -PLATFORM_HALF; dx <= PLATFORM_HALF; dx++) {
            for (int dz = -PLATFORM_HALF; dz <= PLATFORM_HALF; dz++) {
                boolean edge = Math.abs(dx) == PLATFORM_HALF || Math.abs(dz) == PLATFORM_HALF;
                level.setBlockAndUpdate(new BlockPos(dx, PLATFORM_Y, dz),
                        (edge ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState());
            }
        }
    }
}

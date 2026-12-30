package net.zic.ascension.worldgen.dimension.inheritance;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.zic.ascension.common.blocks.ModBlocks;
import net.zic.ascension.common.blocks.inheritance.InheritanceSteleBlock;

public final class InheritanceBuiltin {
    private static final int FLAGS = 2;

    private InheritanceBuiltin() {
    }

    public static void place(ServerLevel level, InheritanceStructure structure) {
        if ("example_shrine".equals(structure.builtin())) {
            exampleShrine(level, structure.origin(), structure.steleKind());
            return;
        }
        placeholder(level, structure.origin(), structure.steleKind());
    }

    // Test only: puts a stele on the deck of the crossing that a nether fortress starts from.
    public static void testStele(ServerLevel level, InheritanceStructure structure) {
        BlockPos at = structure.origin().offset(structure.placeOffset());
        int x = ((at.getX() >> 4) << 4) + 11;
        int z = ((at.getZ() >> 4) << 4) + 11;
        for (int y = structure.origin().getY() + structure.size().getY() - 1; y >= structure.origin().getY(); y--) {
            BlockPos floor = new BlockPos(x, y, z);
            if (!level.getBlockState(floor).is(Blocks.NETHER_BRICKS)) {
                continue;
            }
            BlockState stele = steleBlock(structure.steleKind()).defaultBlockState()
                    .setValue(InheritanceSteleBlock.FACING, Direction.NORTH)
                    .setValue(InheritanceSteleBlock.ACTIVE, true);
            BlockPos lower = floor.offset(0, 1, 4);
            level.setBlock(lower, stele.setValue(InheritanceSteleBlock.HALF, DoubleBlockHalf.LOWER), FLAGS);
            level.setBlock(lower.above(), stele.setValue(InheritanceSteleBlock.HALF, DoubleBlockHalf.UPPER), FLAGS);
            return;
        }
    }

    private static Block steleBlock(InheritanceSteleBlock.Kind kind) {
        return switch (kind) {
            case TECHNIQUE -> ModBlocks.TECHNIQUE_STELE.get();
            case PHYSIQUE -> ModBlocks.PHYSIQUE_STELE.get();
            case BLOODLINE -> ModBlocks.BLOODLINE_STELE.get();
        };
    }

    private static void exampleShrine(ServerLevel level, BlockPos origin, InheritanceSteleBlock.Kind kind) {
        BlockState brick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState chiseled = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
        BlockState tile = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState lantern = Blocks.SOUL_LANTERN.defaultBlockState();
        BlockState stairs = Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);

        fill(level, origin, 0, 0, 0, 20, 0, 28, brick);
        fill(level, origin, 0, 0, 0, 20, 0, 0, chiseled);
        fill(level, origin, 0, 0, 28, 20, 0, 28, chiseled);
        fill(level, origin, 0, 0, 0, 0, 0, 28, chiseled);
        fill(level, origin, 20, 0, 0, 20, 0, 28, chiseled);
        fill(level, origin, 9, 0, 1, 11, 0, 22, tile);

        fill(level, origin, 0, 1, 0, 0, 8, 28, brick);
        fill(level, origin, 20, 1, 0, 20, 8, 28, brick);
        fill(level, origin, 0, 1, 0, 20, 8, 0, brick);
        fill(level, origin, 0, 1, 28, 20, 8, 28, brick);

        for (int px : new int[] {3, 17}) {
            for (int pz : new int[] {6, 12, 18}) {
                fill(level, origin, px, 1, pz, px, 6, pz, tile);
                set(level, origin, px, 7, pz, chiseled);
                set(level, origin, px, 8, pz, lantern);
            }
        }

        fill(level, origin, 6, 1, 22, 14, 1, 27, brick);
        fill(level, origin, 9, 1, 21, 11, 1, 21, stairs);

        BlockState stele = steleBlock(kind).defaultBlockState()
                .setValue(InheritanceSteleBlock.FACING, Direction.NORTH)
                .setValue(InheritanceSteleBlock.ACTIVE, true);
        set(level, origin, 10, 2, 25, stele.setValue(InheritanceSteleBlock.HALF, DoubleBlockHalf.LOWER));
        set(level, origin, 10, 3, 25, stele.setValue(InheritanceSteleBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static void placeholder(ServerLevel level, BlockPos origin, InheritanceSteleBlock.Kind kind) {
        InheritanceDimension.ensurePlatform(level, origin);
        BlockState stele = steleBlock(kind).defaultBlockState()
                .setValue(InheritanceSteleBlock.FACING, Direction.NORTH)
                .setValue(InheritanceSteleBlock.ACTIVE, true);
        BlockPos lower = origin.offset(0, 1, 8);
        level.setBlock(lower, stele.setValue(InheritanceSteleBlock.HALF, DoubleBlockHalf.LOWER), FLAGS);
        level.setBlock(lower.above(), stele.setValue(InheritanceSteleBlock.HALF, DoubleBlockHalf.UPPER), FLAGS);
    }

    private static void set(ServerLevel level, BlockPos origin, int x, int y, int z, BlockState state) {
        level.setBlock(origin.offset(x, y, z), state, FLAGS);
    }

    private static void fill(ServerLevel level, BlockPos origin, int x1, int y1, int z1, int x2, int y2, int z2,
                             BlockState state) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    level.setBlock(pos.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z), state, FLAGS);
                }
            }
        }
    }
}
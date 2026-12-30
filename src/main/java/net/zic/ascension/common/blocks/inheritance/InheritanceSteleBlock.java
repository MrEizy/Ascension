package net.zic.ascension.common.blocks.inheritance;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.zic.ascension.common.item.transfer_item.SteleRecorderItem;
import net.zic.ascension.worldgen.dimension.inheritance.InheritanceRewards;

public final class InheritanceSteleBlock extends HorizontalDirectionalBlock {
    public enum Kind {
        TECHNIQUE,
        PHYSIQUE,
        BLOODLINE;

        public static Kind parse(String name) {
            if (name != null) {
                for (Kind kind : values()) {
                    if (kind.name().equalsIgnoreCase(name.trim())) {
                        return kind;
                    }
                }
            }
            return TECHNIQUE;
        }
    }

    private static final MapCodec<InheritanceSteleBlock> TECHNIQUE_CODEC = simpleCodec(properties -> new InheritanceSteleBlock(properties, Kind.TECHNIQUE));
    private static final MapCodec<InheritanceSteleBlock> PHYSIQUE_CODEC = simpleCodec(properties -> new InheritanceSteleBlock(properties, Kind.PHYSIQUE));
    private static final MapCodec<InheritanceSteleBlock> BLOODLINE_CODEC = simpleCodec(properties -> new InheritanceSteleBlock(properties, Kind.BLOODLINE));
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private static final double[][] LOWER_BOXES = {{0, 0, 5, 16, 1, 11}, {1, 0, 6, 15, 15, 10}};
    private static final double[][] UPPER_BOXES = {{1.5, 0, 6, 14.5, 3, 10}, {2.5, 3, 6, 13.5, 10, 10}, {3.5, 10, 6, 12.5, 16, 10}};
    private static final VoxelShape[][] SHAPES = buildShapes();

    private final Kind kind;

    public InheritanceSteleBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(ACTIVE, true));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return switch (kind) {
            case TECHNIQUE -> TECHNIQUE_CODEC;
            case PHYSIQUE -> PHYSIQUE_CODEC;
            case BLOODLINE -> BLOODLINE_CODEC;
        };
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        if (!context.getLevel().getBlockState(pos.above()).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(ACTIVE, true);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(HALF) == DoubleBlockHalf.LOWER ? 0 : 1][state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (state.getValue(ACTIVE)) {
            return 0.0F;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof SteleRecorderItem recorder) {
            if (SteleRecorderItem.isRecorded(stack)) {
                return InteractionResult.PASS;
            }
            recorder.startRecording(level, pos, player, hand);
            return InteractionResult.CONSUME;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof SteleRecorderItem && !SteleRecorderItem.isRecorded(offhand)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            InheritanceRewards.claim(serverPlayer, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
                BlockPos lower = pos.below();
                if (level.getBlockState(lower).is(this)) {
                    level.destroyBlock(lower, !player.isCreative(), player);
                }
            } else {
                BlockPos upper = pos.above();
                if (level.getBlockState(upper).is(this)) {
                    level.setBlock(upper, Blocks.AIR.defaultBlockState(), 35);
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    public static void setActive(ServerLevel level, BlockPos lower, boolean active) {
        BlockState lowerState = level.getBlockState(lower);
        if (lowerState.getBlock() instanceof InheritanceSteleBlock) {
            level.setBlock(lower, lowerState.setValue(ACTIVE, active), 3);
        }
        BlockState upperState = level.getBlockState(lower.above());
        if (upperState.getBlock() instanceof InheritanceSteleBlock) {
            level.setBlock(lower.above(), upperState.setValue(ACTIVE, active), 3);
        }
    }

    private static VoxelShape[][] buildShapes() {
        VoxelShape[][] shapes = new VoxelShape[2][4];
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int turns = switch (direction) {
                case NORTH -> 0;
                case EAST -> 1;
                case SOUTH -> 2;
                default -> 3;
            };
            shapes[0][direction.get2DDataValue()] = rotate(LOWER_BOXES, turns);
            shapes[1][direction.get2DDataValue()] = rotate(UPPER_BOXES, turns);
        }
        return shapes;
    }

    private static VoxelShape rotate(double[][] boxes, int turns) {
        VoxelShape shape = Shapes.empty();
        for (double[] box : boxes) {
            double x1 = box[0];
            double y1 = box[1];
            double z1 = box[2];
            double x2 = box[3];
            double y2 = box[4];
            double z2 = box[5];
            for (int i = 0; i < turns; i++) {
                double nx1 = 16.0D - z2;
                double nx2 = 16.0D - z1;
                double nz1 = x1;
                double nz2 = x2;
                x1 = nx1;
                x2 = nx2;
                z1 = nz1;
                z2 = nz2;
            }
            shape = Shapes.or(shape, Block.box(x1, y1, z1, x2, y2, z2));
        }
        return shape;
    }
}
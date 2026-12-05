package net.zic.ascension.common.item.herbs;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.zic.ascension.world_protection.api.WorldProtectionAPI;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.Consumables;
import net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalHerbConsumption;
import net.zic.ascension.api.ascension.core.alchemy.AlchemyContext;
import net.zic.ascension.api.ascension.core.alchemy.AlchemyMaterials;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.common.blocks.crops.herbs.HerbCropBlock;
import net.zic.ascension.common.blocks.crops.herbs.LilyPadHerbCropBlock;
import net.zic.ascension.common.herbs.HerbDefinition;
import net.zic.ascension.common.item.components.AscensionComponents;
import net.zic.ascension.common.util.ModTags;

import java.util.function.Supplier;

public class HerbItem extends Item {
    private final HerbDefinition definition;
    private final Supplier<? extends Block> crop;

    public HerbItem(Properties properties, HerbDefinition definition) {
        this(properties, definition, null);
    }

    public HerbItem(Properties properties, HerbDefinition definition, Supplier<? extends Block> crop) {
        super(properties.component(AscensionComponents.HERB_DATA.get(), AscensionComponents.HerbData.DEFAULT)
                .component(DataComponents.CONSUMABLE, Consumables.defaultFood().consumeSeconds(1.6F).build()));
        this.definition = definition;
        this.crop = crop;
    }

    public HerbDefinition definition() {
        return definition;
    }

    public AscensionComponents.HerbData data(ItemStack stack) {
        return stack.getOrDefault(AscensionComponents.HERB_DATA.get(), AscensionComponents.HerbData.DEFAULT);
    }

    public void applyHerbEffects(LivingEntity entity, ItemStack stack) {
        MedicinalHerbConsumption.consume(stack, entity);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (AlchemyMaterials.resolve(player.getItemInHand(hand), AlchemyContext.of(player)).isEmpty()) {
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) applyHerbEffects(entity, stack);
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (definition.plantingType() != HerbDefinition.PlantingType.DIRECT || crop == null) {
            return super.useOn(context);
        }
        return plant(context, crop);
    }

    private static InteractionResult plant(UseOnContext context, Supplier<? extends Block> crop) {
        if (context.getClickedFace() != Direction.UP) {
            return InteractionResult.PASS;
        }

        Block block = crop.get();
        if (block instanceof LilyPadHerbCropBlock lilyPadHerb) {
            return plantOnLilyPad(context, lilyPadHerb);
        }

        Level level = context.getLevel();
        BlockPos soilPos = context.getClickedPos();
        BlockPos plantPos = soilPos.above();
        if (!level.getBlockState(soilPos).is(ModTags.Blocks.HERB_SOILS) || !level.isEmptyBlock(plantPos)) {
            return InteractionResult.PASS;
        }

        BlockState state = block.defaultBlockState();
        if (block instanceof HerbCropBlock herbCrop) {
            state = herbCrop.plantedState();
        }

        if (!state.canSurvive(level, plantPos)) {
            return InteractionResult.FAIL;
        }

        if (level instanceof ServerLevel server && WorldProtectionAPI.isProtectedPosition(server, plantPos)) {
            return InteractionResult.FAIL;
        }
        Player player = context.getPlayer();
        if (!level.isClientSide()) {
            level.setBlock(plantPos, state, 3);
            if (player == null || !player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult plantOnLilyPad(UseOnContext context, LilyPadHerbCropBlock crop) {
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        BlockState plantedState = crop.plantedState();

        boolean vanillaLilyPad = crop.canConvertLilyPad(level, clickedPos);
        boolean convertedSupport = crop.canPlantAboveSupport(level, clickedPos);
        if (!vanillaLilyPad && !convertedSupport) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        boolean placed = vanillaLilyPad
                ? crop.placeOnLilyPad(level, clickedPos, plantedState)
                : crop.placeAboveSupport(level, clickedPos, plantedState);
        if (!placed) {
            return InteractionResult.FAIL;
        }

        Player player = context.getPlayer();
        if (player == null || !player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    public static class Seed extends Item {
        private final Supplier<? extends Block> crop;

        public Seed(Properties properties, Supplier<? extends Block> crop) {
            super(properties);
            this.crop = crop;
        }

        public Block cropBlock() {
            return crop.get();
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            return HerbItem.plant(context, crop);
        }
    }
}

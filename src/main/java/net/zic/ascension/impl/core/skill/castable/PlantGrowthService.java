package net.zic.ascension.impl.core.skill.castable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.resource.ResourceOperation;
import net.zic.ascension.api.ascension.core.resource.ResourceTransactionRequest;
import net.zic.ascension.api.ascension.core.resource.ResourceTransactionService;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.common.blocks.crops.herbs.HerbCropBlock;
import net.zic.ascension.common.blocks.crops.herbs.PodHerbBlock;
import net.zic.ascension.common.blocks.crops.mushrooms.LingzhiMushroomBlock;
import net.zic.ascension.common.util.ModTags;
import net.zic.ascension.impl.resource.AscensionResourceSources;

import java.util.ArrayList;
import java.util.List;

public final class PlantGrowthService {
    private PlantGrowthService() {}

    public static boolean pulse(SkillActionContext context, double radius, double multiplier, double cost, int intervalTicks, boolean ageAndQuality) {
        if (!Double.isFinite(radius) || !Double.isFinite(multiplier) || !Double.isFinite(cost)
                || radius <= 0 || multiplier <= 1 || cost < 0) return false;
        var level = context.level();
        int randomTickSpeed = level.getGameRules().get(GameRules.RANDOM_TICK_SPEED);
        if (randomTickSpeed <= 0) return false;
        var center = context.caster().blockPosition();
        double boundedRadius = Math.min(12.0D, radius);
        int extent = (int) Math.ceil(boundedRadius);
        List<BlockPos> plants = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-extent, -extent, -extent), center.offset(extent, extent, extent))) {
            if (pos.distSqr(center) > boundedRadius * boundedRadius || !level.isLoaded(pos)) continue;
            if (!level.isLoaded(pos.offset(-1, 0, -1)) || !level.isLoaded(pos.offset(1, 0, 1))
                    || !level.isLoaded(pos.offset(-1, 0, 1)) || !level.isLoaded(pos.offset(1, 0, -1))) continue;
            BlockState state = level.getBlockState(pos);
            if (eligible(state, ageAndQuality) && hasGrowthSpace(context, pos, state) && state.canSurvive(level, pos) && safeGrowthArea(context, pos, state)
                    && environmentAllowsGrowth(context, pos, state)) {
                plants.add(pos.immutable());
            }
        }
        if (plants.isEmpty()) return false;
        double totalCost = cost * plants.size();
        if (!Double.isFinite(totalCost)) return false;
        if (totalCost > 0.0D) {
            var result = ResourceTransactionService.transact(ResourceTransactionRequest.of(context.caster(),
                    AscensionCraft.prefix("qi"), ResourceOperation.CONSUME, totalCost, AscensionResourceSources.SKILL_CASTING)
                    .withSkill(context.skill()).withValues(context.variables()));
            if (!result.succeeded() || result.appliedAmount() + 1.0E-8D < result.resolvedAmount()) return false;
        }
        double trials = Math.min(8.0D, (Math.min(64.0D, multiplier) - 1.0D)
                * intervalTicks * (double) randomTickSpeed / 4096.0D);
        for (BlockPos pos : plants) {
            int attempts = (int) trials + (level.getRandom().nextDouble() < trials % 1.0D ? 1 : 0);
            for (int i = 0; i < attempts; i++) {
                BlockState state = level.getBlockState(pos);
                if (!eligible(state, ageAndQuality) || !hasGrowthSpace(context, pos, state) || !state.canSurvive(level, pos) || !safeGrowthArea(context, pos, state)) break;
                state.randomTick(level, pos, level.getRandom());
            }
        }
        return true;
    }

    private static boolean hasGrowthSpace(SkillActionContext context, BlockPos pos, BlockState state) {
        var level = context.level();
        Block block = state.getBlock();
        if (block == Blocks.SUGAR_CANE || block == Blocks.CACTUS) {
            if (!level.getBlockState(pos.above()).isAir()) return false;
            return !(level.getBlockState(pos.below()).is(block) && level.getBlockState(pos.below(2)).is(block));
        }
        if (block == Blocks.BAMBOO) return level.getBlockState(pos.above()).isAir();
        return true;
    }

    private static boolean environmentAllowsGrowth(SkillActionContext context, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof HerbCropBlock herb) {
            return herb.definition().growthMultiplier(context.level(), pos, state) > 0.0D;
        }
        if (state.getBlock() instanceof PodHerbBlock herb) {
            return herb.definition().growthMultiplier(context.level(), pos, state) > 0.0D;
        }
        return true;
    }

    private static boolean safeGrowthArea(SkillActionContext context, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof SaplingBlock)) return true;
        for (int x = -16; x <= 16; x += 16) {
            for (int z = -16; z <= 16; z += 16) {
                if (!context.level().isLoaded(pos.offset(x, 0, z))) return false;
            }
        }
        return true;
    }

    private static boolean eligible(BlockState state, boolean ageAndQuality) {
        if (!state.isRandomlyTicking()) return false;
        Block block = state.getBlock();
        if (block instanceof HerbCropBlock herb) return ageAndQuality || !herb.isMature(state);
        if (block instanceof PodHerbBlock herb) return ageAndQuality || !herb.isMature(state);
        if (block instanceof LingzhiMushroomBlock) return ageAndQuality;
        if (block instanceof CropBlock crop) return !crop.isMaxAge(state);
        if (block instanceof SaplingBlock || block == Blocks.SUGAR_CANE || block == Blocks.CACTUS
                || block == Blocks.BAMBOO || block == Blocks.BAMBOO_SAPLING) return true;
        if (!state.is(ModTags.Blocks.ACCELERATABLE_PLANTS)) return false;
        for (var property : state.getProperties()) {
            if (property instanceof IntegerProperty age && age.getName().equals("age")) {
                int maximum = 0;
                for (int value : age.getPossibleValues()) maximum = Math.max(maximum, value);
                return state.getValue(age) < maximum;
            }
        }
        return true;
    }
}

package net.zic.ascension.common.item.artifacts.permanent.talisman;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.zic.ascension.common.item.artifacts.base_templates.BaseTeleportTalisman;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class VoidMarkingTalisman extends BaseTeleportTalisman {
    private static final int COOLDOWN_TICKS = 30 * 20;
    private static final double QI_COST = 100.0D;
    private static final String SAVED_X = "saved_x";
    private static final String SAVED_Y = "saved_y";
    private static final String SAVED_Z = "saved_z";
    private static final String SAVED_DIMENSION = "saved_dimension";

    public VoidMarkingTalisman(Properties properties) {
        super(properties.rarity(Rarity.EPIC));
    }

    @Override public double getQiCost() { return QI_COST; }
    @Override public int getCooldownTicks() { return COOLDOWN_TICKS; }
    @Override protected String getSuccessMessageKey() { return "ascension.voidmarking.teleported"; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                saveLocation(stack, player.blockPosition(), level.dimension());
                level.playSound(null, player.blockPosition(), SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 1.0F, 1.0F);
                player.sendOverlayMessage(Component.translatable("ascension.voidmarking.location_saved"));
            }
            return InteractionResult.SUCCESS;
        }
        return super.use(level, player, hand);
    }

    @Override
    protected boolean canActivate(ServerPlayer player, ItemStack stack) {
        if (getSavedLocation(stack) == null) {
            player.sendOverlayMessage(Component.translatable("ascension.voidmarking.no_location"));
            return false;
        }
        return true;
    }

    @Override
    public CompletableFuture<Boolean> teleport(ServerPlayer player, ItemStack stack) {
        SavedLocation location = getSavedLocation(stack);
        if (location == null) {
            return CompletableFuture.completedFuture(false);
        }
        ServerLevel target = player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, location.dimension()));
        if (target == null) {
            player.sendOverlayMessage(Component.translatable("ascension.voidmarking.dimension_invalid"));
            return CompletableFuture.completedFuture(false);
        }
        moveTo(player, target, location.x(), location.y(), location.z());
        return CompletableFuture.completedFuture(true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        SavedLocation location = getSavedLocation(stack);
        if (location == null) {
            return;
        }
        builder.accept(Component.translatable("ascension.voidmarking.tooltip.saved"));
        builder.accept(Component.translatable("ascension.voidmarking.tooltip.coords",
                String.format("%.1f", location.x()), String.format("%.1f", location.y()), String.format("%.1f", location.z())));
        String formatted = Arrays.stream(location.dimension().getPath().split("_"))
                .map(word -> word.substring(0, 1).toUpperCase() + word.substring(1))
                .collect(Collectors.joining(" "));
        builder.accept(Component.translatable("ascension.voidmarking.tooltip.dimension", formatted));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getSavedLocation(stack) != null;
    }

    private static void saveLocation(ItemStack stack, BlockPos pos, ResourceKey<Level> dimension) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putDouble(SAVED_X, pos.getX() + 0.5D);
        tag.putDouble(SAVED_Y, pos.getY());
        tag.putDouble(SAVED_Z, pos.getZ() + 0.5D);
        tag.putString(SAVED_DIMENSION, dimension.identifier().toString());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static @Nullable SavedLocation getSavedLocation(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains(SAVED_X) || !tag.contains(SAVED_Y) || !tag.contains(SAVED_Z) || !tag.contains(SAVED_DIMENSION)) {
            return null;
        }
        return new SavedLocation(
                tag.getDoubleOr(SAVED_X, 0.0D),
                tag.getDoubleOr(SAVED_Y, 0.0D),
                tag.getDoubleOr(SAVED_Z, 0.0D),
                Identifier.parse(tag.getStringOr(SAVED_DIMENSION, "minecraft:overworld")));
    }

    private record SavedLocation(double x, double y, double z, Identifier dimension) {
    }
}

package net.zic.ascension.common.item.transfer_item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.bloodline.BloodlineInstance;
import net.zic.ascension.common.blocks.inheritance.InheritanceSteleBlock;
import net.zic.ascension.common.item.components.AscensionComponents;
import net.zic.ascension.worldgen.dimension.inheritance.InheritanceDimension;
import net.zic.ascension.worldgen.dimension.inheritance.InheritanceRewards;
import net.zic.ascension.worldgen.dimension.inheritance.InheritanceStructures;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class SteleRecorderItem extends Item {
    private static final String TARGET = "record_target";
    private static final String PROGRESS = "record_progress";

    private final InheritanceSteleBlock.Kind kind;

    public SteleRecorderItem(Properties properties, InheritanceSteleBlock.Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public static boolean isRecorded(ItemStack stack) {
        return stack.has(AscensionComponents.REGISTRY_ID_HOLDER);
    }

    public void startRecording(Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            BlockState state = level.getBlockState(pos);
            if (InheritanceDimension.is(level) && state.getBlock() instanceof InheritanceSteleBlock block
                    && block.kind() == kind && state.getValue(InheritanceSteleBlock.ACTIVE)) {
                player.startUsingItem(hand);
            }
            return;
        }
        InheritanceRewards.Stele stele = InheritanceRewards.usableStele(serverPlayer, pos, true);
        if (stele == null) {
            return;
        }
        if (stele.kind() != kind) {
            serverPlayer.sendOverlayMessage(Component.translatable("ascension.inheritance.record.wrong_stele"));
            return;
        }
        player.startUsingItem(hand);
        CustomData.update(DataComponents.CUSTOM_DATA, player.getItemInHand(hand), tag -> {
            tag.putLong(TARGET, stele.lower().asLong());
            tag.putInt(PROGRESS, 0);
        });
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!isRecorded(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        return switch (kind) {
            case TECHNIQUE -> TechniqueTransferItem.transfer(level, player, hand);
            case PHYSIQUE -> PhysiqueTransferItem.transfer(level, player, hand);
            case BLOODLINE -> BloodlineTransferItem.transfer(level, player, hand);
        };
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(entity instanceof ServerPlayer player) || isRecorded(stack)) {
            return;
        }
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        BlockPos target = BlockPos.of(data.copyTag().getLongOr(TARGET, 0L));
        InheritanceRewards.Stele stele = lookingAt(player, target)
                ? InheritanceRewards.usableStele(player, target, false) : null;
        if (stele == null || stele.kind() != kind) {
            reset(stack);
            player.stopUsingItem();
            player.sendOverlayMessage(Component.translatable("ascension.inheritance.record.interrupted"));
            return;
        }
        int elapsed = getUseDuration(stack, player) - remaining + 1;
        int needed = stele.structure().tier().recordSeconds() * 20;
        if (elapsed < needed) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack,
                    tag -> tag.putInt(PROGRESS, elapsed * 1000 / needed));
            if (elapsed % 20 == 0) {
                level.playSound(null, target, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                        1.0F, 0.6F + (float) elapsed / needed);
            }
            return;
        }
        finish(player, stack, stele);
    }

    private void finish(ServerPlayer player, ItemStack stack, InheritanceRewards.Stele stele) {
        reset(stack);
        Identifier recorded = pick((ServerLevel) player.level(), stele.structure().pool(kind));
        if (recorded == null) {
            player.stopUsingItem();
            player.sendOverlayMessage(Component.translatable("ascension.inheritance.stele.nothing_left"));
            return;
        }
        stack.set(AscensionComponents.REGISTRY_ID_HOLDER, recorded);
        if (kind == InheritanceSteleBlock.Kind.BLOODLINE) {
            stack.set(AscensionComponents.PURITY, stele.structure().bloodlinePurity());
        }
        InheritanceRewards.complete(player, stele);
        player.sendSystemMessage(Component.translatable("ascension.inheritance.record.done", recorded.toString())
                .withStyle(ChatFormatting.GOLD));
    }

    private Identifier pick(ServerLevel level, List<String> pool) {
        List<String> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled);
        for (String entry : shuffled) {
            Identifier id = InheritanceStructures.parseId(entry);
            boolean exists = switch (kind) {
                case TECHNIQUE -> CoreRegistries.safeAccess(CoreRegistries.TECHNIQUE_REGISTRY, id, level.registryAccess()) != null;
                case PHYSIQUE -> CoreRegistries.safeAccess(CoreRegistries.PHYSIQUE_REGISTRY, id, level.registryAccess()) != null;
                case BLOODLINE -> BloodlineInstance.create(id, level.registryAccess()) != null;
            };
            if (exists) {
                return id;
            }
        }
        return null;
    }

    private static boolean lookingAt(ServerPlayer player, BlockPos lower) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos pos = ((BlockHitResult) hit).getBlockPos();
        return pos.equals(lower) || pos.equals(lower.above());
    }

    private static void reset(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.remove(TARGET);
            tag.remove(PROGRESS);
        });
    }

    private static int progress(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(PROGRESS, -1);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (!level.isClientSide()) {
            reset(stack);
        }
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        if (progress(stack) >= 0 && !(entity instanceof LivingEntity living && living.getUseItem() == stack)) {
            reset(stack);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return progress(stack) >= 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * Math.max(0, progress(stack)) / 1000.0F);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x55FFCC;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        Identifier id = stack.get(AscensionComponents.REGISTRY_ID_HOLDER);
        if (id == null) {
            tooltip.accept(Component.translatable("ascension.inheritance.record.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.accept(Component.translatableWithFallback("ascension." + kind.name().toLowerCase() + "."
                + id.getPath().replace('/', '.') + ".name", id.toString()).withStyle(ChatFormatting.GOLD));
        if (kind == InheritanceSteleBlock.Kind.BLOODLINE) {
            tooltip.accept(Component.translatable("ascension.inheritance.record.purity",
                    stack.getOrDefault(AscensionComponents.PURITY, 1)).withStyle(ChatFormatting.GRAY));
        }
    }
}
package net.zic.ascension.common.item.artifacts.base_templates;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.zic.ascension.common.item.artifacts.permanent.TalismanRiftService;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

public abstract class BaseTeleportTalisman extends BaseTalisman {

    protected BaseTeleportTalisman(Properties properties) {
        super(properties);
    }

    public abstract CompletableFuture<Boolean> teleport(ServerPlayer player, ItemStack stack);
    protected boolean canActivate(ServerPlayer player, ItemStack stack) {
        return true;
    }

    protected String getSuccessMessageKey() {
        return "ascension.talisman.teleported";
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        if (TalismanRiftService.hasPending(serverPlayer)) {
            serverPlayer.sendOverlayMessage(Component.translatable("ascension.talisman.rift_already_open"));
            return InteractionResult.FAIL;
        }
        if (!canActivate(serverPlayer, stack)) {
            return InteractionResult.FAIL;
        }
        if (!tryDrainQi(serverPlayer, getQiCost())) {
            serverPlayer.sendOverlayMessage(
                    Component.translatable("ascension.talisman.not_enough_qi", (int) getQiCost()));
            return InteractionResult.FAIL;
        }

        TalismanRiftService.open(serverPlayer, this, stack.copy());
        return InteractionResult.SUCCESS;
    }

    public void finish(ServerPlayer player, ItemStack usedStack, boolean success) {
        if (!success) {
            refundQi(player, getQiCost());
            player.sendOverlayMessage(Component.translatable("ascension.talisman.teleport_failed"));
            return;
        }
        player.getCooldowns().addCooldown(usedStack, getCooldownTicks());


        ServerLevel level = (ServerLevel) player.level();
        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0D, player.getZ(),
                40, 0.4D, 0.8D, 0.4D, 0.2D);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.8F);
        player.sendOverlayMessage(Component.translatable(getSuccessMessageKey()));
    }

    protected static void moveTo(ServerPlayer player, ServerLevel level, double x, double y, double z) {
        player.teleportTo(level, x, y, z, Set.<Relative>of(), player.getYRot(), player.getXRot(), true);
        player.fallDistance = 0;
    }
}
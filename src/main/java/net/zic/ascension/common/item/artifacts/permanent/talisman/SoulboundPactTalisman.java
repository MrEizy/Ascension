package net.zic.ascension.common.item.artifacts.permanent.talisman;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.item.artifacts.base_templates.BaseTeleportTalisman;
import net.zic.ascension.common.item.artifacts.permanent.TalismanRiftService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public class SoulboundPactTalisman extends BaseTeleportTalisman {
    public static final int MAX_LINKED_PLAYERS = 5;
    public static final double QI_COST = 50.0D;
    public static final int COOLDOWN_TICKS = 60 * 20;
    public static final int REQUEST_TIMEOUT_TICKS = 30 * 20;
    private static final double LINK_RADIUS = 5.0D;
    private static final double LOOK_RANGE = 8.0D;
    private static final double LOOK_ALIGNMENT = 0.97D;

    private static final String TAG_LINKED_UUIDS = "linked_uuids";
    private static final String TAG_LINKED_NAMES = "linked_names";
    private static final String TAG_SELECTED_INDEX = "selected_index";
    private static final String TAG_CONFIRMED_TARGET = "confirmed_target";

    private static final Map<UUID, Request> REQUESTS = new HashMap<>();

    private record Request(UUID requester, ItemStack stack, long expiresAt) {
    }

    public SoulboundPactTalisman(Properties properties) {
        super(properties.rarity(Rarity.EPIC));
    }

    @Override public double getQiCost() { return QI_COST; }
    @Override public int getCooldownTicks() { return COOLDOWN_TICKS; }
    @Override protected String getSuccessMessageKey() { return "ascension.soulboundpact.teleported"; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);

        if (serverPlayer.isShiftKeyDown()) {
            handleShiftUse(serverPlayer, stack);
            return InteractionResult.SUCCESS;
        }
        if (REQUESTS.containsKey(serverPlayer.getUUID())) {
            acceptRequest(serverPlayer);
            return InteractionResult.SUCCESS;
        }
        return sendRequest(serverPlayer, stack) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    private boolean sendRequest(ServerPlayer requester, ItemStack stack) {
        if (requester.getCooldowns().isOnCooldown(stack)) {
            return false;
        }
        List<String> uuids = getLinkedUUIDs(stack);
        if (uuids.isEmpty()) {
            requester.sendSystemMessage(Component.translatable("ascension.soulboundpact.no_linked_players"));
            return false;
        }
        int index = Math.floorMod(getSelectedIndex(stack), uuids.size());
        String name = nameAt(getLinkedNames(stack), index);

        MinecraftServer server = requester.level().getServer();
        ServerPlayer target = getOnlinePlayer(server, uuids.get(index));
        if (target == null) {
            requester.sendSystemMessage(Component.translatable("ascension.soulboundpact.target_offline", name));
            return false;
        }
        if (!carriesPact(target)) {
            requester.sendSystemMessage(Component.translatable("ascension.soulboundpact.target_no_talisman", target.getDisplayName()));
            return false;
        }
        if (hasOutgoing(requester.getUUID()) || TalismanRiftService.hasPending(requester)) {
            requester.sendSystemMessage(Component.translatable("ascension.soulboundpact.request_pending"));
            return false;
        }
        if (REQUESTS.containsKey(target.getUUID())) {
            requester.sendSystemMessage(Component.translatable("ascension.soulboundpact.target_busy", target.getDisplayName()));
            return false;
        }
        if (getQi(requester) < QI_COST) {
            requester.sendSystemMessage(Component.translatable("ascension.talisman.not_enough_qi", (int) QI_COST));
            return false;
        }

        long expiresAt = server.overworld().getGameTime() + REQUEST_TIMEOUT_TICKS;
        REQUESTS.put(target.getUUID(), new Request(requester.getUUID(), stack.copy(), expiresAt));

        String seconds = String.valueOf(REQUEST_TIMEOUT_TICKS / 20);
        requester.sendSystemMessage(
                Component.translatable("ascension.soulboundpact.request_sent", target.getDisplayName(), seconds));

        target.sendSystemMessage(
                Component.translatable("ascension.soulboundpact.request_received", requester.getDisplayName(), seconds));
        return true;
    }

    private static void acceptRequest(ServerPlayer target) {
        Request request = REQUESTS.remove(target.getUUID());
        MinecraftServer server = target.level().getServer();
        if (request == null) {
            target.sendSystemMessage(Component.translatable("ascension.soulboundpact.no_request"));
            return;
        }
        if (server.overworld().getGameTime() > request.expiresAt()) {
            target.sendSystemMessage(Component.translatable("ascension.soulboundpact.request_expired"));
            return;
        }
        ServerPlayer requester = server.getPlayerList().getPlayer(request.requester());
        if (requester == null) {
            target.sendSystemMessage(Component.translatable("ascension.soulboundpact.requester_left"));
            return;
        }
        if (!(request.stack().getItem() instanceof SoulboundPactTalisman talisman) || !carriesPact(requester)) {
            target.sendSystemMessage(Component.translatable("ascension.soulboundpact.requester_no_item"));
            return;
        }
        if (requester.getCooldowns().isOnCooldown(request.stack())) {
            target.sendSystemMessage(Component.translatable("ascension.soulboundpact.requester_on_cooldown", requester.getDisplayName()));
            return;
        }
        if (TalismanRiftService.hasPending(requester)) {
            target.sendSystemMessage(Component.translatable("ascension.soulboundpact.requester_busy", requester.getDisplayName()));
            return;
        }
        if (!tryDrainQi(requester, QI_COST)) {
            target.sendSystemMessage(Component.translatable("ascension.soulboundpact.requester_no_qi", requester.getDisplayName()));
            requester.sendSystemMessage(Component.translatable("ascension.talisman.not_enough_qi", (int) QI_COST));
            return;
        }

        ItemStack inFlight = request.stack().copy();
        CompoundTag tag = getCustomTag(inFlight);
        tag.putString(TAG_CONFIRMED_TARGET, target.getStringUUID());
        inFlight.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

        target.sendSystemMessage(Component.translatable("ascension.soulboundpact.accepted", requester.getDisplayName()));
        requester.sendSystemMessage(Component.translatable("ascension.soulboundpact.request_accepted", target.getDisplayName()));
        TalismanRiftService.open(requester, talisman, inFlight);
    }

    @Override
    public CompletableFuture<Boolean> teleport(ServerPlayer player, ItemStack stack) {
        String id = getCustomTag(stack).getStringOr(TAG_CONFIRMED_TARGET, "");
        ServerPlayer target = getOnlinePlayer(player.level().getServer(), id);
        if (target == null) {
            player.sendSystemMessage(Component.translatable("ascension.soulboundpact.target_offline_during_tp"));
            return CompletableFuture.completedFuture(false);
        }
        moveTo(player, (ServerLevel) target.level(), target.getX(), target.getY(), target.getZ());
        target.sendSystemMessage(Component.translatable("ascension.soulboundpact.arrival_notice", player.getDisplayName()));
        return CompletableFuture.completedFuture(true);
    }

    private void handleShiftUse(ServerPlayer linker, ItemStack stack) {
        List<String> uuids = getLinkedUUIDs(stack);
        List<String> names = getLinkedNames(stack);
        ServerPlayer other = findNearbyPlayer(linker);

        if (other == null) {
            if (uuids.isEmpty()) {
                linker.sendOverlayMessage(Component.translatable("ascension.soulboundpact.no_player_nearby", (int) LINK_RADIUS));
                return;
            }
            cycleSelectedIndex(stack, 1);
            int index = Math.floorMod(getSelectedIndex(stack), uuids.size());
            linker.sendOverlayMessage(Component.translatable("ascension.soulboundpact.selected", nameAt(names, index)));
            ping(linker, 1.0F);
            return;
        }

        String id = other.getStringUUID();
        int existing = uuids.indexOf(id);
        if (existing >= 0) {
            uuids.remove(existing);
            if (existing < names.size()) {
                names.remove(existing);
            }
            writeLinks(stack, uuids, names, getSelectedIndex(stack));
            linker.sendOverlayMessage(Component.translatable("ascension.soulboundpact.unlinked", other.getDisplayName()));
            ping(linker, 0.8F);
            return;
        }
        if (uuids.size() >= MAX_LINKED_PLAYERS) {
            linker.sendOverlayMessage(Component.translatable("ascension.soulboundpact.link_full", MAX_LINKED_PLAYERS));
            return;
        }
        uuids.add(id);
        names.add(other.getGameProfile().name());
        writeLinks(stack, uuids, names, getSelectedIndex(stack));
        linker.sendOverlayMessage(Component.translatable("ascension.soulboundpact.linked", other.getDisplayName()));
        ping(linker, 1.2F);
    }

    private static ServerPlayer findNearbyPlayer(ServerPlayer linker) {
        Vec3 eye = linker.getEyePosition();
        Vec3 look = linker.getLookAngle();
        ServerPlayer looked = null;
        double bestAlignment = LOOK_ALIGNMENT;
        ServerPlayer nearest = null;
        double nearestDistance = LINK_RADIUS * LINK_RADIUS;

        for (ServerPlayer other : linker.level().getServer().getPlayerList().getPlayers()) {
            if (other == linker || !other.level().dimension().equals(linker.level().dimension())) {
                continue;
            }
            double distanceSqr = linker.distanceToSqr(other);
            if (distanceSqr < nearestDistance) {
                nearestDistance = distanceSqr;
                nearest = other;
            }
            Vec3 toOther = other.position().add(0.0D, other.getBbHeight() * 0.5D, 0.0D).subtract(eye);
            double length = toOther.length();
            if (length > 1.0E-4D && length <= LOOK_RANGE) {
                double alignment = toOther.scale(1.0D / length).dot(look);
                if (alignment > bestAlignment) {
                    bestAlignment = alignment;
                    looked = other;
                }
            }
        }
        return looked != null ? looked : nearest;
    }

    private static void ping(ServerPlayer player, float pitch) {
        ((ServerLevel) player.level()).playSound(null, player.blockPosition(),
                SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 1.0F, pitch);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (REQUESTS.isEmpty() || server.getTickCount() % 20 != 0) {
            return;
        }
        long now = server.overworld().getGameTime();
        for (Iterator<Map.Entry<UUID, Request>> it = REQUESTS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Request> entry = it.next();
            if (now <= entry.getValue().expiresAt()) {
                continue;
            }
            it.remove();
            ServerPlayer requester = server.getPlayerList().getPlayer(entry.getValue().requester());
            if (requester != null) {
                requester.sendSystemMessage(Component.translatable("ascension.soulboundpact.request_timed_out"));
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        REQUESTS.remove(id);
        MinecraftServer server = player.level().getServer();
        for (Iterator<Map.Entry<UUID, Request>> it = REQUESTS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Request> entry = it.next();
            if (entry.getValue().requester().equals(id)) {
                it.remove();
                ServerPlayer target = server.getPlayerList().getPlayer(entry.getKey());
                if (target != null) {
                    target.sendSystemMessage(Component.translatable("ascension.soulboundpact.requester_left"));
                }
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);

        List<String> uuids = getLinkedUUIDs(stack);
        List<String> names = getLinkedNames(stack);
        if (uuids.isEmpty()) {
            builder.accept(Component.translatable("ascension.soulboundpact.tooltip.empty").withStyle(ChatFormatting.GRAY));
        } else {
            int selected = Math.floorMod(getSelectedIndex(stack), uuids.size());
            builder.accept(Component.translatable("ascension.soulboundpact.tooltip.linked_header").withStyle(ChatFormatting.AQUA));
            for (int i = 0; i < uuids.size(); i++) {
                boolean isSelected = i == selected;
                builder.accept((isSelected
                        ? Component.literal("» ").withStyle(ChatFormatting.GOLD)
                        : Component.literal("  ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(nameAt(names, i))
                                .withStyle(isSelected ? ChatFormatting.YELLOW : ChatFormatting.WHITE)));
            }
        }
        builder.accept(Component.translatable("ascension.soulboundpact.tooltip.hint_link").withStyle(ChatFormatting.DARK_GRAY));
        builder.accept(Component.translatable("ascension.soulboundpact.tooltip.hint_cycle").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !getLinkedUUIDs(stack).isEmpty();
    }

    public static List<String> getLinkedUUIDs(ItemStack stack) {
        return split(getCustomTag(stack).getStringOr(TAG_LINKED_UUIDS, ""));
    }

    public static List<String> getLinkedNames(ItemStack stack) {
        return split(getCustomTag(stack).getStringOr(TAG_LINKED_NAMES, ""));
    }

    public static int getSelectedIndex(ItemStack stack) {
        return getCustomTag(stack).getIntOr(TAG_SELECTED_INDEX, 0);
    }

    public static void setSelectedIndex(ItemStack stack, int index) {
        writeLinks(stack, getLinkedUUIDs(stack), getLinkedNames(stack), index);
    }

    public static void cycleSelectedIndex(ItemStack stack, int delta) {
        setSelectedIndex(stack, getSelectedIndex(stack) + delta);
    }

    private static void writeLinks(ItemStack stack, List<String> uuids, List<String> names, int selected) {
        CompoundTag tag = getCustomTag(stack);
        if (uuids.isEmpty()) {
            tag.remove(TAG_LINKED_UUIDS);
            tag.remove(TAG_LINKED_NAMES);
            tag.remove(TAG_SELECTED_INDEX);
        } else {
            tag.putString(TAG_LINKED_UUIDS, String.join(",", uuids));
            tag.putString(TAG_LINKED_NAMES, String.join(",", names));
            tag.putInt(TAG_SELECTED_INDEX, Math.floorMod(selected, uuids.size()));
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static List<String> split(String value) {
        return value.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(value.split(",")));
    }

    private static String nameAt(List<String> names, int index) {
        return index >= 0 && index < names.size() ? names.get(index) : "Unknown";
    }

    private static CompoundTag getCustomTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    private static boolean hasOutgoing(UUID requester) {
        return REQUESTS.values().stream().anyMatch(request -> request.requester().equals(requester));
    }

    private static boolean carriesPact(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).getItem() instanceof SoulboundPactTalisman) {
                return true;
            }
        }
        return false;
    }

    private static ServerPlayer getOnlinePlayer(MinecraftServer server, String uuid) {
        if (uuid == null || uuid.isEmpty()) {
            return null;
        }
        try {
            return server.getPlayerList().getPlayer(UUID.fromString(uuid));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}

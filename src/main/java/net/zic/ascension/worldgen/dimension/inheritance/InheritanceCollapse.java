package net.zic.ascension.worldgen.dimension.inheritance;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zic.ascension.AscCommonConfig;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.spacetear.SpaceTearService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class InheritanceCollapse {
    private static final Map<String, Countdown> ACTIVE = new HashMap<>();

    private static final class Countdown {
        long endTick;
        long totalTicks;
        final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    }

    private InheritanceCollapse() {
    }

    public static void start(MinecraftServer server, String structureId, int seconds, String messageKey) {
        List<ServerPlayer> inside = InheritanceGates.playersInside(server, structureId);
        if (inside.isEmpty()) {
            return;
        }
        long now = server.overworld().getGameTime();
        long ticks = seconds * 20L;
        Countdown countdown = ACTIVE.get(structureId);
        if (countdown != null && countdown.endTick <= now + ticks) {
            return;
        }
        if (countdown == null) {
            countdown = new Countdown();
            ACTIVE.put(structureId, countdown);
        }
        countdown.endTick = now + ticks;
        countdown.totalTicks = Math.max(1L, ticks);
        InheritanceGates.notifyInside(server, structureId, Component.translatable(messageKey).withStyle(ChatFormatting.RED));
    }

    public static void cancel(String structureId) {
        Countdown countdown = ACTIVE.remove(structureId);
        if (countdown != null) {
            countdown.bar.removeAllPlayers();
        }
    }

    public static void clear() {
        new ArrayList<>(ACTIVE.keySet()).forEach(InheritanceCollapse::cancel);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        for (Map.Entry<String, Countdown> entry : new ArrayList<>(ACTIVE.entrySet())) {
            String structureId = entry.getKey();
            Countdown countdown = entry.getValue();
            long remaining = countdown.endTick - now;
            if (remaining <= 0L) {
                expel(server, structureId);
                continue;
            }
            List<ServerPlayer> inside = InheritanceGates.playersInside(server, structureId);
            for (ServerPlayer player : new ArrayList<>(countdown.bar.getPlayers())) {
                if (!inside.contains(player)) {
                    countdown.bar.removePlayer(player);
                }
            }
            inside.forEach(countdown.bar::addPlayer);
            countdown.bar.setName(Component.translatable("ascension.inheritance.collapse_bar",
                    InheritanceGates.format(remaining + 19L)).withStyle(ChatFormatting.RED));
            countdown.bar.setProgress(Math.min(1.0F, (float) remaining / countdown.totalTicks));
        }
    }

    private static void expel(MinecraftServer server, String structureId) {
        cancel(structureId);
        for (ServerPlayer player : InheritanceGates.playersInside(server, structureId)) {
            if (!player.isAlive()) {
                continue;
            }
            player.sendSystemMessage(Component.translatable("ascension.inheritance.dungeon_collapses")
                    .withStyle(ChatFormatting.RED));
            SpaceTearService.leaveInheritance(server, player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !InheritanceDimension.is(player.level())) {
            return;
        }
        String structureId = InheritanceGates.structureOf(player.getUUID());
        if (structureId == null || !InheritanceState.hasMark(structureId, player.getUUID())) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        InheritanceGates.collapseFor(server, structureId);
        start(server, structureId, AscCommonConfig.deathCollapseSeconds(), "ascension.inheritance.claimant_died");
    }
}
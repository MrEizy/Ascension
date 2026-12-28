package net.zic.ascension.worldgen.dimension.inheritance;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.spacetear.SpaceTearService;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class InheritanceEvents {
    private InheritanceEvents() {
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getTo().equals(InheritanceDimension.KEY)) {
            enter(player);
        } else if (event.getFrom().equals(InheritanceDimension.KEY)) {
            leave(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !InheritanceDimension.is(player.level())) {
            leave(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !InheritanceDimension.is(player.level())) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        Vec3 spawn = InheritanceCompat.worldSpawnStanding(server);
        SpaceTearService.teleport(player, server.overworld(), spawn, player.getYRot(), 0.0F);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        InheritanceGates.playerLeft(event.getEntity().getUUID());
    }

    private static void enter(ServerPlayer player) {
        if (player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL) {
            player.setGameMode(GameType.ADVENTURE);
        }
    }

    private static void leave(ServerPlayer player) {
        InheritanceGates.playerLeft(player.getUUID());
        if (player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) {
            player.setGameMode(GameType.SURVIVAL);
        }
    }
}


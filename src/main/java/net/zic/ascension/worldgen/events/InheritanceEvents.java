package net.zic.ascension.worldgen.events;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.worldgen.dimension.InheritanceDimension;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Entering the Inheritance dimension puts survival players in adventure mode; leaving puts them back in survival.
 * Creative and spectator players (admins building there) are left alone.
 */
@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class InheritanceEvents {
    private static final Set<UUID> FORCED = new HashSet<>();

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
        if (event.getEntity() instanceof ServerPlayer player && InheritanceDimension.is(player.level())) {
            enter(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        FORCED.remove(event.getEntity().getUUID());
    }

    private static void enter(ServerPlayer player) {
        GameType mode = player.gameMode.getGameModeForPlayer();
        if (mode == GameType.SURVIVAL) {
            player.setGameMode(GameType.ADVENTURE);
            FORCED.add(player.getUUID());
        } else if (mode == GameType.ADVENTURE) {
            FORCED.add(player.getUUID());
        }
    }

    private static void leave(ServerPlayer player) {
        FORCED.remove(player.getUUID());
        if (player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) {
            player.setGameMode(GameType.SURVIVAL);
        }
    }
}


package net.zic.ascension.common.item.artifacts.permanent;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.item.artifacts.base_templates.BaseTalisman;
import net.zic.ascension.common.item.artifacts.base_templates.BaseTeleportTalisman;
import net.zic.ascension.network.SpaceRiftClosePayload;
import net.zic.ascension.network.SpaceRiftPayload;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class TalismanRiftService {
    private static final float RIFT_RADIUS = 1.7F;
    private static final double RIFT_DISTANCE = 3.0D;
    private static final float DURATION_SECONDS = 15.0F;
    private static final int DURATION_TICKS = (int) (DURATION_SECONDS * 20.0F);

    private static final int READY_TICKS = 36;
    private static final double HOLE_FRACTION = 0.8D;
    private static final double TRACK_RANGE = 128.0D;
    private static final double WATCH_RANGE_SQR = 8.0D * 8.0D;

    private static final int OPEN_TICKS = 5 * 20;
    private static final int CLOSE_TICKS = 24;
    private static final int RETURN_TOTAL_TICKS = READY_TICKS + OPEN_TICKS + CLOSE_TICKS;
    private static final float RETURN_DURATION_SECONDS = RETURN_TOTAL_TICKS / 20.0F;
    private static final double RETURN_BEHIND = 1.5D;

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final List<Portal> PORTALS = new ArrayList<>();

    private static final class Pending {
        final UUID riftId = UUID.randomUUID();
        final BaseTeleportTalisman talisman;
        final ItemStack stack;
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final Vec3 normal;
        final long startTick;
        final Vec3 originPos;
        double lastSide;
        final Map<UUID, Double> bystanderSide = new HashMap<>();

        Pending(BaseTeleportTalisman talisman, ItemStack stack, ResourceKey<Level> dimension,
                Vec3 center, Vec3 normal, long startTick, double lastSide, Vec3 originPos) {
            this.talisman = talisman;
            this.stack = stack;
            this.dimension = dimension;
            this.center = center;
            this.normal = normal;
            this.startTick = startTick;
            this.lastSide = lastSide;
            this.originPos = originPos;
        }
    }

    private static final class Portal {
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final Vec3 normal;
        final ResourceKey<Level> destDimension;
        final Vec3 destPos;
        final long walkFrom;
        final long walkUntil;
        final long expireAt;

        final UUID closeRiftId;
        final String messageKey;
        final Map<UUID, Double> lastSide = new HashMap<>();

        Portal(ResourceKey<Level> dimension, Vec3 center, Vec3 normal,
               ResourceKey<Level> destDimension, Vec3 destPos,
               long walkFrom, long walkUntil, long expireAt, UUID closeRiftId, String messageKey) {
            this.dimension = dimension;
            this.center = center;
            this.normal = normal;
            this.destDimension = destDimension;
            this.destPos = destPos;
            this.walkFrom = walkFrom;
            this.walkUntil = walkUntil;
            this.expireAt = expireAt;
            this.closeRiftId = closeRiftId;
            this.messageKey = messageKey;
        }
    }

    private TalismanRiftService() {
    }

    public static boolean hasPending(ServerPlayer player) {
        return PENDING.containsKey(player.getUUID());
    }

    public static void open(ServerPlayer player, BaseTeleportTalisman talisman, ItemStack usedStack) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 forward = horizontalForward(player);

        Vec3 center = player.position()
                .add(forward.scale(RIFT_DISTANCE))
                .add(0.0D, RIFT_RADIUS * 0.85D, 0.0D);
        Vec3 normal = forward.reverse();
        double side = bodyCenter(player).subtract(center).dot(normal);

        Pending pending = new Pending(talisman, usedStack, level.dimension(), center, normal,
                level.getGameTime(), side, player.position());
        PENDING.put(player.getUUID(), pending);

        PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, TRACK_RANGE,
                new SpaceRiftPayload(pending.riftId, level.dimension().identifier(), center, normal,
                        new Vec3(0.0D, 1.0D, 0.0D), RIFT_RADIUS, DURATION_SECONDS, false));
    }

    private static void openReturn(ServerPlayer player, Pending origin) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 forward = horizontalForward(player);

        Vec3 center = player.position()
                .subtract(forward.scale(RETURN_BEHIND))
                .add(0.0D, RIFT_RADIUS * 0.85D, 0.0D);
        long now = level.getGameTime();

        PORTALS.add(new Portal(level.dimension(), center, forward, origin.dimension, origin.originPos,
                now + READY_TICKS, now + READY_TICKS + OPEN_TICKS, now + RETURN_TOTAL_TICKS,
                null, "ascension.talisman.returned"));

        PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, TRACK_RANGE,
                new SpaceRiftPayload(UUID.randomUUID(), level.dimension().identifier(), center, forward,
                        new Vec3(0.0D, 1.0D, 0.0D), RIFT_RADIUS, RETURN_DURATION_SECONDS, false));
    }

    private static void openFollow(MinecraftServer server, ServerPlayer owner, Pending pending) {
        ServerLevel riftLevel = server.getLevel(pending.dimension);
        if (riftLevel == null) {
            return;
        }
        long now = riftLevel.getGameTime();

        long until = Math.min(now + OPEN_TICKS, pending.startTick + DURATION_TICKS);
        if (until <= now) {
            sendClose(server, pending.dimension, pending.center, pending.riftId);
            return;
        }
        PORTALS.add(new Portal(pending.dimension, pending.center, pending.normal,
                owner.level().dimension(), owner.position(),
                now, until, until, pending.riftId, "ascension.talisman.followed"));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!PENDING.isEmpty()) {
            tickPending(server);
        }
        if (!PORTALS.isEmpty()) {
            tickPortals(server);
        }
    }

    private static void tickPending(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Pending>> it = PENDING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Pending> entry = it.next();
            Pending pending = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                it.remove();
                continue;
            }
            if (!player.isAlive() || !player.level().dimension().equals(pending.dimension)) {
                it.remove();
                abort(server, pending, player, "ascension.talisman.rift_lost");
                continue;
            }

            ServerLevel level = (ServerLevel) player.level();
            long age = level.getGameTime() - pending.startTick;
            if (age > DURATION_TICKS) {
                it.remove();
                abort(server, pending, player, "ascension.talisman.rift_expired");
                continue;
            }

            Vec3 offset = bodyCenter(player).subtract(pending.center);
            double side = offset.dot(pending.normal);
            boolean crossed = crossed(pending.lastSide, side);
            pending.lastSide = side;

            if (age >= READY_TICKS && crossed) {
                Vec3 planar = offset.subtract(pending.normal.scale(side));
                if (planar.length() <= RIFT_RADIUS * HOLE_FRACTION) {
                    it.remove();
                    resolve(server, player, pending);
                    continue;
                }
            }

            for (ServerPlayer other : level.players()) {
                if (other == player) {
                    continue;
                }
                if (!other.isAlive() || other.distanceToSqr(pending.center) > WATCH_RANGE_SQR) {
                    pending.bystanderSide.remove(other.getUUID());
                    continue;
                }
                Vec3 otherOffset = bodyCenter(other).subtract(pending.center);
                double otherSide = otherOffset.dot(pending.normal);
                Double previous = pending.bystanderSide.put(other.getUUID(), otherSide);
                if (previous != null && age >= READY_TICKS && crossed(previous, otherSide)
                        && otherOffset.subtract(pending.normal.scale(otherSide)).length() <= RIFT_RADIUS * HOLE_FRACTION) {
                    other.sendOverlayMessage(Component.translatable("ascension.talisman.rift_not_settled"));
                }
            }
        }
    }

    private static void tickPortals(MinecraftServer server) {
        for (Iterator<Portal> it = PORTALS.iterator(); it.hasNext(); ) {
            Portal portal = it.next();
            ServerLevel level = server.getLevel(portal.dimension);
            if (level == null) {
                it.remove();
                continue;
            }
            long now = level.getGameTime();
            if (now > portal.expireAt) {
                it.remove();
                if (portal.closeRiftId != null) {
                    sendClose(server, portal.dimension, portal.center, portal.closeRiftId);
                }
                continue;
            }
            boolean walkable = now >= portal.walkFrom && now <= portal.walkUntil;

            for (ServerPlayer player : level.players()) {
                if (!player.isAlive() || player.distanceToSqr(portal.center) > WATCH_RANGE_SQR) {
                    portal.lastSide.remove(player.getUUID());
                    continue;
                }
                Vec3 offset = bodyCenter(player).subtract(portal.center);
                double side = offset.dot(portal.normal);
                Double previous = portal.lastSide.put(player.getUUID(), side);
                if (previous == null || !walkable || !crossed(previous, side)) {
                    continue;
                }
                if (offset.subtract(portal.normal.scale(side)).length() <= RIFT_RADIUS * HOLE_FRACTION) {
                    portal.lastSide.remove(player.getUUID());
                    sendThrough(server, player, portal);
                }
            }
        }
    }

    private static void sendThrough(MinecraftServer server, ServerPlayer player, Portal portal) {
        ServerLevel target = server.getLevel(portal.destDimension);
        if (target == null) {
            return;
        }
        Vec3 pos = portal.destPos;
        player.teleportTo(target, pos.x, pos.y, pos.z, Set.<Relative>of(), player.getYRot(), player.getXRot(), true);
        player.fallDistance = 0;
        target.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y + 1.0D, pos.z, 40, 0.4D, 0.8D, 0.4D, 0.2D);
        target.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.8F);
        player.sendOverlayMessage(Component.translatable(portal.messageKey));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Pending pending = PENDING.remove(player.getUUID());
        if (pending != null) {
            sendClose(player.level().getServer(), pending.dimension, pending.center, pending.riftId);
            BaseTalisman.refundQi(player, pending.talisman.getQiCost());
        }
    }

    private static void resolve(MinecraftServer server, ServerPlayer player, Pending pending) {
        CompletableFuture<Boolean> future;
        try {
            future = pending.talisman.teleport(player, pending.stack);
        } catch (Exception exception) {
            AscensionCraft.LOGGER.error("Talisman teleport threw", exception);
            future = CompletableFuture.completedFuture(false);
        }
        future.whenComplete((ok, error) -> server.execute(() -> {
            boolean success = error == null && Boolean.TRUE.equals(ok);
            pending.talisman.finish(player, pending.stack, success);
            if (success && player.isAlive()) {
                openFollow(server, player, pending);
                openReturn(player, pending);
            } else {
                sendClose(server, pending.dimension, pending.center, pending.riftId);
            }
        }));
    }

    private static void abort(MinecraftServer server, Pending pending, ServerPlayer player, String messageKey) {
        sendClose(server, pending.dimension, pending.center, pending.riftId);
        BaseTalisman.refundQi(player, pending.talisman.getQiCost());
        player.sendOverlayMessage(Component.translatable(messageKey));
    }

    private static void sendClose(MinecraftServer server, ResourceKey<Level> dimension, Vec3 center, UUID riftId) {
        ServerLevel level = server.getLevel(dimension);
        if (level != null) {
            PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z,
                    TRACK_RANGE, new SpaceRiftClosePayload(riftId));
        }
    }

    private static boolean crossed(double previousSide, double side) {
        return (previousSide > 0.0D && side <= 0.0D) || (previousSide < 0.0D && side >= 0.0D);
    }

    private static Vec3 horizontalForward(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z);
        return forward.lengthSqr() > 1.0E-4D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
    }

    private static Vec3 bodyCenter(ServerPlayer player) {
        return player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
    }
}
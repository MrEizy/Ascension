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

    private static final int RETURN_OPEN_TICKS = 5 * 20;
    private static final int RETURN_CLOSE_TICKS = 24;
    private static final int RETURN_TOTAL_TICKS = READY_TICKS + RETURN_OPEN_TICKS + RETURN_CLOSE_TICKS;
    private static final float RETURN_DURATION_SECONDS = RETURN_TOTAL_TICKS / 20.0F;
    private static final double RETURN_BEHIND = 1.5D;
    private static final double RETURN_WATCH_RANGE_SQR = 8.0D * 8.0D;

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final List<ReturnRift> RETURNS = new ArrayList<>();

    private static final class Pending {
        final UUID riftId = UUID.randomUUID();
        final BaseTeleportTalisman talisman;
        final ItemStack stack;
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final Vec3 normal;
        final long startTick;
        final ResourceKey<Level> originDimension;
        final Vec3 originPos;
        double lastSide;

        Pending(BaseTeleportTalisman talisman, ItemStack stack, ResourceKey<Level> dimension,
                Vec3 center, Vec3 normal, long startTick, double lastSide, Vec3 originPos) {
            this.talisman = talisman;
            this.stack = stack;
            this.dimension = dimension;
            this.center = center;
            this.normal = normal;
            this.startTick = startTick;
            this.lastSide = lastSide;
            this.originDimension = dimension;
            this.originPos = originPos;
        }
    }

    private static final class ReturnRift {
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final Vec3 normal;
        final long startTick;
        final ResourceKey<Level> originDimension;
        final Vec3 originPos;
        final Map<UUID, Double> lastSide = new HashMap<>();

        ReturnRift(ResourceKey<Level> dimension, Vec3 center, Vec3 normal, long startTick,
                   ResourceKey<Level> originDimension, Vec3 originPos) {
            this.dimension = dimension;
            this.center = center;
            this.normal = normal;
            this.startTick = startTick;
            this.originDimension = originDimension;
            this.originPos = originPos;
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

        RETURNS.add(new ReturnRift(level.dimension(), center, forward, level.getGameTime(),
                origin.originDimension, origin.originPos));

        PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, TRACK_RANGE,
                new SpaceRiftPayload(UUID.randomUUID(), level.dimension().identifier(), center, forward,
                        new Vec3(0.0D, 1.0D, 0.0D), RIFT_RADIUS, RETURN_DURATION_SECONDS, false));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!PENDING.isEmpty()) {
            tickPending(server);
        }
        if (!RETURNS.isEmpty()) {
            tickReturns(server);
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

            long age = player.level().getGameTime() - pending.startTick;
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
                    sendClose(server, pending);
                    resolve(server, player, pending);
                }
            }
        }
    }

    private static void tickReturns(MinecraftServer server) {
        for (Iterator<ReturnRift> it = RETURNS.iterator(); it.hasNext(); ) {
            ReturnRift rift = it.next();
            ServerLevel level = server.getLevel(rift.dimension);
            if (level == null) {
                it.remove();
                continue;
            }
            long age = level.getGameTime() - rift.startTick;
            if (age > RETURN_TOTAL_TICKS) {
                it.remove();
                continue;
            }
            boolean walkable = age >= READY_TICKS && age <= READY_TICKS + RETURN_OPEN_TICKS;

            for (ServerPlayer player : level.players()) {
                if (!player.isAlive() || player.distanceToSqr(rift.center) > RETURN_WATCH_RANGE_SQR) {
                    rift.lastSide.remove(player.getUUID());
                    continue;
                }
                Vec3 offset = bodyCenter(player).subtract(rift.center);
                double side = offset.dot(rift.normal);
                Double previous = rift.lastSide.put(player.getUUID(), side);
                if (previous == null || !walkable || !crossed(previous, side)) {
                    continue;
                }
                Vec3 planar = offset.subtract(rift.normal.scale(side));
                if (planar.length() <= RIFT_RADIUS * HOLE_FRACTION) {
                    rift.lastSide.remove(player.getUUID());
                    sendBack(server, player, rift);
                }
            }
        }
    }

    private static void sendBack(MinecraftServer server, ServerPlayer player, ReturnRift rift) {
        ServerLevel target = server.getLevel(rift.originDimension);
        if (target == null) {
            return;
        }
        Vec3 pos = rift.originPos;
        player.teleportTo(target, pos.x, pos.y, pos.z, Set.<Relative>of(), player.getYRot(), player.getXRot(), true);
        player.fallDistance = 0;
        target.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y + 1.0D, pos.z, 40, 0.4D, 0.8D, 0.4D, 0.2D);
        target.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.8F);
        player.sendOverlayMessage(Component.translatable("ascension.talisman.returned"));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Pending pending = PENDING.remove(player.getUUID());
        if (pending != null) {
            sendClose(player.level().getServer(), pending);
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
                openReturn(player, pending);
            }
        }));
    }

    private static void abort(MinecraftServer server, Pending pending, ServerPlayer player, String messageKey) {
        sendClose(server, pending);
        BaseTalisman.refundQi(player, pending.talisman.getQiCost());
        player.sendOverlayMessage(Component.translatable(messageKey));
    }

    private static void sendClose(MinecraftServer server, Pending pending) {
        ServerLevel level = server.getLevel(pending.dimension);
        if (level != null) {
            PacketDistributor.sendToPlayersNear(level, null, pending.center.x, pending.center.y, pending.center.z,
                    TRACK_RANGE, new SpaceRiftClosePayload(pending.riftId));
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

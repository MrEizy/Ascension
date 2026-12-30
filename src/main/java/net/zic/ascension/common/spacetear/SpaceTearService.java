package net.zic.ascension.common.spacetear;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.zic.ascension.AscCommonConfig;
import net.zic.ascension.AscConsole;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.network.InheritanceGatePayload;
import net.zic.ascension.network.SpaceTearClosePayload;
import net.zic.ascension.network.SpaceTearPayload;
import net.zic.ascension.worldgen.dimension.inheritance.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class SpaceTearService {
    public enum Destination {

        VANILLA,

        GATE,

        RETURN
    }

    public static final float TEAR_RADIUS = 1.7F;

    public static final double FLOOR_TO_CENTER = TEAR_RADIUS * 0.85D;
    private static final float PERSISTENT_SECONDS = 1.0E7F;
    private static final int READY_TICKS = 56;
    private static final double VIEW_RANGE_SQR = 96.0D * 96.0D;
    private static final double WALK_RANGE_SQR = 8.0D * 8.0D;
    private static final double AIM_REACH = 16.0D;
    private static final double NEAREST_RANGE_SQR = 24.0D * 24.0D;
    private static final double EXIT_TEAR_ACTIVATION_SQR = 160.0D * 160.0D;

    private static final Map<UUID, Tear> TEARS = new LinkedHashMap<>();

    private static final Map<UUID, ReturnPoint> RETURN_POINTS = new HashMap<>();

    private record ReturnPoint(ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot) {
    }

    private static final class Tear {
        final UUID id;
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final Vec3 normal;
        final Vec3 right;
        final long spawnTick;
        final Destination destination;

        final String structureId;

        long gateStartTick;
        long gateTotalTicks;
        final Set<UUID> viewers = new HashSet<>();
        final Map<UUID, Double> lastSide = new HashMap<>();

        Tear(UUID id, ResourceKey<Level> dimension, Vec3 center, Vec3 normal, Vec3 right, long spawnTick,
             Destination destination, String structureId) {
            this.id = id;
            this.dimension = dimension;
            this.center = center;
            this.normal = normal;
            this.right = right;
            this.spawnTick = spawnTick;
            this.destination = destination;
            this.structureId = structureId;
        }
    }

    private SpaceTearService() {
    }

    public static Vec3 spawnAhead(ServerPlayer player, double distance) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z);
        forward = forward.lengthSqr() > 1.0E-4D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);

        Vec3 center = player.position()
                .add(forward.scale(distance))
                .add(0.0D, FLOOR_TO_CENTER, 0.0D);
        open(level, UUID.randomUUID(), center, forward.reverse(), Destination.VANILLA, null,
                player.getName().getString());
        return center;
    }

    public static void openGateTear(ServerLevel level, UUID id, Vec3 center, Vec3 normal, long startTick,
                                    long totalTicks, String structureId) {
        Tear tear = open(level, id, center, normal, Destination.GATE, structureId, "inheritance");
        tear.gateStartTick = startTick;
        tear.gateTotalTicks = totalTicks;

        tear.viewers.clear();
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(center) <= VIEW_RANGE_SQR) {
                show(viewer, tear);
            }
        }
    }

    public static void refreshGate(MinecraftServer server, UUID id, long startTick, long totalTicks) {
        Tear tear = TEARS.get(id);
        ServerLevel level = tear != null ? server.getLevel(tear.dimension) : null;
        if (tear == null || level == null) {
            return;
        }
        tear.gateStartTick = startTick;
        tear.gateTotalTicks = totalTicks;
        tear.viewers.clear();
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(tear.center) <= VIEW_RANGE_SQR) {
                show(viewer, tear);
            }
        }
    }

    private static Tear open(ServerLevel level, UUID id, Vec3 center, Vec3 normal, Destination destination,
                             String structureId, String openedBy) {
        Vec3 right = new Vec3(0.0D, 1.0D, 0.0D).cross(normal).normalize();
        Tear tear = new Tear(id, level.dimension(), center, normal, right, level.getGameTime(), destination, structureId);
        TEARS.put(tear.id, tear);
        AscConsole.log("SpaceTear {} ({}) opened by {} at {} in {}", tear.id, destination, openedBy,
                center, level.dimension().identifier());

        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(center) <= VIEW_RANGE_SQR) {
                show(viewer, tear);
            }
        }
        return tear;
    }

    public static void closeTear(MinecraftServer server, UUID id) {
        Tear tear = TEARS.get(id);
        if (tear != null) {
            close(server, tear);
        }
    }

    public static boolean closeAimedOrNearest(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        Tear aimed = null;
        double aimedDistance = AIM_REACH;
        Tear nearest = null;
        double nearestDistance = NEAREST_RANGE_SQR;

        for (Tear tear : TEARS.values()) {
            if (!tear.dimension.equals(level.dimension())) {
                continue;
            }
            double distanceSqr = player.distanceToSqr(tear.center);
            if (distanceSqr < nearestDistance) {
                nearestDistance = distanceSqr;
                nearest = tear;
            }
            double denom = look.dot(tear.normal);
            if (Math.abs(denom) < 1.0E-4D) {
                continue;
            }
            double distance = tear.center.subtract(eye).dot(tear.normal) / denom;
            if (distance < 0.0D || distance > aimedDistance) {
                continue;
            }
            Vec3 offset = eye.add(look.scale(distance)).subtract(tear.center);
            if (inside(offset, tear, 0.4D, 1.25D)) {
                aimed = tear;
                aimedDistance = distance;
            }
        }
        Tear target = aimed != null ? aimed : nearest;
        if (target == null) {
            return false;
        }
        close(player.level().getServer(), target);
        return true;
    }

    public static int closeAll(MinecraftServer server) {
        List<Tear> all = new ArrayList<>(TEARS.values());
        for (Tear tear : all) {
            close(server, tear);
        }
        return all.size();
    }

    public static void reset() {
        TEARS.clear();
        RETURN_POINTS.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ensureExitTears(server);
        if (TEARS.isEmpty()) {
            return;
        }
        boolean refreshViewers = server.getTickCount() % 20 == 0;

        for (Tear tear : new ArrayList<>(TEARS.values())) {
            ServerLevel level = server.getLevel(tear.dimension);
            if (level == null) {
                continue;
            }
            long age = level.getGameTime() - tear.spawnTick;
            Set<UUID> present = refreshViewers ? new HashSet<>() : null;

            for (ServerPlayer player : new ArrayList<>(level.players())) {
                double distanceSqr = player.distanceToSqr(tear.center);
                if (distanceSqr > VIEW_RANGE_SQR) {
                    tear.lastSide.remove(player.getUUID());
                    continue;
                }
                if (refreshViewers) {
                    present.add(player.getUUID());
                    if (player.tickCount > 40) {
                        show(player, tear);
                    }
                }
                if (distanceSqr > WALK_RANGE_SQR || !player.isAlive()) {
                    tear.lastSide.remove(player.getUUID());
                    continue;
                }

                Vec3 body = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
                Vec3 offset = body.subtract(tear.center);
                double side = offset.dot(tear.normal);
                Double previous = tear.lastSide.put(player.getUUID(), side);
                if (previous == null || age < READY_TICKS || !crossed(previous, side)) {
                    continue;
                }
                if (inside(offset.subtract(tear.normal.scale(side)), tear, 0.32D, 1.1D)) {
                    tear.lastSide.remove(player.getUUID());
                    sendThrough(server, player, tear, previous);
                }
            }
            if (refreshViewers) {
                tear.viewers.retainAll(present);
            }
        }
    }

    private static void ensureExitTears(MinecraftServer server) {
        ServerLevel level = server.getLevel(InheritanceDimension.KEY);
        if (level == null || level.players().isEmpty()) {
            return;
        }
        for (InheritanceStructure structure : InheritanceStructures.all()) {
            boolean hasTear = false;
            for (Tear tear : TEARS.values()) {
                if (tear.destination == Destination.RETURN && structure.id().equals(tear.structureId)) {
                    hasTear = true;
                    break;
                }
            }
            if (hasTear || !InheritanceStructures.isReady(structure.id())) {
                continue;
            }
            boolean playerNear = false;
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(InheritanceStructures.arrival(structure)) <= EXIT_TEAR_ACTIVATION_SQR) {
                    playerNear = true;
                    break;
                }
            }
            if (playerNear) {
                InheritanceStructures.ExitTear exit = InheritanceStructures.exitTear(structure);
                open(level, UUID.randomUUID(), exit.center(), exit.normal(), Destination.RETURN, structure.id(), "inheritance");
            }
        }
    }

    private static void show(ServerPlayer viewer, Tear tear) {
        if (!tear.viewers.add(viewer.getUUID())) {
            return;
        }
        if (tear.destination == Destination.GATE && tear.gateTotalTicks > 0) {
            long elapsed = Math.max(0L, Math.min(tear.gateTotalTicks, viewer.level().getGameTime() - tear.gateStartTick));
            PacketDistributor.sendToPlayer(viewer, new InheritanceGatePayload(tear.id,
                    tear.dimension.identifier().getNamespace(), tear.dimension.identifier().getPath(),
                    tear.center, tear.normal, TEAR_RADIUS, tear.gateTotalTicks / 20.0F, elapsed / 20.0F));
            return;
        }
        PacketDistributor.sendToPlayer(viewer, new SpaceTearPayload(tear.id, tear.dimension.identifier(),
                tear.center, tear.normal, new Vec3(0.0D, 1.0D, 0.0D), TEAR_RADIUS, PERSISTENT_SECONDS));
    }

    private static void close(MinecraftServer server, Tear tear) {
        TEARS.remove(tear.id);
        ServerLevel level = server.getLevel(tear.dimension);
        if (level != null) {
            for (ServerPlayer viewer : level.players()) {
                PacketDistributor.sendToPlayer(viewer, new SpaceTearClosePayload(tear.id));
            }
        }
        if (tear.destination == Destination.GATE) {
            InheritanceGates.onTearClosed(server, tear.id);
        }
        AscConsole.log("SpaceTear {} closed", tear.id);
    }

    private static boolean inside(Vec3 offset, Tear tear, double halfWidth, double halfHeight) {
        double x = offset.dot(tear.right) / TEAR_RADIUS;
        double y = offset.y / TEAR_RADIUS;
        return (x * x) / (halfWidth * halfWidth) + (y * y) / (halfHeight * halfHeight) <= 1.0D;
    }

    private static boolean crossed(double previousSide, double side) {
        return (previousSide > 0.0D && side <= 0.0D) || (previousSide < 0.0D && side >= 0.0D);
    }

    private static void sendThrough(MinecraftServer server, ServerPlayer player, Tear tear, double previousSide) {
        switch (tear.destination) {
            case GATE -> InheritanceGates.enter(server, player, tear.id, tear.normal, previousSide);
            case RETURN -> InheritanceGates.exit(server, player, tear.structureId);
            case VANILLA -> sendThroughToNether(server, player);
        }
    }

    public static void rememberReturn(ServerPlayer player, Vec3 pos) {
        RETURN_POINTS.put(player.getUUID(),
                new ReturnPoint(player.level().dimension(), pos, player.getYRot() + 180.0F, 0.0F));
    }

    public static void repel(ServerPlayer player, Vec3 away) {
        Vec3 pos = player.position().add(away.scale(1.5D));
        player.teleportTo((ServerLevel) player.level(), pos.x, pos.y, pos.z, Set.<Relative>of(),
                player.getYRot(), player.getXRot(), true);
    }

    public static void leaveInheritance(MinecraftServer server, ServerPlayer player) {
        ReturnPoint point = RETURN_POINTS.remove(player.getUUID());
        ServerLevel target = point != null ? server.getLevel(point.dimension()) : null;
        if (point != null && target != null) {
            teleport(player, target, scatter(target, point.pos()), point.yRot(), point.xRot());
            return;
        }

        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        teleport(player, overworld, scatter(overworld, InheritanceCompat.worldSpawnStanding(server)), player.getYRot(), 0.0F);
    }

    private static Vec3 scatter(ServerLevel level, Vec3 center) {
        int radius = AscCommonConfig.exitScatterRadius();
        if (radius <= 0) {
            return center;
        }
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            double distance = Math.sqrt(level.getRandom().nextDouble()) * radius;
            int x = (int) Math.floor(center.x + Math.cos(angle) * distance);
            int z = (int) Math.floor(center.z + Math.sin(angle) * distance);
            level.getChunk(x >> 4, z >> 4);
            if (level.dimensionType().hasCeiling()) {
                int base = (int) Math.floor(center.y);
                for (int y = base + 16; y >= base - 16; y--) {
                    BlockPos feet = new BlockPos(x, y, z);
                    if (isSafe(level, feet)) {
                        return Vec3.atBottomCenterOf(feet);
                    }
                }
            } else {
                BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
                if (isSafe(level, feet)) {
                    return Vec3.atBottomCenterOf(feet);
                }
            }
        }
        return center;
    }

    private static boolean isSafe(ServerLevel level, BlockPos feet) {
        BlockPos ground = feet.below();
        BlockState state = level.getBlockState(ground);
        if (!state.isFaceSturdy(level, ground, Direction.UP) || !state.getFluidState().isEmpty()
                || state.is(Blocks.MAGMA_BLOCK)) {
            return false;
        }
        for (BlockPos pos : new BlockPos[] {feet, feet.above()}) {
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() || !level.getFluidState(pos).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static void closeReturnTears(MinecraftServer server, String structureId) {
        for (Tear tear : new ArrayList<>(TEARS.values())) {
            if (tear.destination == Destination.RETURN && structureId.equals(tear.structureId)) {
                close(server, tear);
            }
        }
    }

    public static void teleport(ServerPlayer player, ServerLevel to, Vec3 pos, float yRot, float xRot) {
        player.teleportTo(to, pos.x, pos.y, pos.z, Set.<Relative>of(), yRot, xRot, true);
        player.fallDistance = 0;
        to.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y + 1.0D, pos.z, 40, 0.4D, 0.8D, 0.4D, 0.2D);
        to.playSound(null, BlockPos.containing(pos), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.6F, 1.0F);
    }

    private static void sendThroughToNether(MinecraftServer server, ServerPlayer player) {
        ServerLevel from = (ServerLevel) player.level();
        boolean fromNether = from.dimension() == Level.NETHER;
        ServerLevel to = server.getLevel(fromNether ? Level.OVERWORLD : Level.NETHER);
        if (to == null) {
            return;
        }
        double scale = fromNether ? 8.0D : (from.dimension() == Level.OVERWORLD ? 0.125D : 1.0D);
        int x = (int) Math.floor(player.getX() * scale);
        int z = (int) Math.floor(player.getZ() * scale);

        BlockPos spot = to.dimension() == Level.NETHER ? findNetherSpot(to, x, z) : findSurfaceSpot(to, x, z);

        teleport(player, to, new Vec3(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D), player.getYRot(), player.getXRot());
        AscConsole.log("SpaceTear sent {} to {} at {}", player.getName().getString(), to.dimension().identifier(), spot);
    }

    private static BlockPos findSurfaceSpot(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    private static BlockPos findNetherSpot(ServerLevel level, int originX, int originZ) {
        for (int radius = 0; radius <= 20; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    int x = originX + dx;
                    int z = originZ + dz;
                    level.getChunk(x >> 4, z >> 4);
                    for (int y = 118; y >= 33; y--) {
                        BlockPos ground = new BlockPos(x, y - 1, z);
                        BlockState groundState = level.getBlockState(ground);
                        if (!groundState.isFaceSturdy(level, ground, Direction.UP)
                                || !groundState.getFluidState().isEmpty()
                                || groundState.is(Blocks.MAGMA_BLOCK)) {
                            continue;
                        }
                        BlockPos feet = ground.above();
                        if (level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()) {
                            return feet;
                        }
                    }
                }
            }
        }
        BlockPos base = new BlockPos(originX, 70, originZ);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlockAndUpdate(base.offset(dx, -1, dz), Blocks.NETHERRACK.defaultBlockState());
                level.setBlockAndUpdate(base.offset(dx, 0, dz), Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(base.offset(dx, 1, dz), Blocks.AIR.defaultBlockState());
            }
        }
        return base;
    }
}
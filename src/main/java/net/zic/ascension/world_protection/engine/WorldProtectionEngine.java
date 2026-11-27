package net.zic.ascension.world_protection.engine;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.world_protection.api.ModificationTicket;
import net.zic.ascension.world_protection.api.ModificationTicket.Status;
import net.zic.ascension.world_protection.restoration.RestorationScheduler;
import net.zic.ascension.world_protection.snapshot.BlockSnapshot;
import net.zic.ascension.world_protection.snapshot.SnapshotStore;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

public final class WorldProtectionEngine {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int RESTORATIONS_PER_TICK = 128;
    private static final int MAX_PENDING_SNAPSHOTS = 100_000;
    private static final Map<MinecraftServer, WorldProtectionEngine> ENGINES = new IdentityHashMap<>();

    private final SnapshotStore snapshots = new SnapshotStore();
    private final Map<PositionKey, ActiveTicket> active = new HashMap<>();
    private int reservedSnapshots;
    private long tick;

    private WorldProtectionEngine() {
    }

    public static ModificationTicket beginModification(ServerLevel level, Identifier source, BlockPos position,
                                                        BlockState expectedState, long delayTicks) {
        MinecraftServer server = requireServerThread(level);
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(expectedState, "expectedState");
        if (delayTicks < 1 || delayTicks > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Restoration delay must be between 1 and Integer.MAX_VALUE ticks");
        }
        return ENGINES.computeIfAbsent(server, ignored -> new WorldProtectionEngine())
                .begin(level, source, position, expectedState, delayTicks);
    }

    public static boolean isPending(ServerLevel level, BlockPos position) {
        WorldProtectionEngine engine = ENGINES.get(requireServerThread(level));
        return engine != null && engine.snapshots.get(level, position) != null;
    }

    public static void tick(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null) {
            engine.tick++;
            engine.finishOpenTickets();
            RestorationScheduler.tick(engine.snapshots, engine.tick, RESTORATIONS_PER_TICK);
        }
    }

    public static void stop(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null) {
            if (engine.snapshots.size() > 0 || !engine.active.isEmpty()) {
                LOGGER.warn("Discarding {} unrestored snapshots and {} open tickets on server stop; Phase 1 has no persistence",
                        engine.snapshots.size(), engine.active.size());
            }
            for (ActiveTicket ticket : engine.active.values()) {
                ticket.status = Status.CANCELLED;
            }
            engine.active.clear();
            engine.reservedSnapshots = 0;
            ENGINES.remove(server);
        }
    }

    private ModificationTicket begin(ServerLevel level, Identifier source, BlockPos position,
                                     BlockState expectedState, long delayTicks) {
        if (!level.isInWorldBounds(position) || !level.hasChunkAt(position)) {
            return RejectedTicket.UNAVAILABLE;
        }
        PositionKey key = new PositionKey(level, position.asLong());
        if (active.containsKey(key)) {
            return RejectedTicket.CONFLICT;
        }
        BlockState current = level.getBlockState(position);
        BlockSnapshot previous = snapshots.get(level, position);
        if (previous != null && !current.equals(previous.temporaryState())) {
            return RejectedTicket.CONFLICT;
        }
        if (isProtected(level, position, current) || isProtected(level, position, expectedState)
                || level.getBlockEntity(position) != null) {
            return RejectedTicket.PROTECTED;
        }
        if (previous == null && current.equals(expectedState)) {
            return RejectedTicket.UNCHANGED;
        }
        if (previous == null && snapshots.size() + reservedSnapshots >= MAX_PENDING_SNAPSHOTS) {
            return RejectedTicket.CAPACITY_REJECTED;
        }
        ActiveTicket ticket = new ActiveTicket(key, source, position.immutable(), current, expectedState, previous,
                tick + delayTicks);
        active.put(key, ticket);
        if (previous == null) {
            reservedSnapshots++;
        }
        return ticket;
    }

    private void finishOpenTickets() {
        while (!active.isEmpty()) {
            ActiveTicket ticket = active.values().iterator().next();
            try {
                ticket.close();
            } catch (RuntimeException exception) {
                LOGGER.error("Failed to finalize open world protection ticket from {} at {}", ticket.source,
                        ticket.position, exception);
            }
        }
    }

    private static MinecraftServer requireServerThread(ServerLevel level) {
        MinecraftServer server = Objects.requireNonNull(level, "level").getServer();
        if (!server.isSameThread()) {
            throw new IllegalStateException("World protection must be accessed on the server thread");
        }
        return server;
    }

    private static boolean isProtected(ServerLevel level, BlockPos position, BlockState state) {
        return state.hasBlockEntity() || !state.getFluidState().isEmpty()
                || state.getDestroySpeed(level, position) < 0.0F;
    }

    private record PositionKey(ServerLevel level, long position) {
    }

    private enum RejectedTicket implements ModificationTicket {
        UNAVAILABLE(Status.UNAVAILABLE),
        CONFLICT(Status.CONFLICT),
        PROTECTED(Status.PROTECTED),
        UNCHANGED(Status.UNCHANGED),
        CAPACITY_REJECTED(Status.CAPACITY_REJECTED);

        private final Status status;

        RejectedTicket(Status status) {
            this.status = status;
        }

        @Override
        public Status status() {
            return status;
        }

        @Override
        public Status commit() {
            return status;
        }

        @Override
        public void close() {
        }
    }

    private final class ActiveTicket implements ModificationTicket {
        private final PositionKey key;
        private final Identifier source;
        private final BlockPos position;
        private final BlockState before;
        private final BlockState expected;
        private final BlockSnapshot previous;
        private final long restoreAt;
        private Status status = Status.READY;

        private ActiveTicket(PositionKey key, Identifier source, BlockPos position, BlockState before,
                             BlockState expected, BlockSnapshot previous, long restoreAt) {
            this.key = key;
            this.source = source;
            this.position = position;
            this.before = before;
            this.expected = expected;
            this.previous = previous;
            this.restoreAt = restoreAt;
        }

        @Override
        public Status status() {
            return status;
        }

        @Override
        public Status commit() {
            return finish(true);
        }

        @Override
        public void close() {
            finish(false);
        }

        private Status finish(boolean committed) {
            requireServerThread(key.level());
            if (status != Status.READY) {
                return status;
            }
            try {
                status = reconcile(committed);
                return status;
            } catch (RuntimeException exception) {
                status = Status.FAILED;
                throw exception;
            } finally {
                active.remove(key, this);
                if (previous == null) {
                    reservedSnapshots--;
                }
            }
        }

        private Status reconcile(boolean committed) {
            ServerLevel level = key.level();
            if (!level.hasChunkAt(position)) {
                return Status.UNAVAILABLE;
            }
            BlockState actual = level.getBlockState(position);
            long deadline = previous == null ? restoreAt : Math.max(restoreAt, previous.restoreAt());
            if (actual.equals(before)) {
                if (!committed) {
                    return Status.CANCELLED;
                }
                if (!actual.equals(expected)) {
                    return Status.FAILED;
                }
                if (previous != null && deadline > previous.restoreAt()) {
                    snapshots.put(previous.reschedule(deadline));
                    return Status.EXTENDED;
                }
                return Status.UNCHANGED;
            }
            BlockState original = previous == null ? before : previous.originalState();
            if (actual.equals(original)) {
                if (previous != null) {
                    snapshots.remove(previous);
                }
            } else {
                snapshots.put(new BlockSnapshot(level, position, original, actual, deadline));
            }
            return actual.equals(expected) ? Status.MODIFIED : Status.FAILED;
        }
    }
}

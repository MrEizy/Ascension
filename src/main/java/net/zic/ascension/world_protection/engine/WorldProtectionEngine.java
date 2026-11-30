package net.zic.ascension.world_protection.engine;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.world_protection.api.ModificationTicket;
import net.zic.ascension.world_protection.api.ModificationTicket.Status;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;
import net.zic.ascension.world_protection.protection.ProtectionRules;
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
        long effectiveDelay = WorldProtectionConfig.effectiveDelay(delayTicks);
        if (!WorldProtectionConfig.ENABLED.get()) {
            return RejectedTicket.DISABLED;
        }
        return ENGINES.computeIfAbsent(server, ignored -> new WorldProtectionEngine())
                .begin(level, source, position, expectedState, effectiveDelay);
    }

    public static boolean isPending(ServerLevel level, BlockPos position) {
        WorldProtectionEngine engine = ENGINES.get(requireServerThread(level));
        return engine != null && engine.snapshots.get(level, position) != null;
    }

    public static boolean isTracked(ServerLevel level, BlockPos position) {
        WorldProtectionEngine engine = ENGINES.get(requireServerThread(level));
        return engine != null && (engine.active.containsKey(new PositionKey(level, position.asLong()))
                || engine.snapshots.get(level, position) != null);
    }

    public static boolean hasTrackedPositions(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        return engine != null && (!engine.active.isEmpty() || engine.snapshots.size() != 0);
    }

    public static void startBenchmark(MinecraftServer server) {
        requireServerThread(server);
        ENGINES.computeIfAbsent(server, ignored -> new WorldProtectionEngine()).snapshots.startBenchmark();
    }

    public static String benchmarkReport(MinecraftServer server, boolean stop) {
        requireServerThread(server);
        WorldProtectionEngine engine = ENGINES.get(server);
        return engine == null ? "WSPE benchmark inactive | pending=0" : engine.snapshots.benchmarkReport(stop);
    }

    private static void requireServerThread(MinecraftServer server) {
        if (!server.isSameThread()) {
            throw new IllegalStateException("World protection must be accessed on the server thread");
        }
    }

    public static void tick(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null) {
            engine.tick++;
            engine.finishOpenTickets();
            RestorationScheduler.tick(engine.snapshots, engine.tick, WorldProtectionConfig.RESTORATION_ATTEMPTS_PER_TICK.get());
        }
    }

    public static void onChunkLoad(ServerLevel level, int x, int z) {
        MinecraftServer server = level.getServer();
        if (!server.isSameThread()) {
            server.execute(() -> onChunkLoad(level, x, z));
            return;
        }
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null) {
            engine.snapshots.onChunkLoad(level, x, z);
        }
    }

    public static void stop(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null) {
            if (engine.snapshots.size() > 0 || !engine.active.isEmpty()) {
                LOGGER.warn("Discarding {} unrestored snapshots and {} open tickets on server stop; persistence is not implemented",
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
        if (previous == null && current.equals(expectedState)) {
            return RejectedTicket.UNCHANGED;
        }
        BlockState original = previous == null ? current : previous.originalState();
        if (!ProtectionRules.allows(level, position, original, current, expectedState)) {
            return RejectedTicket.PROTECTED;
        }
        if (previous == null && snapshots.size() + reservedSnapshots >= WorldProtectionConfig.MAX_PENDING_SNAPSHOTS.get()) {
            return RejectedTicket.CAPACITY_REJECTED;
        }
        long deadline = previous == null ? tick + delayTicks
                : WorldProtectionConfig.EXTEND_ON_REPEATED_DAMAGE.get()
                ? Math.max(tick + delayTicks, previous.restoreAt()) : previous.restoreAt();
        ActiveTicket ticket = new ActiveTicket(key, source, position.immutable(), current, expectedState, previous,
                deadline);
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

    private record PositionKey(ServerLevel level, long position) {
    }

    private enum RejectedTicket implements ModificationTicket {
        DISABLED(Status.DISABLED),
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
            long deadline = restoreAt;
            if (actual.equals(before)) {
                if (!committed) {
                    return Status.CANCELLED;
                }
                if (!actual.equals(expected)) {
                    return Status.FAILED;
                }
                if (previous != null && deadline > previous.restoreAt()) {
                    snapshots.reschedule(previous, deadline);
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
                snapshots.put(level, position, original, actual, deadline);
            }
            return actual.equals(expected) ? Status.MODIFIED : Status.FAILED;
        }
    }
}

package net.zic.ascension.world_protection.engine;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.zic.ascension.world_protection.api.ModificationTicket;
import net.zic.ascension.world_protection.api.ModificationTicket.Status;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;
import net.zic.ascension.world_protection.protection.ProtectionRules;
import net.zic.ascension.world_protection.restoration.RestorationScheduler;
import net.zic.ascension.world_protection.snapshot.BlockSnapshot;
import net.zic.ascension.world_protection.snapshot.SnapshotStore;
import net.zic.ascension.world_protection.storage.ChunkRestorationData;
import net.zic.ascension.world_protection.storage.WorldProtectionStorage;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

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
        WorldProtectionEngine engine = hydrateAt(level, position);
        return engine != null && engine.snapshots.get(level, position) != null;
    }

    public static boolean isTracked(ServerLevel level, BlockPos position) {
        WorldProtectionEngine engine = hydrateAt(level, position);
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
            engine.tick = server.overworld().getGameTime();
            engine.finishOpenTickets();
            RestorationScheduler.tick(engine.snapshots, engine.tick, WorldProtectionConfig.RESTORATION_ATTEMPTS_PER_TICK.get());
        }
    }

    public static void onChunkLoad(ServerLevel level, LevelChunk chunk) {
        MinecraftServer server = level.getServer();
        if (!server.isSameThread()) {
            server.execute(() -> onChunkLoad(level, chunk));
            return;
        }
        ChunkRestorationData data = WorldProtectionStorage.existing(chunk);
        WorldProtectionEngine engine = ENGINES.get(server);
        if (data != null && !data.isEmpty()) {
            engine = ENGINES.computeIfAbsent(server, ignored -> new WorldProtectionEngine());
            engine.hydrate(level, chunk, data);
        }
        if (engine != null) {
            engine.snapshots.onChunkLoad(level, chunk.getPos().x(), chunk.getPos().z());
        }
    }

    private void hydrate(ServerLevel level, LevelChunk chunk, ChunkRestorationData data) {
        if (data.isHydrated() || !data.isReadable()) {
            return;
        }
        for (var record : data.records()) {
            BlockPos position = BlockPos.of(record.packedPosition());
            if ((position.getX() >> 4) != chunk.getPos().x() || (position.getZ() >> 4) != chunk.getPos().z()
                    || !level.isInWorldBounds(position)) {
                LOGGER.error("Invalid WSPE restoration position {} in chunk {}", position, chunk.getPos());
                continue;
            }
            BlockState temporary = record.temporaryState();
            long deadline = record.restoreAt();
            if (record.fallbackState().isPresent() && !chunk.getBlockState(position).equals(temporary)
                    && chunk.getBlockState(position).equals(record.fallbackState().get())) {
                temporary = record.fallbackState().get();
                deadline = record.fallbackRestoreAt();
            }
            BlockSnapshot existing = snapshots.peek(level, record.packedPosition());
            if (existing == null || !existing.originalState().equals(record.originalState())
                    || !existing.temporaryState().equals(temporary) || existing.restoreAt() < deadline) {
                snapshots.put(level, position, record.originalState(), temporary, deadline);
            }
            data.put(snapshots.peek(level, record.packedPosition()));
        }
        data.markHydrated();
    }

    private static WorldProtectionEngine hydrateAt(ServerLevel level, BlockPos position) {
        MinecraftServer server = requireServerThread(level);
        LevelChunk chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
        if (chunk != null) {
            ChunkRestorationData data = WorldProtectionStorage.existing(chunk);
            if (data != null && data.isReadable() && !data.isHydrated() && !data.isEmpty()) {
                WorldProtectionEngine engine = ENGINES.computeIfAbsent(server, ignored -> new WorldProtectionEngine());
                engine.hydrate(level, chunk, data);
            }
        }
        return ENGINES.get(server);
    }

    public static void beforeStop(MinecraftServer server) {
        if (!server.isSameThread()) {
            return;
        }
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null) {
            engine.finishOpenTickets();
        }
    }

    public static void stop(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null) {
            LOGGER.debug("Releasing {} in-memory WSPE snapshots on server stop", engine.snapshots.size());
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
        if (!level.isInWorldBounds(position)) {
            return RejectedTicket.UNAVAILABLE;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
        if (chunk == null) {
            return RejectedTicket.UNAVAILABLE;
        }
        ChunkRestorationData data = WorldProtectionStorage.existing(chunk);
        if (data != null) {
            if (!data.isReadable()) {
                return RejectedTicket.PROTECTED;
            }
            if (!data.isHydrated()) {
                hydrate(level, chunk, data);
            }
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
        long now = level.getServer().overworld().getGameTime();
        long deadline = previous == null ? now + delayTicks
                : WorldProtectionConfig.EXTEND_ON_REPEATED_DAMAGE.get()
                ? Math.max(now + delayTicks, previous.restoreAt()) : previous.restoreAt();
        ActiveTicket ticket = new ActiveTicket(key, source, position.immutable(), current, expectedState, previous,
                deadline, chunk);
        WorldProtectionStorage.put(chunk, new ChunkRestorationData.SavedBlock(position.asLong(), original,
                expectedState, deadline, previous == null ? Optional.empty() : Optional.of(previous.temporaryState()),
                previous == null ? 0 : previous.restoreAt()));
        WorldProtectionStorage.getOrCreate(chunk).markHydrated();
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
        private final LevelChunk chunk;
        private Status status = Status.READY;

        private ActiveTicket(PositionKey key, Identifier source, BlockPos position, BlockState before,
                             BlockState expected, BlockSnapshot previous, long restoreAt, LevelChunk chunk) {
            this.key = key;
            this.source = source;
            this.position = position;
            this.before = before;
            this.expected = expected;
            this.previous = previous;
            this.restoreAt = restoreAt;
            this.chunk = chunk;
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
                if (status == Status.UNAVAILABLE) {
                    WorldProtectionStorage.getOrCreate(chunk).markUnhydrated();
                } else {
                    BlockSnapshot snapshot = snapshots.peek(key.level(), key.position());
                    if (snapshot == null) {
                        WorldProtectionStorage.remove(chunk, key.position());
                    } else {
                        WorldProtectionStorage.put(chunk, snapshot);
                    }
                }
                return status;
            } catch (RuntimeException exception) {
                status = Status.FAILED;
                ChunkRestorationData data = WorldProtectionStorage.existing(chunk);
                if (data != null) {
                    data.markUnhydrated();
                    if (key.level().getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4) == chunk) {
                        hydrate(key.level(), chunk, data);
                    }
                }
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
            if (level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4) != chunk) {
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

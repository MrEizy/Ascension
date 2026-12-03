package net.zic.ascension.world_protection.engine;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.zic.ascension.world_protection.api.ModificationTicket;
import net.zic.ascension.world_protection.api.ModificationTicket.Status;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;
import net.zic.ascension.world_protection.protection.ProtectionRules;
import net.zic.ascension.world_protection.performance.AdaptiveBudget;
import net.zic.ascension.world_protection.restoration.RestorationScheduler;
import net.zic.ascension.world_protection.restoration.RestorationConflictPolicy;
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
    private static final Identifier SECONDARY_SUPPORT_SOURCE = Identifier.parse("wspe:secondary_support");
    private static final Map<MinecraftServer, WorldProtectionEngine> ENGINES = new IdentityHashMap<>();

    private final SnapshotStore snapshots = new SnapshotStore();
    private final Map<PositionKey, ActiveTicket> active = new HashMap<>();
    private final AdaptiveBudget budget = new AdaptiveBudget();
    private long tickStarted;
    private long recoveredSnapshots, recoveredChunks, releasedSnapshots, releasedChunks;
    private long recoveredConflicts, lastReportedConflicts, preventedSourceCandidates;
    private long secondaryAttachmentsCaptured, deferredSecondaryFalls;
    private long lastDiagnosticTick = Long.MIN_VALUE;
    private long lastReportedRecovery, lastReportedRelease;
    private boolean hadPending, drained;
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
            return hasUnreadableData(level, position) ? RejectedTicket.PROTECTED : RejectedTicket.DISABLED;
        }
        return ENGINES.computeIfAbsent(server, ignored -> new WorldProtectionEngine())
                .begin(level, source, position, expectedState, effectiveDelay);
    }

    public static ModificationTicket beginSecondarySupportLoss(ServerLevel level, BlockPos position,
                                                               BlockPos support, BlockState original,
                                                               BlockState replacement) {
        if (!level.getServer().isSameThread() || !WorldProtectionConfig.PROTECT_PENDING_BLOCKS.get()) {
            return RejectedTicket.DISABLED;
        }
        WorldProtectionEngine engine = ENGINES.get(level.getServer());
        if (engine == null || !level.isInWorldBounds(position) || !level.isInWorldBounds(support)) {
            return RejectedTicket.UNAVAILABLE;
        }
        var chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
        var supportChunk = level.getChunkSource().getChunkNow(support.getX() >> 4, support.getZ() >> 4);
        if (chunk == null || supportChunk == null || !chunk.getBlockState(position).equals(original)
                || !supportChunk.getBlockState(support).isAir() || !replacement.isAir()) {
            return RejectedTicket.UNAVAILABLE;
        }
        var supportTicket = engine.active.get(new PositionKey(level, support.asLong()));
        var supportSnapshot = engine.snapshots.peek(level, support.asLong());
        long deadline;
        if (supportTicket != null && !supportTicket.before.isAir() && supportTicket.expected.isAir()) {
            deadline = supportTicket.restoreAt;
        } else if (supportSnapshot != null && !supportSnapshot.originalState().isAir()
                && supportSnapshot.temporaryState().isAir()) {
            deadline = supportSnapshot.restoreAt();
        } else {
            return RejectedTicket.UNAVAILABLE;
        }
        if (engine.active.containsKey(new PositionKey(level, position.asLong()))
                || engine.snapshots.peek(level, position.asLong()) != null) {
            return RejectedTicket.CONFLICT;
        }
        long now = level.getServer().overworld().getGameTime();
        return engine.begin(level, SECONDARY_SUPPORT_SOURCE, position, replacement, Math.max(1L, deadline - now));
    }

    public static boolean shouldDeferSecondaryFall(ServerLevel level, BlockPos support) {
        if (!level.getServer().isSameThread() || !WorldProtectionConfig.PROTECT_PENDING_BLOCKS.get()
                || !level.isInWorldBounds(support) || !hasTrackedPositions(level.getServer())) {
            return false;
        }
        var chunk = level.getChunkSource().getChunkNow(support.getX() >> 4, support.getZ() >> 4);
        if (chunk == null || !FallingBlock.isFree(chunk.getBlockState(support))) {
            return false;
        }
        WorldProtectionEngine engine = hydrateAt(level, support);
        if (engine == null) {
            return false;
        }
        ActiveTicket ticket = engine.active.get(new PositionKey(level, support.asLong()));
        BlockSnapshot snapshot = engine.snapshots.peek(level, support.asLong());
        BlockState original = ticket != null ? (ticket.previous == null ? ticket.before : ticket.previous.originalState())
                : snapshot == null ? null : snapshot.originalState();
        if (original == null || FallingBlock.isFree(original)) {
            return false;
        }
        engine.deferredSecondaryFalls++;
        return true;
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

    private static ChunkRestorationData loadedData(ServerLevel level, BlockPos position) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
        return chunk == null ? null : WorldProtectionStorage.existing(chunk);
    }

    private static boolean hasUnreadableData(ServerLevel level, BlockPos position) {
        ChunkRestorationData data = loadedData(level, position);
        return data != null && !data.isReadable();
    }

    public static boolean isMutationBlocked(ServerLevel level, BlockPos position, boolean protectPending) {
        requireServerThread(level);
        ChunkRestorationData data = loadedData(level, position);
        if (data == null) {
            return false;
        }
        if (!data.isReadable()) {
            return true;
        }
        if (!protectPending) {
            return false;
        }
        var record = data.get(position.asLong());
        return record != null && !record.conflicted();
    }

    public static boolean preventsFluidSource(ServerLevel level, BlockPos position) {
        if (!level.getServer().isSameThread()) {
            return false;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
        if (chunk == null) {
            return false;
        }
        ChunkRestorationData data = WorldProtectionStorage.existing(chunk);
        if (data == null || !WorldProtectionConfig.PROTECT_PENDING_BLOCKS.get()
                || !data.preventsFluidSource(position.asLong())) {
            return false;
        }
        WorldProtectionEngine engine = ENGINES.get(level.getServer());
        if (engine != null) {
            engine.preventedSourceCandidates++;
        }
        return true;
    }

    public static boolean hasTrackedPositions(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        return engine != null && (!engine.active.isEmpty() || engine.snapshots.size() != 0);
    }

    public static String administrativeStatus(MinecraftServer server) {
        requireServerThread(server);
        WorldProtectionEngine engine = ENGINES.get(server);
        return "WSPE | activePending=" + (engine == null ? 0 : engine.snapshots.size())
                + " | openTickets=" + (engine == null ? 0 : engine.active.size())
                + " | Unloaded records and retained conflicts are not included; use status with a region.";
    }

    public enum AdministrativeAction {
        RESTORE, RETRY, FORCE, FORGET
    }

    public enum AdministrativeResult {
        QUEUED, FORGOTTEN, ALREADY_DUE, NOT_FOUND, WRONG_STATUS, UNSAFE, BUSY, UNAVAILABLE, UNREADABLE, MEMORY_PRESSURE
    }

    public static AdministrativeResult administer(ServerLevel level, BlockPos position, AdministrativeAction action) {
        MinecraftServer server = requireServerThread(level);
        if (!level.isInWorldBounds(position)) {
            return AdministrativeResult.UNAVAILABLE;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
        if (chunk == null) {
            return AdministrativeResult.UNAVAILABLE;
        }
        ChunkRestorationData data = WorldProtectionStorage.existing(chunk);
        if (data == null) {
            return AdministrativeResult.NOT_FOUND;
        }
        if (!data.isReadable()) {
            return AdministrativeResult.UNREADABLE;
        }
        WorldProtectionEngine engine = ENGINES.computeIfAbsent(server, ignored -> new WorldProtectionEngine());
        long packed = position.asLong();
        if (engine.active.containsKey(new PositionKey(level, packed))) {
            return AdministrativeResult.BUSY;
        }
        var record = data.get(packed);
        if (record == null) {
            return AdministrativeResult.NOT_FOUND;
        }
        if (record.conflicted() != (action != AdministrativeAction.RESTORE)) {
            return AdministrativeResult.WRONG_STATUS;
        }
        if (action == AdministrativeAction.FORGET) {
            if (engine.snapshots.peek(level, packed) != null) {
                return AdministrativeResult.BUSY;
            }
            WorldProtectionStorage.remove(chunk, packed);
            return AdministrativeResult.FORGOTTEN;
        }
        long now = server.overworld().getGameTime();
        if (action == AdministrativeAction.RESTORE) {
            if (!data.isHydrated()) {
                engine.hydrate(level, chunk, data);
            }
            BlockSnapshot snapshot = engine.snapshots.peek(level, packed);
            if (snapshot == null) {
                return AdministrativeResult.UNAVAILABLE;
            }
            if (snapshot.restoreAt() <= now) {
                return AdministrativeResult.ALREADY_DUE;
            }
            engine.snapshots.reschedule(snapshot, now);
            WorldProtectionStorage.put(chunk, engine.snapshots.peek(level, packed));
            return AdministrativeResult.QUEUED;
        }
        BlockState current = chunk.getBlockState(position);
        if (record.originalState().hasBlockEntity() || current.hasBlockEntity()
                || level.getBlockEntity(position) != null) {
            return AdministrativeResult.UNSAFE;
        }
        boolean safe = current.equals(record.originalState()) || current.equals(record.temporaryState())
                || RestorationConflictPolicy.canRestoreThroughFlow(record.originalState(), record.temporaryState(),
                current, WorldProtectionConfig.PROTECT_PENDING_BLOCKS.get());
        if ((!safe && action != AdministrativeAction.FORCE)
                || (action == AdministrativeAction.FORCE && !current.equals(record.originalState())
                && !ProtectionRules.allowsAdministrativeReplacement(level, position, record.originalState(), current))) {
            return AdministrativeResult.UNSAFE;
        }
        if (engine.snapshots.peek(level, packed) != null) {
            return AdministrativeResult.BUSY;
        }
        if (!engine.budget.admit()) {
            return AdministrativeResult.MEMORY_PRESSURE;
        }
        if (!data.isHydrated()) {
            engine.hydrate(level, chunk, data);
        }
        BlockState expected = action == AdministrativeAction.FORCE ? current : record.temporaryState();
        engine.snapshots.putRecovered(level, position, record.originalState(), expected, now);
        WorldProtectionStorage.put(chunk, engine.snapshots.peek(level, packed));
        return AdministrativeResult.QUEUED;
    }

    public static void startBenchmark(MinecraftServer server) {
        requireServerThread(server);
        ENGINES.computeIfAbsent(server, ignored -> new WorldProtectionEngine()).snapshots.startBenchmark();
    }

    public static String benchmarkReport(MinecraftServer server, boolean stop) {
        requireServerThread(server);
        WorldProtectionEngine engine = ENGINES.get(server);
        return engine == null ? "WSPE benchmark inactive | pending=0" : engine.snapshots.benchmarkReport(stop) + engine.diagnostics();
    }

    private static void requireServerThread(MinecraftServer server) {
        if (!server.isSameThread()) {
            throw new IllegalStateException("World protection must be accessed on the server thread");
        }
    }

    public static void beginTick(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null) {
            engine.tickStarted = System.nanoTime();
        }
    }

    public static void tick(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null) {
            engine.tick = server.overworld().getGameTime();
            engine.finishOpenTickets();
            engine.budget.sampleMemory();
            if (engine.snapshots.size() != 0) {
                long target = server.tickRateManager().nanosecondsPerTick();
                long average = server.getAverageTickTimeNanos();
                long elapsed = engine.tickStarted == 0L ? average
                        : Math.max(average, System.nanoTime() - engine.tickStarted);
                long work = engine.budget.restorationBudget(target, elapsed);
                RestorationScheduler.tick(engine.snapshots, engine.tick, work);
            }
            engine.tickStarted = 0L;
            boolean pending = engine.snapshots.size() != 0;
            engine.drained |= engine.hadPending && !pending;
            engine.hadPending = pending;
            engine.logDiagnostics();
        }
    }

    public static void onChunkLoad(ServerLevel level, LevelChunk chunk) {
        MinecraftServer server = level.getServer();
        if (!server.isSameThread()) {
            server.execute(() -> {
                if (level.getChunkSource().getChunkNow(chunk.getPos().x(), chunk.getPos().z()) == chunk) {
                    onChunkLoad(level, chunk);
                }
            });
            return;
        }
        ChunkRestorationData data = WorldProtectionStorage.existing(chunk);
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null) {
            engine.active.values().removeIf(ticket -> {
                if (ticket.key.level() != level || ticket.chunk == chunk || !ticket.chunk.getPos().equals(chunk.getPos())) {
                    return false;
                }
                ticket.status = Status.UNAVAILABLE;
                return true;
            });
            if ((data == null || !data.isHydrated())
                    && engine.active.values().stream().noneMatch(ticket -> ticket.chunk == chunk)) {
                engine.releaseChunk(level, chunk);
            }
        }
        if (data != null && !data.isEmpty()) {
            engine = ENGINES.computeIfAbsent(server, ignored -> new WorldProtectionEngine());
            engine.hydrate(level, chunk, data);
        }
        if (engine != null) {
            engine.snapshots.onChunkLoad(level, chunk.getPos().x(), chunk.getPos().z());
        }
    }

    public static void onChunkUnload(ServerLevel level, LevelChunk chunk) {
        MinecraftServer server = level.getServer();
        if (!server.isSameThread()) {
            server.execute(() -> {
                if (level.getChunkSource().getChunkNow(chunk.getPos().x(), chunk.getPos().z()) != chunk) {
                    onChunkUnload(level, chunk);
                }
            });
            return;
        }
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine == null) {
            return;
        }
        engine.active.values().removeIf(ticket -> {
            if (ticket.chunk != chunk) {
                return false;
            }
            ticket.status = Status.UNAVAILABLE;
            return true;
        });
        ChunkRestorationData data = WorldProtectionStorage.existing(chunk);
        if (data != null && data.isReadable()) {
            data.detachSnapshots();
        }
        LevelChunk current = level.getChunkSource().getChunkNow(chunk.getPos().x(), chunk.getPos().z());
        if (current != null && current != chunk) {
            return;
        }
        engine.releaseChunk(level, chunk);
    }

    private void releaseChunk(ServerLevel level, LevelChunk chunk) {
        int released = snapshots.releaseChunk(level, chunk.getPos().x(), chunk.getPos().z());
        if (released != 0) {
            releasedSnapshots += released;
            releasedChunks++;
        }
    }

    private String diagnostics() {
        return budget.report() + snapshots.sessionReport() + " | recoveredSnapshots=" + recoveredSnapshots + " | recoveredChunks=" + recoveredChunks
                + " | releasedSnapshots=" + releasedSnapshots + " | releasedChunks=" + releasedChunks
                + " | recoveredConflicts=" + recoveredConflicts + " | preventedSourceCandidates=" + preventedSourceCandidates
                + " | secondaryAttachmentsCaptured=" + secondaryAttachmentsCaptured + " | deferredSecondaryFalls=" + deferredSecondaryFalls
                + " | " + ChunkRestorationData.serializationReport();
    }

    private void logDiagnostics() {
        if (lastDiagnosticTick != Long.MIN_VALUE && tick - lastDiagnosticTick < 100) {
            return;
        }
        if (drained || recoveredSnapshots != lastReportedRecovery || releasedSnapshots != lastReportedRelease
                || recoveredConflicts != lastReportedConflicts) {
            LOGGER.info("WSPE persistence | pending={}{}", snapshots.size(), diagnostics());
            drained = false;
            lastReportedRecovery = recoveredSnapshots;
            lastReportedRelease = releasedSnapshots;
            lastReportedConflicts = recoveredConflicts;
            lastDiagnosticTick = tick;
        }
    }

    private void hydrate(ServerLevel level, LevelChunk chunk, ChunkRestorationData data) {
        if (data.isHydrated() || !data.isReadable()) {
            return;
        }
        int recovered = 0;
        for (var record : data.records()) {
            if (active.containsKey(new PositionKey(level, record.packedPosition()))) {
                continue;
            }
            if (record.conflicted()) {
                BlockSnapshot stale = snapshots.peek(level, record.packedPosition());
                if (stale != null) {
                    snapshots.remove(stale);
                }
                recoveredConflicts++;
                continue;
            }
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
                    || !existing.temporaryState().equals(temporary) || existing.restoreAt() != deadline) {
                snapshots.putRecovered(level, position, record.originalState(), temporary, deadline);
                if (existing == null) {
                    recovered++;
                }
            }
            data.put(snapshots.peek(level, record.packedPosition()));
        }
        data.markHydrated();
        if (recovered != 0) {
            recoveredSnapshots += recovered;
            recoveredChunks++;
        }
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
            LOGGER.info("WSPE shutdown | pending={}{}", engine.snapshots.size(), engine.diagnostics());
            for (ActiveTicket ticket : engine.active.values()) {
                ticket.status = Status.CANCELLED;
            }
            engine.active.clear();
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
            if (!data.isReadable() || data.hasConflict(position.asLong())) {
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
        if (previous == null && !budget.admit()) {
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
        private boolean retainedConflict;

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
                    onChunkUnload(key.level(), chunk);
                } else if (!retainedConflict) {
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
                active.remove(key, this);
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
            } else if (!actual.equals(expected)) {
                WorldProtectionStorage.put(chunk, new ChunkRestorationData.SavedBlock(key.position(), original,
                        expected, deadline, Optional.empty(), 0L, true));
                if (previous != null) {
                    snapshots.remove(previous);
                }
                retainedConflict = true;
                if (snapshots.shouldLogConflict(false)) {
                    LOGGER.warn("WSPE retained unexpected modification | source={} | dimension={} | pos={} | expected={} | encountered={}",
                            source, level.dimension(), position, expected, actual);
                }
                return Status.FAILED;
            } else {
                snapshots.put(level, position, original, expected, deadline);
                if (source.equals(SECONDARY_SUPPORT_SOURCE)) {
                    secondaryAttachmentsCaptured++;
                }
            }
            return actual.equals(expected) ? Status.MODIFIED : Status.FAILED;
        }
    }
}

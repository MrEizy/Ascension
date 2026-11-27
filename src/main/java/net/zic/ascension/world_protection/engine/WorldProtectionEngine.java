package net.zic.ascension.world_protection.engine;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.world_protection.api.WorldModificationRequest;
import net.zic.ascension.world_protection.api.WorldModificationResult;
import net.zic.ascension.world_protection.api.WorldModificationResult.Status;
import net.zic.ascension.world_protection.restoration.RestorationScheduler;
import net.zic.ascension.world_protection.snapshot.BlockSnapshot;
import net.zic.ascension.world_protection.snapshot.SnapshotStore;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class WorldProtectionEngine {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MODIFICATIONS_PER_TICK = 256;
    private static final int RESTORATIONS_PER_TICK = 128;
    private static final int MAX_PENDING_SNAPSHOTS = 100_000;
    private static final int MAX_QUEUED_REQUESTS = 64;
    private static final int MAX_POSITIONS_PER_REQUEST = 2_500_000;
    private static final Map<MinecraftServer, WorldProtectionEngine> ENGINES = new IdentityHashMap<>();

    private final SnapshotStore snapshots = new SnapshotStore();
    private final ArrayDeque<PendingRequest> requests = new ArrayDeque<>();
    private long tick;
    private boolean stopped;
    private boolean processingRequest;

    private WorldProtectionEngine() {
    }

    public static CompletionStage<WorldModificationResult> submit(ServerLevel level, WorldModificationRequest request) {
        MinecraftServer server = requireServerThread(level);
        Objects.requireNonNull(request, "request");
        WorldProtectionEngine engine = ENGINES.computeIfAbsent(server, ignored -> new WorldProtectionEngine());
        PendingRequest pending = new PendingRequest(level, request);
        if (engine.stopped) {
            pending.finish(Status.SERVER_STOPPED);
        } else if (engine.requests.size() + (engine.processingRequest ? 1 : 0) >= MAX_QUEUED_REQUESTS) {
            pending.finish(Status.QUEUE_FULL);
        } else {
            engine.requests.addLast(pending);
        }
        return pending.completion.minimalCompletionStage();
    }

    public static boolean isPending(ServerLevel level, BlockPos position) {
        WorldProtectionEngine engine = ENGINES.get(requireServerThread(level));
        return engine != null && engine.snapshots.get(level, position) != null;
    }

    public static void tick(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine != null && !engine.stopped) {
            engine.tick++;
            RestorationScheduler.tick(engine.snapshots, engine.tick, RESTORATIONS_PER_TICK);
            engine.processRequests();
        }
    }

    public static void stop(MinecraftServer server) {
        WorldProtectionEngine engine = ENGINES.get(server);
        if (engine == null) {
            return;
        }
        engine.stopped = true;
        while (!engine.requests.isEmpty()) {
            engine.requests.removeFirst().finish(Status.SERVER_STOPPED);
        }
        if (engine.snapshots.size() > 0) {
            LOGGER.warn("Discarding {} unrestored world protection snapshots on server stop; Phase 1 has no persistence",
                    engine.snapshots.size());
        }
        ENGINES.remove(server);
    }

    private static MinecraftServer requireServerThread(ServerLevel level) {
        MinecraftServer server = Objects.requireNonNull(level, "level").getServer();
        if (!server.isSameThread()) {
            throw new IllegalStateException("World protection must be accessed on the server thread");
        }
        return server;
    }

    private void processRequests() {
        for (int i = 0; i < MODIFICATIONS_PER_TICK && !requests.isEmpty(); i++) {
            PendingRequest pending = requests.removeFirst();
            processingRequest = true;
            try {
                if (pending.iterator == null) {
                    pending.iterator = pending.request.positions().iterator();
                }
                if (!pending.iterator.hasNext()) {
                    pending.finish(Status.COMPLETED);
                    continue;
                }
                if (pending.processed >= MAX_POSITIONS_PER_REQUEST) {
                    pending.finish(Status.POSITION_LIMIT_REACHED);
                    continue;
                }
                BlockPos position = Objects.requireNonNull(pending.iterator.next(), "position").immutable();
                pending.processed++;
                pending.record(modify(pending.level, position, pending.request));
                requests.addLast(pending);
            } catch (RuntimeException exception) {
                pending.failed++;
                LOGGER.error("World modification request {} failed", pending.request.source(), exception);
                pending.finish(Status.FAILED);
            } finally {
                processingRequest = false;
            }
        }
    }

    private Outcome modify(ServerLevel level, BlockPos position, WorldModificationRequest request) {
        if (!level.isInWorldBounds(position) || !level.hasChunkAt(position)) {
            return Outcome.UNAVAILABLE;
        }
        BlockState current = level.getBlockState(position);
        BlockState replacement = request.replacement();
        BlockSnapshot previous = snapshots.get(level, position);
        if (previous != null && !current.equals(previous.temporaryState())) {
            return Outcome.CONFLICT;
        }
        if (isProtected(level, position, current) || isProtected(level, position, replacement)
                || level.getBlockEntity(position) != null) {
            return Outcome.PROTECTED;
        }
        long restoreAt = tick + request.restorationDelayTicks();
        if (previous != null) {
            restoreAt = Math.max(restoreAt, previous.restoreAt());
        }
        if (current.equals(replacement)) {
            if (previous != null && restoreAt > previous.restoreAt()) {
                snapshots.put(previous.reschedule(restoreAt));
                return Outcome.EXTENDED;
            }
            return Outcome.UNCHANGED;
        }
        if (previous == null && snapshots.size() >= MAX_PENDING_SNAPSHOTS) {
            return Outcome.CAPACITY_REJECTED;
        }
        BlockState original = previous == null ? current : previous.originalState();
        BlockSnapshot snapshot = new BlockSnapshot(level, position, original, replacement, restoreAt);
        snapshots.put(snapshot);
        try {
            level.setBlock(position, replacement, RestorationScheduler.UPDATE_FLAGS);
        } catch (RuntimeException exception) {
            BlockState actual = level.getBlockState(position);
            if (actual.equals(current)) {
                rollbackSnapshot(snapshot, previous);
            } else if (actual.equals(original)) {
                snapshots.remove(snapshot);
            } else if (!actual.equals(replacement)) {
                snapshots.put(new BlockSnapshot(level, position, original, actual, restoreAt));
            }
            throw exception;
        }
        BlockState actual = level.getBlockState(position);
        if (!actual.equals(replacement)) {
            if (actual.equals(current)) {
                rollbackSnapshot(snapshot, previous);
            } else if (actual.equals(original)) {
                snapshots.remove(snapshot);
            } else {
                snapshots.put(new BlockSnapshot(level, position, original, actual, restoreAt));
            }
            return Outcome.FAILED;
        }
        if (actual.equals(original)) {
            snapshots.remove(snapshot);
        }
        return Outcome.MODIFIED;
    }

    private void rollbackSnapshot(BlockSnapshot snapshot, BlockSnapshot previous) {
        if (previous == null) {
            snapshots.remove(snapshot);
        } else {
            snapshots.put(previous);
        }
    }

    private static boolean isProtected(ServerLevel level, BlockPos position, BlockState state) {
        return state.hasBlockEntity() || !state.getFluidState().isEmpty()
                || state.getDestroySpeed(level, position) < 0.0F;
    }

    private enum Outcome {
        MODIFIED, EXTENDED, UNCHANGED, PROTECTED, UNAVAILABLE, CONFLICT, CAPACITY_REJECTED, FAILED
    }

    private static final class PendingRequest {
        private final ServerLevel level;
        private final WorldModificationRequest request;
        private final CompletableFuture<WorldModificationResult> completion = new CompletableFuture<>();
        private Iterator<BlockPos> iterator;
        private int processed;
        private int modified;
        private int extended;
        private int unchanged;
        private int protectedBlocks;
        private int unavailable;
        private int conflicts;
        private int capacityRejected;
        private int failed;

        private PendingRequest(ServerLevel level, WorldModificationRequest request) {
            this.level = level;
            this.request = request;
        }

        private void record(Outcome outcome) {
            switch (outcome) {
                case MODIFIED -> modified++;
                case EXTENDED -> extended++;
                case UNCHANGED -> unchanged++;
                case PROTECTED -> protectedBlocks++;
                case UNAVAILABLE -> unavailable++;
                case CONFLICT -> conflicts++;
                case CAPACITY_REJECTED -> capacityRejected++;
                case FAILED -> failed++;
            }
        }

        private void finish(Status status) {
            completion.complete(new WorldModificationResult(status, modified, extended, unchanged, protectedBlocks,
                    unavailable, conflicts, capacityRejected, failed));
        }
    }
}

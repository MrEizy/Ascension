package net.zic.ascension.world_protection.snapshot;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;
import net.zic.ascension.world_protection.restoration.RestorationOrder;

import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.TreeMap;

public final class SnapshotStore {
    private static final int PARKED_PROBES_PER_INTERVAL = 16;
    private static final long PARKED_PROBE_INTERVAL = 20L;

    private final Map<ServerLevel, DimensionQueue> dimensions = new IdentityHashMap<>();
    private final LinkedHashSet<DimensionQueue> runnableDimensions = new LinkedHashSet<>();
    private final LinkedHashSet<ChunkQueue> parked = new LinkedHashSet<>();
    private int size;
    private long currentTick;
    private long nextProbe;
    private long totalAttempts, totalRestored, totalAlreadyRestored, totalStateConflicts;
    private long totalBlockEntityConflicts, totalUnloadedChunks, totalRetried, totalRestorationNanos;
    private int peakAttemptsPerTick;
    private long totalFlowingFluidRestored, totalSupportDeferred, totalSupportConflicts, totalEntityDeferred;
    private int stateConflictSamples, blockEntityConflictSamples;
    private static final int MAX_CONFLICT_SAMPLES = 16;

    public BlockSnapshot get(ServerLevel level, BlockPos position) {
        var dimension = dimensions.get(level);
        return dimension == null ? null : dimension.snapshots.get(position.asLong());
    }

    public BlockSnapshot peek(ServerLevel level, long position) {
        var dimension = dimensions.get(level);
        return dimension == null ? null : dimension.snapshots.get(position);
    }

    public void put(ServerLevel level, BlockPos position, BlockState originalState, BlockState temporaryState,
                    long restoreAt) {
        var dimension = dimensions.computeIfAbsent(level, DimensionQueue::new);
        long packed = position.asLong();
        BlockSnapshot previous = dimension.snapshots.get(packed);
        ChunkQueue chunk;
        if (previous == null) {
            int x = position.getX() >> 4;
            int z = position.getZ() >> 4;
            long key = ChunkPos.pack(x, z);
            chunk = dimension.chunks.get(key);
            if (chunk == null) {
                chunk = new ChunkQueue(dimension, key, x, z);
                dimension.chunks.put(key, chunk);
            }
        } else {
            chunk = previous.chunk;
        }
        replace(chunk, packed, originalState, temporaryState, restoreAt, previous);
        if (chunk.parked) {
            wake(chunk);
        }
    }

    private void replace(ChunkQueue chunk, long packed, BlockState originalState, BlockState temporaryState,
                         long restoreAt, BlockSnapshot previous) {
        if (previous != null) {
            unlink(previous);
        } else {
            size++;
            chunk.count++;
        }
        BlockSnapshot snapshot = new BlockSnapshot(chunk, packed, originalState, temporaryState, restoreAt);
        chunk.dimension.snapshots.put(packed, snapshot);
        var order = RestorationOrder.of(restoreAt, BlockPos.getY(packed), WorldProtectionConfig.PROGRESSIVE_RESTORATION.get());
        chunk.deadlines.computeIfAbsent(order, DeadlineBucket::new).append(snapshot);
        refresh(chunk);
    }

    public void reschedule(BlockSnapshot snapshot, long restoreAt) {
        if (!isCurrent(snapshot) || snapshot.restoreAt() == restoreAt) {
            return;
        }
        replace(snapshot.chunk, snapshot.packedPosition(), snapshot.originalState(), snapshot.temporaryState(),
                restoreAt, snapshot);
        peek(snapshot.level(), snapshot.packedPosition()).inheritSupportWaits(snapshot);
    }

    private boolean isCurrent(BlockSnapshot snapshot) {
        DimensionQueue dimension = snapshot.chunk.dimension;
        return dimensions.get(dimension.level) == dimension
                && dimension.snapshots.get(snapshot.packedPosition()) == snapshot;
    }

    public void remove(BlockSnapshot snapshot) {
        if (!isCurrent(snapshot)) {
            return;
        }
        ChunkQueue chunk = snapshot.chunk;
        DimensionQueue dimension = chunk.dimension;
        dimension.snapshots.remove(snapshot.packedPosition());
        RestorationOrder completed = snapshot.bucket.order;
        unlink(snapshot);
        paceNextLayer(chunk, completed);
        size--;
        chunk.count--;
        if (chunk.count == 0) {
            parked.remove(chunk);
            chunk.parked = false;
            dimension.chunks.remove(chunk.key);
        }
        refresh(chunk);
        if (dimension.snapshots.isEmpty()) {
            dimensions.remove(dimension.level);
        }
    }

    private static void unlink(BlockSnapshot snapshot) {
        DeadlineBucket bucket = snapshot.bucket;
        bucket.remove(snapshot);
        if (bucket.head == null) {
            snapshot.chunk.deadlines.remove(bucket.order);
        }
    }

    private void paceNextLayer(ChunkQueue chunk, RestorationOrder completed) {
        if (!WorldProtectionConfig.PROGRESSIVE_RESTORATION.get() || chunk.deadlines.isEmpty()
                || !completed.progressive()) {
            return;
        }
        RestorationOrder next = chunk.deadlines.firstKey();
        if (next.progressive() && next.eligibleAt() == completed.eligibleAt()
                && next.layer() > completed.layer()) {
            int interval = WorldProtectionConfig.RESTORATION_LAYER_INTERVAL_TICKS.get();
            chunk.pacedWave = completed.eligibleAt();
            chunk.nextLayerTick = currentTick + interval;
        }
    }

    private void refresh(ChunkQueue chunk) {
        DimensionQueue dimension = chunk.dimension;
        boolean eligible = !chunk.parked && !chunk.deadlines.isEmpty();
        long deadline = Long.MAX_VALUE;
        if (eligible) {
            RestorationOrder first = chunk.deadlines.firstKey();
            deadline = first.eligibleAt();
            if (first.progressive() && first.eligibleAt() == chunk.pacedWave) {
                deadline = Math.max(deadline, chunk.nextLayerTick);
            }
        }
        if (chunk.ready && eligible && deadline <= currentTick) {
            return;
        }
        if (chunk.scheduledAt != Long.MAX_VALUE && eligible && deadline == chunk.scheduledAt) {
            return;
        }
        if (chunk.ready) {
            dimension.ready.remove(chunk);
            chunk.ready = false;
        }
        if (chunk.scheduledAt != Long.MAX_VALUE) {
            var bucket = dimension.future.get(chunk.scheduledAt);
            bucket.remove(chunk);
            if (bucket.isEmpty()) {
                dimension.future.remove(chunk.scheduledAt);
            }
            chunk.scheduledAt = Long.MAX_VALUE;
        }
        if (eligible) {
            if (deadline <= currentTick) {
                dimension.ready.add(chunk);
                chunk.ready = true;
            } else {
                dimension.future.computeIfAbsent(deadline, ignored -> new LinkedHashSet<>()).add(chunk);
                chunk.scheduledAt = deadline;
            }
        }
        if (dimension.ready.isEmpty() && dimension.future.isEmpty()) {
            runnableDimensions.remove(dimension);
        } else {
            runnableDimensions.add(dimension);
        }
    }

    public void beginTick(long tick) {
        currentTick = tick;
        if (parked.isEmpty() || tick < nextProbe) {
            return;
        }
        nextProbe = tick + PARKED_PROBE_INTERVAL;
        int probes = Math.min(parked.size(), PARKED_PROBES_PER_INTERVAL);
        for (int i = 0; i < probes; i++) {
            ChunkQueue chunk = parked.getFirst();
            if (chunk.dimension.level.getChunkSource().getChunkNow(chunk.x, chunk.z) != null) {
                wake(chunk);
            } else {
                parked.addLast(chunk);
            }
        }
    }

    public BlockSnapshot nextDue(long tick) {
        int dimensionsToCheck = runnableDimensions.size();
        for (int i = 0; i < dimensionsToCheck; i++) {
            DimensionQueue dimension = runnableDimensions.getFirst();
            runnableDimensions.addLast(dimension);
            Long earliest = dimension.future.isEmpty() ? null : dimension.future.firstKey();
            if (earliest != null && earliest <= tick) {
                var bucket = dimension.future.get(earliest);
                ChunkQueue chunk = bucket.removeFirst();
                if (bucket.isEmpty()) {
                    dimension.future.remove(earliest);
                }
                chunk.scheduledAt = Long.MAX_VALUE;
                chunk.ready = true;
                dimension.ready.add(chunk);
            }
            if (!dimension.ready.isEmpty()) {
                ChunkQueue chunk = dimension.ready.getFirst();
                dimension.ready.addLast(chunk);
                return chunk.deadlines.get(chunk.deadlines.firstKey()).head;
            }
        }
        return null;
    }

    public void suspend(BlockSnapshot snapshot) {
        if (!isCurrent(snapshot) || snapshot.chunk.parked) {
            return;
        }
        ChunkQueue chunk = snapshot.chunk;
        chunk.parked = true;
        parked.add(chunk);
        refresh(chunk);
    }

    public int releaseChunk(ServerLevel level, int x, int z) {
        DimensionQueue dimension = dimensions.get(level);
        if (dimension == null) {
            return 0;
        }
        ChunkQueue chunk = dimension.chunks.remove(ChunkPos.pack(x, z));
        if (chunk == null) {
            return 0;
        }
        int released = chunk.count;
        for (DeadlineBucket bucket : chunk.deadlines.values()) {
            for (BlockSnapshot snapshot = bucket.head; snapshot != null; snapshot = snapshot.next) {
                dimension.snapshots.remove(snapshot.packedPosition());
            }
        }
        chunk.deadlines.clear();
        if (chunk.parked) {
            parked.remove(chunk);
            chunk.parked = false;
        }
        chunk.count = 0;
        size -= released;
        refresh(chunk);
        if (dimension.snapshots.isEmpty()) {
            dimensions.remove(level);
        }
        return released;
    }

    public void onChunkLoad(ServerLevel level, int x, int z) {
        DimensionQueue dimension = dimensions.get(level);
        if (dimension != null) {
            ChunkQueue chunk = dimension.chunks.get(ChunkPos.pack(x, z));
            if (chunk != null && chunk.parked) {
                wake(chunk);
            }
        }
    }

    private void wake(ChunkQueue chunk) {
        parked.remove(chunk);
        chunk.parked = false;
        refresh(chunk);
    }

    public int size() {
        return size;
    }

    public boolean shouldLogConflict(boolean blockEntity) {
        if (blockEntity) {
            if (blockEntityConflictSamples >= MAX_CONFLICT_SAMPLES) {
                return false;
            }
            blockEntityConflictSamples++;
        } else {
            if (stateConflictSamples >= MAX_CONFLICT_SAMPLES) {
                return false;
            }
            stateConflictSamples++;
        }
        return true;
    }

    public void recordRestoration(int attempts, int restored, int alreadyRestored, int stateConflicts,
                                  int blockEntityConflicts, int unloadedChunks, int retried, int flowingFluidRestored,
                                  int supportDeferred, int supportConflicts, int entityDeferred, long nanos) {
        totalAttempts += attempts;
        totalRestored += restored;
        totalAlreadyRestored += alreadyRestored;
        totalStateConflicts += stateConflicts;
        totalBlockEntityConflicts += blockEntityConflicts;
        totalUnloadedChunks += unloadedChunks;
        totalRetried += retried;
        totalFlowingFluidRestored += flowingFluidRestored;
        totalSupportDeferred += supportDeferred;
        totalSupportConflicts += supportConflicts;
        totalEntityDeferred += entityDeferred;
        totalRestorationNanos += nanos;
        peakAttemptsPerTick = Math.max(peakAttemptsPerTick, attempts);
    }

    public String sessionReport() {
        return " | sessionAttempts=" + totalAttempts + " | sessionRestored=" + totalRestored
                + " | sessionAlreadyRestored=" + totalAlreadyRestored + " | sessionStateConflicts=" + totalStateConflicts
                + " | sessionBlockEntityConflicts=" + totalBlockEntityConflicts + " | sessionUnloadedChunks=" + totalUnloadedChunks
                + " | sessionRetried=" + totalRetried + " | sessionRestorationNanos=" + totalRestorationNanos
                + " | peakAttemptsPerTick=" + peakAttemptsPerTick
                + " | sessionFlowingFluidRestored=" + totalFlowingFluidRestored
                + " | sessionSupportDeferred=" + totalSupportDeferred
                + " | sessionSupportConflicts=" + totalSupportConflicts
                + " | sessionEntityDeferred=" + totalEntityDeferred
                + " | sessionRetainedConflicts=" + (totalStateConflicts + totalBlockEntityConflicts);
    }

    static final class DimensionQueue {
        final ServerLevel level;
        final Long2ObjectOpenHashMap<BlockSnapshot> snapshots = new Long2ObjectOpenHashMap<>();
        final Long2ObjectOpenHashMap<ChunkQueue> chunks = new Long2ObjectOpenHashMap<>();
        final TreeMap<Long, LinkedHashSet<ChunkQueue>> future = new TreeMap<>();
        final LinkedHashSet<ChunkQueue> ready = new LinkedHashSet<>();

        DimensionQueue(ServerLevel level) {
            this.level = level;
        }
    }

    static final class ChunkQueue {
        final DimensionQueue dimension;
        final long key;
        final int x, z;
        final TreeMap<RestorationOrder, DeadlineBucket> deadlines = new TreeMap<>();
        int count;
        long scheduledAt = Long.MAX_VALUE;
        long pacedWave = Long.MIN_VALUE;
        long nextLayerTick;
        boolean ready;
        boolean parked;

        ChunkQueue(DimensionQueue dimension, long key, int x, int z) {
            this.dimension = dimension;
            this.key = key;
            this.x = x;
            this.z = z;
        }
    }

    static final class DeadlineBucket {
        final RestorationOrder order;
        BlockSnapshot head, tail;

        DeadlineBucket(RestorationOrder order) {
            this.order = order;
        }

        void append(BlockSnapshot snapshot) {
            snapshot.bucket = this;
            snapshot.previous = tail;
            if (tail == null) {
                head = snapshot;
            } else {
                tail.next = snapshot;
            }
            tail = snapshot;
        }

        void remove(BlockSnapshot snapshot) {
            if (snapshot.previous == null) {
                head = snapshot.next;
            } else {
                snapshot.previous.next = snapshot.next;
            }
            if (snapshot.next == null) {
                tail = snapshot.previous;
            } else {
                snapshot.next.previous = snapshot.previous;
            }
            snapshot.previous = null;
            snapshot.next = null;
            snapshot.bucket = null;
        }
    }

}

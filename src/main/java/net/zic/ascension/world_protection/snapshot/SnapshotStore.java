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
    private int chunks;
    private int parkedSnapshots;
    private long currentTick;
    private long nextProbe;
    private Benchmark benchmark;
    private long totalAttempts, totalRestored, totalAlreadyRestored, totalStateConflicts;
    private long totalBlockEntityConflicts, totalUnloadedChunks, totalRetried, totalRestorationNanos;
    private int peakAttemptsPerTick;
    private long totalFlowingFluidRestored, totalSupportDeferred, totalSupportConflicts, totalEntityDeferred;
    private int stateConflictSamples, blockEntityConflictSamples;
    private static final int MAX_CONFLICT_SAMPLES = 16;

    public BlockSnapshot get(ServerLevel level, BlockPos position) {
        long start = benchmark == null ? 0 : System.nanoTime();
        var dimension = dimensions.get(level);
        BlockSnapshot snapshot = dimension == null ? null : dimension.snapshots.get(position.asLong());
        if (benchmark != null) {
            benchmark.lookups++;
            benchmark.lookupNanos += System.nanoTime() - start;
        }
        return snapshot;
    }

    public BlockSnapshot peek(ServerLevel level, long position) {
        var dimension = dimensions.get(level);
        return dimension == null ? null : dimension.snapshots.get(position);
    }

    public void put(ServerLevel level, BlockPos position, BlockState originalState, BlockState temporaryState,
                    long restoreAt) {
        put(level, position, originalState, temporaryState, restoreAt, false);
    }

    public void putRecovered(ServerLevel level, BlockPos position, BlockState originalState, BlockState temporaryState,
                             long restoreAt) {
        put(level, position, originalState, temporaryState, restoreAt, true);
    }

    private void put(ServerLevel level, BlockPos position, BlockState originalState, BlockState temporaryState,
                     long restoreAt, boolean recovered) {
        long start = benchmark == null ? 0 : System.nanoTime();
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
                chunks++;
            }
        } else {
            chunk = previous.chunk;
        }
        replace(chunk, packed, originalState, temporaryState, restoreAt, previous, start, recovered);
        if (chunk.parked) {
            wake(chunk);
        }
    }

    private void replace(ChunkQueue chunk, long packed, BlockState originalState, BlockState temporaryState,
                         long restoreAt, BlockSnapshot previous, long start, boolean recovered) {
        if (previous != null) {
            unlink(previous);
        } else {
            size++;
            chunk.count++;
            if (chunk.parked) {
                parkedSnapshots++;
            }
        }
        BlockSnapshot snapshot = new BlockSnapshot(chunk, packed, originalState, temporaryState, restoreAt);
        chunk.dimension.snapshots.put(packed, snapshot);
        var order = RestorationOrder.of(restoreAt, BlockPos.getY(packed), WorldProtectionConfig.PROGRESSIVE_RESTORATION.get());
        chunk.deadlines.computeIfAbsent(order, DeadlineBucket::new).append(snapshot);
        refresh(chunk);
        if (benchmark != null) {
            if (previous == null) {
                if (recovered) {
                    benchmark.recovered++;
                } else {
                    benchmark.captures++;
                }
                benchmark.peak = Math.max(benchmark.peak, size);
            } else {
                benchmark.updates++;
            }
            benchmark.putNanos += System.nanoTime() - start;
        }
    }

    public void reschedule(BlockSnapshot snapshot, long restoreAt) {
        if (!isCurrent(snapshot) || snapshot.restoreAt() == restoreAt) {
            return;
        }
        long start = benchmark == null ? 0 : System.nanoTime();
        replace(snapshot.chunk, snapshot.packedPosition(), snapshot.originalState(), snapshot.temporaryState(),
                restoreAt, snapshot, start, false);
        peek(snapshot.level(), snapshot.packedPosition()).inheritSupportWaits(snapshot);
    }

    private boolean isCurrent(BlockSnapshot snapshot) {
        DimensionQueue dimension = snapshot.chunk.dimension;
        return dimensions.get(dimension.level) == dimension
                && dimension.snapshots.get(snapshot.packedPosition()) == snapshot;
    }

    public void remove(BlockSnapshot snapshot) {
        long start = benchmark == null ? 0 : System.nanoTime();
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
        if (chunk.parked) {
            parkedSnapshots--;
        }
        if (chunk.count == 0) {
            parked.remove(chunk);
            chunk.parked = false;
            dimension.chunks.remove(chunk.key);
            chunks--;
        }
        refresh(chunk);
        if (dimension.snapshots.isEmpty()) {
            dimensions.remove(dimension.level);
        }
        if (benchmark != null) {
            benchmark.removals++;
            benchmark.removeNanos += System.nanoTime() - start;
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
            if (benchmark != null) {
                benchmark.chunkProbes++;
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
        parkedSnapshots += chunk.count;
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
            parkedSnapshots -= released;
            chunk.parked = false;
        }
        chunk.count = 0;
        size -= released;
        if (benchmark != null) {
            benchmark.released += released;
        }
        chunks--;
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
        parkedSnapshots -= chunk.count;
        refresh(chunk);
        if (benchmark != null) {
            benchmark.chunkWakes++;
        }
    }

    public int size() {
        return size;
    }

    public void startBenchmark() {
        benchmark = new Benchmark(size);
        stateConflictSamples = 0;
        blockEntityConflictSamples = 0;
    }

    public boolean isBenchmarking() {
        return benchmark != null;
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
        if (benchmark != null) {
            benchmark.attempts += attempts;
            benchmark.flowingFluidRestored += flowingFluidRestored;
            benchmark.supportDeferred += supportDeferred;
            benchmark.supportConflicts += supportConflicts;
            benchmark.entityDeferred += entityDeferred;
            benchmark.peakAttemptsPerTick = Math.max(benchmark.peakAttemptsPerTick, attempts);
            benchmark.restored += restored;
            benchmark.alreadyRestored += alreadyRestored;
            benchmark.stateConflicts += stateConflicts;
            benchmark.blockEntityConflicts += blockEntityConflicts;
            benchmark.unloadedChunks += unloadedChunks;
            benchmark.retried += retried;
            benchmark.restorationNanos += nanos;
        }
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

    public String benchmarkReport(boolean stop) {
        Benchmark b = benchmark;
        if (b == null) {
            return "WSPE benchmark inactive | pending=" + size + " | parkedSnapshots=" + parkedSnapshots;
        }
        String report = String.format(java.util.Locale.ROOT,
                "WSPE benchmark | seconds=%.2f | pending=%d | peak=%d | dimensions=%d | captures=%d | updates=%d | removals=%d"
                        + " | lookups=%d | lookupAvgNs=%.1f | putAvgNs=%.1f | removeAvgNs=%.1f"
                        + " | restorationAttempts=%d | restored=%d | discarded=%d | retried=%d | restorationMs=%.3f | restorationAvgNs=%.1f"
                        + " | alreadyRestored=%d | stateConflicts=%d | blockEntityConflicts=%d | unloadedChunks=%d"
                        + " | trackedChunks=%d | parkedChunks=%d | parkedSnapshots=%d | chunkWakes=%d | chunkProbes=%d",
                (System.nanoTime() - b.started) / 1_000_000_000.0, size, b.peak, dimensions.size(), b.captures,
                b.updates, b.removals, b.lookups, average(b.lookupNanos, b.lookups),
                average(b.putNanos, b.captures + b.recovered + b.updates), average(b.removeNanos, b.removals),
                b.attempts, b.restored, 0,
                b.retried, b.restorationNanos / 1_000_000.0, average(b.restorationNanos, b.attempts),
                b.alreadyRestored, b.stateConflicts, b.blockEntityConflicts, b.unloadedChunks,
                chunks, parked.size(), parkedSnapshots, b.chunkWakes, b.chunkProbes);
        report += " | initialPending=" + b.initialPending + " | benchmarkRecovered=" + b.recovered
                + " | benchmarkReleased=" + b.released + " | flowingFluidRestored=" + b.flowingFluidRestored
                + " | benchmarkPeakAttemptsPerTick=" + b.peakAttemptsPerTick
                + " | supportDeferred=" + b.supportDeferred + " | supportConflicts=" + b.supportConflicts
                + " | entityDeferred=" + b.entityDeferred
                + " | retainedConflicts=" + (b.stateConflicts + b.blockEntityConflicts);
        if (stop) {
            benchmark = null;
        }
        return report;
    }

    private static double average(long nanos, long count) {
        return count == 0 ? 0 : (double) nanos / count;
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

    private static final class Benchmark {
        private final long started = System.nanoTime();
        private int peak, peakAttemptsPerTick;
        private long flowingFluidRestored, recovered, released, supportDeferred, supportConflicts, entityDeferred;
        private final int initialPending;
        private long captures, updates, removals, lookups, lookupNanos, putNanos, removeNanos;
        private long attempts, restored, alreadyRestored, stateConflicts, blockEntityConflicts, unloadedChunks;
        private long retried, restorationNanos, chunkWakes, chunkProbes;

        private Benchmark(int size) {
            initialPending = size;
            peak = size;
        }
    }
}

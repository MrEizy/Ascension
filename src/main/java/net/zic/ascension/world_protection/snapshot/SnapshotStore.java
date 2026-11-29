package net.zic.ascension.world_protection.snapshot;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.NavigableSet;
import java.util.TreeSet;

public final class SnapshotStore {
    private final Map<ServerLevel, Long2ObjectOpenHashMap<BlockSnapshot>> dimensions = new IdentityHashMap<>();
    private final NavigableSet<BlockSnapshot> scheduled = new TreeSet<>(Comparator
            .comparingLong(BlockSnapshot::restoreAt)
            .thenComparingLong(BlockSnapshot::sequence));
    private int size;
    private long sequence;
    private Benchmark benchmark;

    public BlockSnapshot get(ServerLevel level, BlockPos position) {
        long start = benchmark == null ? 0 : System.nanoTime();
        BlockSnapshot snapshot = get(level, position.asLong());
        if (benchmark != null) {
            benchmark.lookups++;
            benchmark.lookupNanos += System.nanoTime() - start;
        }
        return snapshot;
    }

    private BlockSnapshot get(ServerLevel level, long position) {
        var snapshots = dimensions.get(level);
        return snapshots == null ? null : snapshots.get(position);
    }

    public void put(ServerLevel level, BlockPos position, BlockState originalState, BlockState temporaryState,
                    long restoreAt) {
        put(level, position.asLong(), originalState, temporaryState, restoreAt);
    }

    private void put(ServerLevel level, long position, BlockState originalState, BlockState temporaryState,
                     long restoreAt) {
        long start = benchmark == null ? 0 : System.nanoTime();
        var snapshots = dimensions.computeIfAbsent(level, ignored -> new Long2ObjectOpenHashMap<>());
        BlockSnapshot snapshot = new BlockSnapshot(level, position, originalState, temporaryState, restoreAt, sequence++);
        BlockSnapshot previous = snapshots.put(position, snapshot);
        if (previous != null) {
            scheduled.remove(previous);
        } else {
            size++;
        }
        scheduled.add(snapshot);
        if (benchmark != null) {
            if (previous == null) {
                benchmark.captures++;
                benchmark.peak = Math.max(benchmark.peak, size);
            } else {
                benchmark.updates++;
            }
            benchmark.putNanos += System.nanoTime() - start;
        }
    }

    public void reschedule(BlockSnapshot snapshot, long restoreAt) {
        if (get(snapshot.level(), snapshot.packedPosition()) == snapshot) {
            put(snapshot.level(), snapshot.packedPosition(), snapshot.originalState(), snapshot.temporaryState(), restoreAt);
        }
    }

    public void remove(BlockSnapshot snapshot) {
        long start = benchmark == null ? 0 : System.nanoTime();
        var snapshots = dimensions.get(snapshot.level());
        if (snapshots == null || snapshots.get(snapshot.packedPosition()) != snapshot) {
            return;
        }
        snapshots.remove(snapshot.packedPosition());
        scheduled.remove(snapshot);
        size--;
        if (snapshots.isEmpty()) {
            dimensions.remove(snapshot.level());
        }
        if (benchmark != null) {
            benchmark.removals++;
            benchmark.removeNanos += System.nanoTime() - start;
        }
    }

    public BlockSnapshot nextDue(long tick) {
        if (scheduled.isEmpty()) {
            return null;
        }
        BlockSnapshot snapshot = scheduled.first();
        return snapshot.restoreAt() <= tick ? snapshot : null;
    }

    public int size() {
        return size;
    }

    public void startBenchmark() {
        benchmark = new Benchmark(size);
    }

    public boolean isBenchmarking() {
        return benchmark != null;
    }

    public void recordRestoration(int attempts, int restored, int discarded, int retried, long nanos) {
        if (benchmark != null) {
            benchmark.attempts += attempts;
            benchmark.restored += restored;
            benchmark.discarded += discarded;
            benchmark.retried += retried;
            benchmark.restorationNanos += nanos;
        }
    }

    public String benchmarkReport(boolean stop) {
        Benchmark b = benchmark;
        if (b == null) {
            return "WSPE benchmark inactive | pending=" + size;
        }
        String report = String.format(java.util.Locale.ROOT,
                "WSPE benchmark | seconds=%.2f | pending=%d | peak=%d | dimensions=%d | captures=%d | updates=%d | removals=%d"
                        + " | lookups=%d | lookupAvgNs=%.1f | putAvgNs=%.1f | removeAvgNs=%.1f"
                        + " | restorationAttempts=%d | restored=%d | discarded=%d | retried=%d | restorationMs=%.3f | restorationAvgNs=%.1f",
                (System.nanoTime() - b.started) / 1_000_000_000.0, size, b.peak, dimensions.size(), b.captures,
                b.updates, b.removals, b.lookups, average(b.lookupNanos, b.lookups),
                average(b.putNanos, b.captures + b.updates), average(b.removeNanos, b.removals),
                b.attempts, b.restored, b.discarded, b.retried, b.restorationNanos / 1_000_000.0,
                average(b.restorationNanos, b.attempts));
        if (stop) {
            benchmark = null;
        }
        return report;
    }

    private static double average(long nanos, long count) {
        return count == 0 ? 0 : (double) nanos / count;
    }

    private static final class Benchmark {
        private final long started = System.nanoTime();
        private int peak;
        private long captures, updates, removals, lookups, lookupNanos, putNanos, removeNanos;
        private long attempts, restored, discarded, retried, restorationNanos;

        private Benchmark(int size) {
            peak = size;
        }
    }
}

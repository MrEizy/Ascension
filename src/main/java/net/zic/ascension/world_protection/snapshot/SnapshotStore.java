package net.zic.ascension.world_protection.snapshot;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.NavigableSet;
import java.util.TreeSet;

public final class SnapshotStore {
    private final Map<Key, Entry> snapshots = new HashMap<>();
    private final NavigableSet<Entry> scheduled = new TreeSet<>(Comparator
            .comparingLong((Entry entry) -> entry.snapshot().restoreAt())
            .thenComparingLong(Entry::sequence));
    private long sequence;

    public BlockSnapshot get(ServerLevel level, BlockPos position) {
        Entry entry = snapshots.get(new Key(level, position.asLong()));
        return entry == null ? null : entry.snapshot();
    }

    public void put(BlockSnapshot snapshot) {
        Entry entry = new Entry(snapshot, sequence++);
        Entry previous = snapshots.put(key(snapshot), entry);
        if (previous != null) {
            scheduled.remove(previous);
        }
        scheduled.add(entry);
    }

    public void remove(BlockSnapshot snapshot) {
        Key key = key(snapshot);
        Entry current = snapshots.get(key);
        if (current != null && current.snapshot() == snapshot) {
            snapshots.remove(key);
            scheduled.remove(current);
        }
    }

    public BlockSnapshot nextDue(long tick) {
        if (scheduled.isEmpty()) {
            return null;
        }
        BlockSnapshot snapshot = scheduled.first().snapshot();
        return snapshot.restoreAt() <= tick ? snapshot : null;
    }

    public int size() {
        return snapshots.size();
    }

    private static Key key(BlockSnapshot snapshot) {
        return new Key(snapshot.level(), snapshot.position().asLong());
    }

    private record Key(ServerLevel level, long position) {
    }

    private record Entry(BlockSnapshot snapshot, long sequence) {
    }
}

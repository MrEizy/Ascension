package net.zic.ascension.world_protection.storage;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

final class PaletteRestorationCodec {
    private PaletteRestorationCodec() {
    }

    static CompoundTag encode(int version, Collection<RestorationRecord> records) {
        int size = records.size();
        var palette = new ArrayList<BlockState>();
        var indices = new Object2IntOpenHashMap<BlockState>();
        indices.defaultReturnValue(-1);
        long[] positions = new long[size];
        long[] deadlines = new long[size];
        int[] states = new int[Math.multiplyExact(size, 2)];
        var fallbacks = new LongArrayList();
        var conflicts = new IntArrayList();
        int i = 0;
        for (RestorationRecord record : records) {
            if (record.restoreAt() < 0 || record.fallbackRestoreAt() < 0) {
                throw new IllegalArgumentException("Negative WSPE restoration deadline");
            }
            positions[i] = record.packedPosition();
            deadlines[i] = record.restoreAt();
            states[2 * i] = index(record.originalState(), palette, indices);
            states[2 * i + 1] = index(record.temporaryState(), palette, indices);
            var fallback = record.fallbackState();
            if (fallback.isPresent() || record.fallbackRestoreAt() != 0L) {
                fallbacks.add(i);
                fallbacks.add(fallback.isPresent() ? index(fallback.get(), palette, indices) : -1);
                fallbacks.add(record.fallbackRestoreAt());
            }
            if (record.conflicted()) {
                conflicts.add(i);
            }
            i++;
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", version);
        tag.put("palette", BlockState.CODEC.listOf().encodeStart(NbtOps.INSTANCE, palette).result().orElseThrow());
        tag.putLongArray("positions", positions);
        tag.putLongArray("deadlines", deadlines);
        tag.putIntArray("states", states);
        tag.putLongArray("fallbacks", fallbacks.toLongArray());
        tag.putIntArray("conflicts", conflicts.toIntArray());
        return tag;
    }

    static List<RestorationRecord> decode(CompoundTag tag) {
        var paletteTag = tag.get("palette");
        if (paletteTag == null) {
            throw new IllegalArgumentException("Missing WSPE state palette");
        }
        List<BlockState> palette = BlockState.CODEC.listOf().parse(NbtOps.INSTANCE, paletteTag).result().orElseThrow();
        long[] positions = tag.getLongArray("positions").orElseThrow();
        long[] deadlines = tag.getLongArray("deadlines").orElseThrow();
        int[] states = tag.getIntArray("states").orElseThrow();
        long[] fallbacks = tag.getLongArray("fallbacks").orElseThrow();
        int[] conflicts = tag.getIntArray("conflicts").orElseThrow();
        int size = positions.length;
        if (deadlines.length != size || states.length != 2L * size || fallbacks.length % 3 != 0
                || fallbacks.length / 3 > size || conflicts.length > size) {
            throw new IllegalArgumentException("Invalid WSPE restoration array lengths");
        }
        var result = new ArrayList<RestorationRecord>(size);
        int fallbackOffset = 0;
        int conflictOffset = 0;
        for (int i = 0; i < size; i++) {
            long deadline = deadlines[i];
            if (deadline < 0) {
                throw new IllegalArgumentException("Negative WSPE restoration deadline");
            }
            Optional<BlockState> fallback = Optional.empty();
            long fallbackDeadline = 0;
            if (fallbackOffset < fallbacks.length && fallbacks[fallbackOffset] == i) {
                int fallbackIndex = Math.toIntExact(fallbacks[fallbackOffset + 1]);
                if (fallbackIndex != -1) {
                    fallback = Optional.of(palette.get(fallbackIndex));
                }
                fallbackDeadline = fallbacks[fallbackOffset + 2];
                if (fallbackDeadline < 0) {
                    throw new IllegalArgumentException("Negative WSPE fallback deadline");
                }
                fallbackOffset += 3;
            }
            boolean conflicted = conflictOffset < conflicts.length && conflicts[conflictOffset] == i;
            if (conflicted) {
                conflictOffset++;
            }
            result.add(new ChunkRestorationData.SavedBlock(positions[i], palette.get(states[2 * i]),
                    palette.get(states[2 * i + 1]), deadline, fallback, fallbackDeadline, conflicted));
        }
        if (fallbackOffset != fallbacks.length || conflictOffset != conflicts.length) {
            throw new IllegalArgumentException("Invalid WSPE sparse record indices");
        }
        return result;
    }

    private static int index(BlockState state, List<BlockState> palette, Object2IntOpenHashMap<BlockState> indices) {
        int existing = indices.getInt(state);
        if (existing >= 0) {
            return existing;
        }
        int next = palette.size();
        palette.add(state);
        indices.put(state, next);
        return next;
    }
}

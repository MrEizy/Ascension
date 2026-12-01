package net.zic.ascension.world_protection.storage;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.LongAdder;

public final class ChunkRestorationData {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int FORMAT_VERSION = 2;
    private static final LongAdder ENCODE_COUNT = new LongAdder();
    private static final LongAdder ENCODE_NANOS = new LongAdder();
    private static final LongAdder DECODE_COUNT = new LongAdder();
    private static final LongAdder DECODE_NANOS = new LongAdder();
    private final Long2ObjectOpenHashMap<RestorationRecord> records = new Long2ObjectOpenHashMap<>();
    private boolean hydrated;
    private CompoundTag unreadable;

    private static final Codec<Long> NON_NEGATIVE_LONG = Codec.LONG.validate(
            value -> value >= 0L ? DataResult.success(value) : DataResult.error(() -> "Negative restoration deadline: " + value)
    );

    private static final MapCodec<ChunkRestorationData> VERSION_ONE = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(1, 1).fieldOf("version").forGetter(data -> 1),
            SavedBlock.CODEC.listOf().fieldOf("blocks").forGetter(ChunkRestorationData::encodeRecords)
    ).apply(instance, ChunkRestorationData::new));

    public static final MapCodec<ChunkRestorationData> CODEC = CompoundTag.CODEC.fieldOf("data")
            .xmap(ChunkRestorationData::decode, ChunkRestorationData::encode);

    public ChunkRestorationData() {
    }

    private ChunkRestorationData(int version, List<RestorationRecord> blocks) {
        for (RestorationRecord block : blocks) {
            if (records.put(block.packedPosition(), block) != null) {
                throw new IllegalArgumentException("Duplicate WSPE restoration position " + block.packedPosition());
            }
        }
    }

    private static ChunkRestorationData decode(CompoundTag tag) {
        long started = System.nanoTime();
        try {
            int version = tag.getIntOr("version", -1);
            if (version == 1) {
                return VERSION_ONE.codec().parse(NbtOps.INSTANCE, tag).result().orElseThrow();
            }
            if (version == FORMAT_VERSION) {
                return new ChunkRestorationData(version, PaletteRestorationCodec.decode(tag));
            }
        } catch (RuntimeException exception) {
            LOGGER.error("Failed to decode WSPE restoration data", exception);
        } finally {
            DECODE_COUNT.increment();
            DECODE_NANOS.add(System.nanoTime() - started);
        }
        LOGGER.error("Unreadable WSPE restoration data retained without modification; check block registries and storage version");
        ChunkRestorationData data = new ChunkRestorationData();
        data.unreadable = tag.copy();
        return data;
    }

    private synchronized CompoundTag encode() {
        long started = System.nanoTime();
        try {
            if (unreadable != null) {
                return unreadable.copy();
            }
            return PaletteRestorationCodec.encode(FORMAT_VERSION, records.values());
        } finally {
            ENCODE_COUNT.increment();
            ENCODE_NANOS.add(System.nanoTime() - started);
        }
    }

    public static String serializationReport() {
        return "jvmEncodedChunks=" + ENCODE_COUNT.sum() + " | jvmEncodeNanos=" + ENCODE_NANOS.sum()
                + " | jvmDecodedChunks=" + DECODE_COUNT.sum() + " | jvmDecodeNanos=" + DECODE_NANOS.sum();
    }

    public synchronized void detachSnapshots() {
        records.replaceAll((position, record) -> SavedBlock.copyOf(record));
        hydrated = false;
    }

    public boolean isReadable() {
        return unreadable == null;
    }

    public synchronized boolean isEmpty() {
        return unreadable == null && records.isEmpty();
    }

    public synchronized void put(RestorationRecord record) {
        if (!isReadable()) {
            throw new IllegalStateException("Cannot replace unreadable WSPE restoration data");
        }
        records.put(record.packedPosition(), record);
    }

    public synchronized boolean preventsFluidSource(long position) {
        RestorationRecord record = records.get(position);
        return record != null && !record.conflicted() && record.temporaryState().isAir()
                && !record.originalState().isAir() && !record.originalState().hasBlockEntity()
                && record.originalState().getFluidState().isEmpty();
    }

    public synchronized RestorationRecord get(long position) {
        return records.get(position);
    }

    public synchronized int size() {
        return records.size();
    }

    public synchronized boolean hasConflict(long position) {
        RestorationRecord record = records.get(position);
        return record != null && record.conflicted();
    }

    public synchronized void remove(long position) {
        records.remove(position);
    }

    public synchronized List<RestorationRecord> records() {
        return new ArrayList<>(records.values());
    }

    public boolean isHydrated() {
        return hydrated;
    }

    public void markHydrated() {
        hydrated = true;
    }

    public void markUnhydrated() {
        hydrated = false;
    }

    private synchronized List<RestorationRecord> encodeRecords() {
        return new ArrayList<>(records.values());
    }

    public record SavedBlock(long packedPosition, BlockState originalState, BlockState temporaryState,
                             long restoreAt, Optional<BlockState> fallbackState,
                             long fallbackRestoreAt, boolean conflicted) implements RestorationRecord {
        public SavedBlock(long packedPosition, BlockState originalState, BlockState temporaryState,
                          long restoreAt, Optional<BlockState> fallbackState, long fallbackRestoreAt) {
            this(packedPosition, originalState, temporaryState, restoreAt, fallbackState, fallbackRestoreAt, false);
        }

        private static final Codec<RestorationRecord> CODEC = RecordCodecBuilder.<RestorationRecord>create(instance -> instance.group(
                Codec.LONG.fieldOf("position").forGetter(RestorationRecord::packedPosition),
                BlockState.CODEC.fieldOf("original").forGetter(RestorationRecord::originalState),
                BlockState.CODEC.fieldOf("temporary").forGetter(RestorationRecord::temporaryState),
                NON_NEGATIVE_LONG.fieldOf("restore_at").forGetter(RestorationRecord::restoreAt),
                BlockState.CODEC.optionalFieldOf("fallback").forGetter(RestorationRecord::fallbackState),
                NON_NEGATIVE_LONG.optionalFieldOf("fallback_restore_at", 0L).forGetter(RestorationRecord::fallbackRestoreAt)
        ).apply(instance, SavedBlock::new));

        static SavedBlock copyOf(RestorationRecord record) {
            if (record instanceof SavedBlock saved) {
                return saved;
            }
            return new SavedBlock(record.packedPosition(), record.originalState(), record.temporaryState(),
                    record.restoreAt(), record.fallbackState(), record.fallbackRestoreAt(), record.conflicted());
        }
    }
}

package net.zic.ascension.world_protection.storage;

import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class WorldProtectionStorage {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, "wspe");
    private static final Supplier<AttachmentType<ChunkRestorationData>> RESTORATION = ATTACHMENTS.register(
            "restoration", () -> AttachmentType.builder(ChunkRestorationData::new)
                    .serialize(ChunkRestorationData.CODEC, data -> !data.isEmpty()).build());

    private WorldProtectionStorage() {
    }

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
    }

    public static ChunkRestorationData existing(LevelChunk chunk) {
        return chunk.getExistingDataOrNull(RESTORATION);
    }

    public static ChunkRestorationData getOrCreate(LevelChunk chunk) {
        return chunk.getData(RESTORATION);
    }

    public static void put(LevelChunk chunk, RestorationRecord record) {
        ChunkRestorationData data = getOrCreate(chunk);
        data.put(record);
        chunk.markUnsaved();
    }

    public static void remove(LevelChunk chunk, long position) {
        ChunkRestorationData data = existing(chunk);
        if (data != null && data.isReadable()) {
            data.remove(position);
            if (data.isEmpty()) {
                chunk.removeData(RESTORATION);
            }
            chunk.markUnsaved();
        }
    }
}

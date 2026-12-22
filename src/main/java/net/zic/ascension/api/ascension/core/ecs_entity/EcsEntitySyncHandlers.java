package net.zic.ascension.api.ascension.core.ecs_entity;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.RegistryAccess;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SyncHandler;

public class EcsEntitySyncHandlers {
    // syncs every ecsEntity
    public static class FullPatchSyncHandler implements SyncHandler<EcsEntityHolder> {
        @Override
        public void decode(EcsEntityHolder existingEncodable, ByteBuf buf, RegistryAccess access) {
            existingEncodable.decodeFull(buf, access);
        }

        @Override
        public void encode(EcsEntityHolder encodable, ByteBuf buf, RegistryAccess access) {
            encodable.encodeFull(buf, access);
        }
    }

    // syncs only the dirty and removed ecsEntitys
    public static class PartialPatchSyncHandler implements SyncHandler<EcsEntityHolder> {
        @Override
        public void decode(EcsEntityHolder existingEncodable, ByteBuf buf, RegistryAccess access) {
            existingEncodable.decodePartial(buf, access);
        }

        @Override
        public void encode(EcsEntityHolder encodable, ByteBuf buf, RegistryAccess access) {
            encodable.encodePartial(buf, access);
        }
    }
}

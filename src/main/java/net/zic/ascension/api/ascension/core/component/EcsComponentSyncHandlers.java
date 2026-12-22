package net.zic.ascension.api.ascension.core.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.RegistryAccess;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SyncHandler;

public class EcsComponentSyncHandlers {
    // syncs every component
    public static class FullPatchSyncHandler implements SyncHandler<EcsComponentHolder> {
        @Override
        public void decode(EcsComponentHolder existingEncodable, ByteBuf buf, RegistryAccess access) {
            existingEncodable.decodeFull(buf, access);
        }

        @Override
        public void encode(EcsComponentHolder encodable, ByteBuf buf, RegistryAccess access) {
            encodable.encodeFull(buf, access);
        }
    }

    // syncs only the dirty and removed techniques
    public static class PartialPatchSyncHandler implements
            SyncHandler<EcsComponentHolder> {

        @Override
        public void decode(EcsComponentHolder existingEncodable, ByteBuf buf,
                RegistryAccess access) {
            existingEncodable.decodePartial(buf, access);
        }

        @Override
        public void encode(EcsComponentHolder encodable, ByteBuf buf, RegistryAccess access) {
            encodable.encodePartial(buf, access);
        }
    }
}

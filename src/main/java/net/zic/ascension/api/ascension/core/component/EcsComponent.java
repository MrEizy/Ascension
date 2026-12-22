package net.zic.ascension.api.ascension.core.component;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SerializerHandler;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SyncHandler;
import net.zic.ascension.api.ascension.datapack.component.EcsComponentType;

/**
 * A component is the fundamental data unit that datapacks/other mods build
 * (almost) everything out of (eventually)
 */
public interface EcsComponent<D extends EcsComponentData> {
    EcsComponentType getType();

    Identifier getComponentId();

    // ──Data────────────────────────────────────────────────────────

    // creates fresh data, also used as the target when decoding
    D newData(RegistryAccess access);

    // saves and loads the data, read is expected to return new data
    SerializerHandler<D> serializerHandler();

    /**
     * syncs the data to clients. decode writes into existing data, so always call
     * {@link #newData} first and decode into that.
     * <p>
     * Do not use {@link SyncHandler.StreamCodecSyncHandler}, its decode does
     * nothing.
     */
    SyncHandler<D> syncHandler();
}

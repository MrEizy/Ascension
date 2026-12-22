package net.zic.ascension.api.ascension.core.ecs_entity;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.core.CoreDataSources;
import net.zic.ascension.api.rpg_engine.source.data_source.DataSourceInstance;
import net.zic.zenithlib.network.ByteBufHelpers;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class EcsEntityHolder implements DataSourceInstance<EcsEntityDataSource> {
    private final Map<Identifier, EcsEntityInstance> ecsEntitys = new HashMap<>();

    // sync state, only the dirty and removed ecsEntitys are sent in a partial patch
    private final Set<Identifier> dirtyEcsEntitys = new HashSet<>();
    private final Set<Identifier> removedEcsEntitys = new HashSet<>();

    public boolean addEcsEntity(EcsEntityInstance instance) {
        if (instance == null || hasEcsEntity(instance.getEcsEntityId())) {
            return false;
        }
        Identifier ecsEntity = instance.getEcsEntityId();
        ecsEntitys.put(ecsEntity, instance);
        removedEcsEntitys.remove(ecsEntity);
        dirtyEcsEntitys.add(ecsEntity);
        return true;
    }

    public boolean replaceEcsEntitys(Set<Identifier> previous, EcsEntityInstance replacement) {
        if (replacement == null || previous.isEmpty() || hasEcsEntity(replacement.getEcsEntityId())
                || !ecsEntitys.keySet().containsAll(previous)) {
            return false;
        }
        previous.forEach(this::removeEcsEntity);
        return addEcsEntity(replacement);
    }

    public boolean removeEcsEntity(Identifier ecsEntity) {
        if (!hasEcsEntity(ecsEntity)) {
            return false;
        }
        ecsEntitys.remove(ecsEntity);
        dirtyEcsEntitys.remove(ecsEntity);
        removedEcsEntitys.add(ecsEntity);
        return true;
    }

    public boolean hasEcsEntity(Identifier ecsEntity) {
        return ecsEntitys.containsKey(ecsEntity);
    }

    public @Nullable EcsEntityInstance getEcsEntity(Identifier ecsEntity) {
        return ecsEntitys.get(ecsEntity);
    }

    public Collection<Identifier> getEcsEntitys() {
        return ecsEntitys.keySet();
    }

    public Collection<EcsEntityInstance> getEcsEntityInstances() {
        return ecsEntitys.values();
    }

    // should be used if you changed a ecsEntitys EcsEntityData
    public void markEcsEntityDirty(Identifier ecsEntity) {
        if (hasEcsEntity(ecsEntity)) {
            dirtyEcsEntitys.add(ecsEntity);
        }
    }

    // ──Raw Manipulation────────────────────────────────────────────────────────
    public Map<Identifier, EcsEntityInstance> getEcsEntitySnapshot() {
        return Map.copyOf(ecsEntitys);
    }

    // restores ecsEntitys without running any ecsEntity logic
    public void restore(Map<Identifier, EcsEntityInstance> rawEcsEntitys) {
        ecsEntitys.clear();
        ecsEntitys.putAll(rawEcsEntitys);
        dirtyEcsEntitys.addAll(rawEcsEntitys.keySet());
    }

    public void clearContainer() {
        ecsEntitys.clear();
        dirtyEcsEntitys.clear();
        removedEcsEntitys.clear();
    }

    // ──Sync────────────────────────────────────────────────────────

    void encodeFull(ByteBuf buf, RegistryAccess access) {
        buf.writeInt(ecsEntitys.size());
        for (EcsEntityInstance instance : ecsEntitys.values()) {
            instance.encodeFull(buf, access);
        }
        clearSyncState();
    }

    void encodePartial(ByteBuf buf, RegistryAccess access) {
        buf.writeInt(dirtyEcsEntitys.size());
        for (Identifier ecsEntity : dirtyEcsEntitys) {
            ecsEntitys.get(ecsEntity).encodePartial(buf, access);
        }
        ByteBufHelpers.encodeCollection(removedEcsEntitys, buf, ByteBufHelpers::encodeIdentifier);
        clearSyncState();
    }

    void decodeFull(ByteBuf buf, RegistryAccess access) {
        ecsEntitys.clear();
        decodeInstances(buf, access);
        clearSyncState();
    }

    void decodePartial(ByteBuf buf, RegistryAccess access) {
        decodeInstances(buf, access);
        ByteBufHelpers.decodeArray(buf, ByteBufHelpers::decodeIdentifier).forEach(ecsEntitys::remove);
        clearSyncState();
    }

    private void decodeInstances(ByteBuf buf, RegistryAccess access) {
        int size = buf.readInt();
        for (int i = 0; i < size; i++) {
            EcsEntityInstance instance = EcsEntityInstance.decodePartial(buf, access);
            if (instance != null)
                ecsEntitys.put(instance.getEcsEntityId(), instance);
        }
    }

    void clearSyncState() {
        dirtyEcsEntitys.clear();
        removedEcsEntitys.clear();
    }

    @Override
    public EcsEntityDataSource getDataSource() {
        return CoreDataSources.ECS_ENTITY_DATA_SOURCE.get();
    }
}

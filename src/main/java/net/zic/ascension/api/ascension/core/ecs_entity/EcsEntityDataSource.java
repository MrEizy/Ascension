package net.zic.ascension.api.ascension.core.ecs_entity;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.api.rpg_engine.source.data_source.DataSource;
import net.zic.ascension.api.rpg_engine.source.data_source.LoadPriority;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SerializerHandler;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SyncHandler;

import java.util.Map;

public class EcsEntityDataSource implements DataSource<EcsEntityHolder> {
    public static final SerializerHandler<EcsEntityHolder> SERIALIZER_HANDLER = new EcsEntitySerializerHandler();
    public static final SyncHandler<EcsEntityHolder> FULL_PATCH_SYNC_HANDLER = new EcsEntitySyncHandlers.FullPatchSyncHandler();
    public static final SyncHandler<EcsEntityHolder> PARTIAL_PATCH_SYNC_HANDLER = new EcsEntitySyncHandlers.PartialPatchSyncHandler();

    @Override
    public LoadPriority loadPriority() {
        return LoadPriority.HIGH;
    }

    // TODO: so imo the correct thing to do here is send out an event
    // which is like, "hey... This entity id was added/removed to/from this source",
    // and then Systems can subscribe to that event, and find the added Technique,
    // and do stuff :+1:
    @Override
    public void onAdded(OriginSource source, EcsEntityHolder holder) {
        Map<Identifier, EcsEntityInstance> ecsEntitys = holder.getEcsEntitySnapshot();

        holder.clearContainer();
        for (EcsEntityInstance instance : ecsEntitys.values()) {
            // AscensionOriginSourceHelper.addEcsEntity(source, instance, false);
        }
    }

    @Override
    public void onRemoved(OriginSource source, EcsEntityHolder holder) {
        Map<Identifier, EcsEntityInstance> ecsEntitys = holder.getEcsEntitySnapshot();

        for (Identifier ecsEntityId : ecsEntitys.keySet()) {
            // AscensionOriginSourceHelper.removeEcsEntity(source, ecsEntityId);
        }
        holder.restore(ecsEntitys);
    }

    @Override
    public void preFinishedLoading(OriginSource source, EcsEntityHolder holder) {
    }

    @Override
    public void finishedLoading(OriginSource source, EcsEntityHolder holder) {
    }

    @Override
    public void applyToEntity(LivingEntity entity, EcsEntityHolder holder) {
        for (EcsEntityInstance instance : holder.getEcsEntityInstances()) {
            instance.applyToEntity(entity);
        }
    }

    @Override
    public void removeFromEntity(LivingEntity entity, EcsEntityHolder holder) {
        for (EcsEntityInstance instance : holder.getEcsEntityInstances()) {
            instance.removeFromEntity(entity);
        }
    }

    @Override
    public EcsEntityHolder newInstance(RegistryAccess access) {
        return new EcsEntityHolder();
    }

    @Override
    public Class<EcsEntityHolder> getInstanceClass() {
        return EcsEntityHolder.class;
    }

    @Override
    public SerializerHandler<EcsEntityHolder> serializerHandler() {
        return SERIALIZER_HANDLER;
    }

    @Override
    public SyncHandler<EcsEntityHolder> syncHandler(boolean fullPatch) {
        return fullPatch ? FULL_PATCH_SYNC_HANDLER : PARTIAL_PATCH_SYNC_HANDLER;
    }
}

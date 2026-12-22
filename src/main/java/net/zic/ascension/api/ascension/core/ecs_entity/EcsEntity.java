package net.zic.ascension.api.ascension.core.ecs_entity;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.zic.ascension.api.ascension.datapack.ecs_entity.EcsEntityType;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.api.ascension.core.component.EcsComponent;

import java.util.List;

/**
 * A ecsEntity as defined in the ecsEntity registry.
 * Holds the configuration and the logic, per-origin state belongs in
 * {@link EcsEntityData}.
 * EcsEntitys held by an origin are always accessed through a
 * {@link EcsEntityInstance}, which pairs the ecsEntity with its typed data.
 * 
 * @param the data this ecsEntity creates and runs on
 */
public class EcsEntity {
    private final Identifier ecsEntityId;
    private final List<EcsComponent<?>> components;

    public EcsEntity(Identifier ecsEntityId, List<EcsComponent<?>> components) {
        this.components = components;
        this.ecsEntityId = ecsEntityId;
    }

    public Identifier getEcsEntityId() {
        return ecsEntityId;
    }

    public List<EcsComponent<?>> getComponents() {
        return components;
    }

    public EcsEntityType getType() {
        return new EcsEntityType();
    }

    /**
     * called when the ecsEntity is added to an origin source
     * 
     * @param source   the origin source it is being added to
     * @param instance the instance being added
     */
    public void onAdded(OriginSource source, EcsEntityInstance instance) {
    }

    /**
     * Called when the ecsEntity is removed from a source
     * 
     * @param source   the source it is removed from
     * @param instance the instance being removed
     */
    public void onRemoved(OriginSource source, EcsEntityInstance instance) {
    };

    // called when an entity that owns an origin detects the ecsEntity was added
    public void applyToEntity(LivingEntity entity, EcsEntityInstance instance) {
    }

    // called when either an entity is detached from an origin or the ecsEntity is
    // removed from the origin
    public void removeFromEntity(LivingEntity entity, EcsEntityInstance instance) {
    }
}

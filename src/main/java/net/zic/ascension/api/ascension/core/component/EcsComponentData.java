package net.zic.ascension.api.ascension.core.component;

/**
 * per-origin per-ecs_entity state of a component. Saving and syncing is handled
 * by the owning {@link Component}
 * through its {@link Component#serializerHandler()} and
 * {@link Component#syncHandler()}.
 */
public interface EcsComponentData {
}

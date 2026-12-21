package net.zic.ascension.api.ascension.core.ecs_entity;

import net.minecraft.resources.Identifier;

public class EcsEntity {
    private final Identifier componentId;

    public EcsEntity(Identifier componentId) {
        this.componentId = componentId;
    }
}

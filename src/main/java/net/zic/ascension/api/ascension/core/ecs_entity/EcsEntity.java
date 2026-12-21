package net.zic.ascension.api.ascension.core.ecs_entity;

import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.datapack.ecs_entity.EcsEntityType;

public class EcsEntity {
    private final Identifier componentId;
    private final EcsEntityType type;

    public EcsEntity(Identifier componentId, EcsEntityType type) {
        this.componentId = componentId;
        this.type = type;
    }
    
    public EcsEntityType getType() { return type; };
}

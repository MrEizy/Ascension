package net.zic.ascension.api.ascension.datapack.ecs_entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.zic.ascension.api.ascension.core.ecs_entity.EcsEntity;
import net.zic.ascension.api.ascension.datapack.TypeRegistries;

public abstract class EcsEntityType {
    public abstract MapCodec<? extends EcsEntity> codec();


    public static Codec<EcsEntity> ECS_ENTITY_CODEC = TypeRegistries.ECS_ENTITY_TYPE_REGISTRY.byNameCodec()
            .dispatch(
                    EcsEntity::getType,
                    EcsEntityType::codec
            );
}

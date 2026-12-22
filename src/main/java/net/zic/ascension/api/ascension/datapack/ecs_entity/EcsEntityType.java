package net.zic.ascension.api.ascension.datapack.ecs_entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.datapack.TypeRegistries;
import net.zic.ascension.api.ascension.datapack.component.EcsComponentType;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.zic.ascension.api.ascension.core.ecs_entity.EcsEntity;

public class EcsEntityType {
    public MapCodec<? extends EcsEntity> codec() {
        return RecordCodecBuilder.<EcsEntity>mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("type").forGetter(EcsEntity::getEcsEntityId),
                Codec.list(EcsComponentType.COMPONENT_CODEC).fieldOf("components")
                        .forGetter(EcsEntity::getComponents))
                .apply(instance, EcsEntity::new));
    }

    public static Codec<EcsEntity> ECS_ENTITY_CODEC = TypeRegistries.ECS_ENTITY_TYPE_REGISTRY.byNameCodec()
            .dispatch(
                    EcsEntity::getType,
                    EcsEntityType::codec);
};

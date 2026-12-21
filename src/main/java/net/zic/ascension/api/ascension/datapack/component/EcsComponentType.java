package net.zic.ascension.api.ascension.datapack.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.zic.ascension.api.ascension.core.component.EcsComponent;
import net.zic.ascension.api.ascension.datapack.TypeRegistries;

public abstract class EcsComponentType {
    public abstract MapCodec<? extends EcsComponent<?>> codec();

    public static Codec<EcsComponent<?>> COMPONENT_CODEC = TypeRegistries.COMPONENT_TYPE_REGISTRY.byNameCodec()
            .dispatch(
                    EcsComponent::getType,
                    EcsComponentType::codec);
}

package net.zic.ascension.api.ascension.datapack.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.zic.ascension.api.ascension.core.component.Component;
import net.zic.ascension.api.ascension.datapack.TypeRegistries;

public abstract class ComponentType {
    public abstract MapCodec<? extends Component> codec();


    public static Codec<Component> COMPONENT_CODEC = TypeRegistries.COMPONENT_TYPE_REGISTRY.byNameCodec()
            .dispatch(
                    Component::getType,
                    ComponentType::codec
            );
}

package net.zic.ascension.api.ascension.core.ecs;

import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.datapack.ecs.ComponentType;

/**
 * A component is the fundamental data unit that datapacks/other mods build (almost) everything out of (eventually)
 */
public class Component<D extends ComponentData> {
    private final Identifier componentId;
    private final ComponentType type;
    private final D data;

    public Component(Identifier componentId, ComponentType type, D data) {
        this.componentId = componentId;
        this.type = type;
        this.data = data;
    }

    public ComponentType getType() { return type; };
}

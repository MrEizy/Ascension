package net.zic.ascension.api.rpg_engine.event_dispatch.dispatch;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

public class RegisterResolverEvent extends Event implements IModBusEvent {

    //for events about a single entity, a null result means no entity
    public <T extends Event> void register(Class<T> event, Function<T, Entity> resolver){
        registerMultiple(event, eventInstance -> {
            Entity entity = resolver.apply(eventInstance);
            return entity == null ? List.of() : List.of(entity);
        });
    }

    //for events with several entities taking part (attacker and target, ...), null entries are skipped
    public <T extends Event> void registerMultiple(Class<T> event, Function<T, Collection<Entity>> resolver){
        if (DynamicEventDispatchResolver.frozen) {
            throw new IllegalStateException("Resolver for " + event.getName() + " registered after setup");
        }
        DynamicEventDispatchResolver.RESOLVERS.put(event, resolver);
    }
}

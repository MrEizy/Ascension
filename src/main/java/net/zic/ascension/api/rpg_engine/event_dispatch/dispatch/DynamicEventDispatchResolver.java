package net.zic.ascension.api.rpg_engine.event_dispatch.dispatch;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class DynamicEventDispatchResolver {

    //event class -> every entity taking part in the event
    static final Map<Class<? extends Event>, Function<? extends Event, Collection<Entity>>> RESOLVERS = new ConcurrentHashMap<>();
    static volatile boolean frozen = false;

    //walks up the superclass chain and returns the closest registered resolver, null if there is none
    @SuppressWarnings("unchecked")
    static <T extends Event> Function<? super T, Collection<Entity>> find(Class<T> type) {
        for (Class<? extends Event> c = type; c != Event.class; c = c.getSuperclass().asSubclass(Event.class)) {
            Function<?, Collection<Entity>> r = RESOLVERS.get(c);
            if (r != null) return (Function<? super T, Collection<Entity>>) r;
        }
        return null;
    }
}

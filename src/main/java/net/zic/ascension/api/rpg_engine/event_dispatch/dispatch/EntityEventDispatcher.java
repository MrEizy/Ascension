package net.zic.ascension.api.rpg_engine.event_dispatch.dispatch;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
import net.zic.ascension.api.rpg_engine.event_dispatch.*;

import java.util.HashMap;
import java.util.function.Function;

public class EntityEventDispatcher {
    private final Entity attachedEntity;

    private final HashMap<Class<? extends Event>, EventListeners<?>> events = new HashMap<>();

    public EntityEventDispatcher(Entity attachedEntity){
        this.attachedEntity = attachedEntity;
    }
    public  <T extends Event> void tryRun(Class<T> clazz, T event){
        EventListeners<T> listeners = getOrNull(clazz);
        if (listeners == null) return;
        if (!listeners.run(attachedEntity, event)) events.remove(clazz, listeners);

    }
    public <T extends Event> EventListeners<T> listeners(Class<T> type) {
        EventListeners<T> listeners = getOrNull(type);
        return listeners != null ? listeners : create(type);
    }
    private <T extends Event> EventListeners<T> create(Class<T> type) {
        EventListeners<T> created = new EventListeners<>();
        events.put(type, created);
        return created;
    }

    @SuppressWarnings("unchecked") // safe: entries are only added through listeners(Class<T>), so the value always matches its key
    private <T extends Event> EventListeners<T> getOrNull(Class<T> type) {
        return (EventListeners<T>) events.get(type);
    }

    public <T extends Event,V extends DispatchableData<? extends Dispatchable<V>>>  void registerListener(Class<T> event, Identifier identifier, Function<Entity,V> accessor, EventConsumer<T,V> consumer){
        EventConsumerHolder<T,V> holder = new EventConsumerHolder<T,V>(accessor,consumer);

        MainEventDispatcher.registerEventListener(event);
        listeners(event).addConsumer(identifier,holder);

    }
    public void unregister(Identifier identifier){
        events.entrySet().removeIf(entry->!entry.getValue().removeConsumer(identifier));
    }
    public void clear() {
        events.values().forEach(EventListeners::clear); // empties lists a loop may still be walking
        events.clear();

    }
}

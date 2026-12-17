package net.zic.ascension.api.rpg_engine.event_dispatch;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

public class EventListeners<T extends Event> {

    private final HashMap<Identifier, EventConsumerHolder<T,?>> consumers = new HashMap<>();
    //how many runs are walking consumers right now, more than 1 when the event fires again from inside a consumer
    private int runCount;
    //removals made while a run is in progress, applied once the outermost run ends
    private final HashSet<Identifier> pendingRemoval = new HashSet<>();

    public void addConsumer(Identifier id,EventConsumerHolder<T,?> consumer){
        //adding a new id while a run walks the map would throw ConcurrentModificationException, replacing an existing one is fine
        if (runCount > 0 && !consumers.containsKey(id)) {
            throw new IllegalStateException("Cannot register " + id + " while its event is being dispatched");
        }
        pendingRemoval.remove(id);
        consumers.put(id,consumer);
    }

    /**
     * @return true -> not empty or a run is in progress, false empty now remove
     */
    public boolean removeConsumer(Identifier id){
        if (runCount > 0) {
            if (consumers.containsKey(id)) pendingRemoval.add(id);
            return true;
        }
        consumers.remove(id);
        return !consumers.isEmpty();
    }

    /**
     * @return true -> not empty or an outer run is in progress, false empty now remove
     */
    public boolean run(Entity entity, T event){
        runCount++;
        try {
            for (Map.Entry<Identifier, EventConsumerHolder<T,?>> entry : consumers.entrySet()) {
                if (pendingRemoval.contains(entry.getKey())) continue; //removed earlier in this run
                if (!entry.getValue().run(entity, event)) pendingRemoval.add(entry.getKey());
            }
        } finally {
            if (--runCount == 0 && !pendingRemoval.isEmpty()) {
                pendingRemoval.forEach(consumers::remove);
                pendingRemoval.clear();
            }
        }
        return runCount > 0 || !consumers.isEmpty();
    }

    public void clear() {
        if (runCount > 0) pendingRemoval.addAll(consumers.keySet());
        else consumers.clear();
    }

}

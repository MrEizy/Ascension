package net.zic.ascension.api.rpg_engine.event_dispatch;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;

import java.util.function.Function;

public record EventConsumerHolder<T extends Event,V extends DispatchableData<? extends Dispatchable<V>>>(
        Function<Entity,V> accessor,
        EventConsumer<T,V> callable
){

    /**
     * @return true ->no issue, false -> error accessing, remove
     */
    public boolean run(Entity entity,T event){
        V data = accessor.apply(entity);
        if (data == null) return false;

        callable().call(entity,event,data);
        return true;
    }
}

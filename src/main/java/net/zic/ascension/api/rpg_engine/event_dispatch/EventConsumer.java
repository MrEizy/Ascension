package net.zic.ascension.api.rpg_engine.event_dispatch;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.api.rpg_engine.source.data_source.DataSource;
import net.zic.ascension.api.rpg_engine.source.data_source.DataSourceInstance;

public interface EventConsumer<T extends Event,V extends DispatchableData<? extends Dispatchable<V>>>{

    void call(Entity entity, T event,V data);
}

package net.zic.ascension.api.rpg_engine.event_dispatch.dispatch;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.zic.ascension.api.rpg_engine.RPGEngineAttachments;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

@EventBusSubscriber
public class MainEventDispatcher {

    private static final Set<Class<? extends Event>> listeningEvents = ConcurrentHashMap.newKeySet();

    public static <T extends Event> void registerEventListener(Class<T> event){
        if (listeningEvents.contains(event)) return;
        Function<? super T, Collection<Entity>> resolver = DynamicEventDispatchResolver.find(event);
        if (resolver == null) {
            throw new IllegalArgumentException("Event " + event.getName() + " has no resolver; register one in RegisterResolverEvent");
        }
        if (!listeningEvents.add(event)) return;
        NeoForge.EVENT_BUS.addListener(event,eventInstance->{
            Collection<Entity> entities = resolver.apply(eventInstance);
            if (entities == null || entities.isEmpty()) return;
            //an entity listed twice (attacker hurting itself, ...) only runs its consumers once
            List<Entity> dispatched = new ArrayList<>(entities.size());
            for (Entity entity : entities) {
                if (entity == null || dispatched.contains(entity)) continue;
                dispatched.add(entity);
                dispatch(entity, event, eventInstance);
            }
        });
    }

    private static <T extends Event> void dispatch(Entity entity, Class<T> event, T eventInstance){
        if (entity == null || !entity.hasData(RPGEngineAttachments.ENTITY_EVENT_DISPATCHER)) return;
        entity.getData(RPGEngineAttachments.ENTITY_EVENT_DISPATCHER).tryRun(event, eventInstance);
    }
    @SubscribeEvent
    public static void register(FMLCommonSetupEvent event){
        event.enqueueWork(()->{
            ModLoader.postEvent(new RegisterResolverEvent());
            DynamicEventDispatchResolver.frozen = true;
        } );
    }
}

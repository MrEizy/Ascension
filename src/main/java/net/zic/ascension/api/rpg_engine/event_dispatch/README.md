# Entity event dispatch

Lets a physique, bloodline, skill or anything else on an entity react to NeoForge events for **that entity only**. You don't need a global `@SubscribeEvent` or a "does this entity have my physique" check.

Consumers run on both the client and the server. Check `entity.level().isClientSide()` if yours should only run on one side.

## 1. Register a resolver (only for new event types)

A resolver tells the system which entities take part in an event. Each of those entities gets the event. One resolver also covers every subclass of its event. Register resolvers on the **mod bus**:

```java
modEventBus.addListener(RegisterResolverEvent.class, event -> {
    event.register(EntityEvent.class, EntityEvent::getEntity);               // covers LivingEvent, PlayerEvent, ...
    event.register(BlockEvent.BreakEvent.class, BlockEvent.BreakEvent::getPlayer);

    // several entities: the target and the attacker both get the event
    event.registerMultiple(LivingIncomingDamageEvent.class,
            e -> Arrays.asList(e.getEntity(), e.getSource().getEntity()));  // null entries are skipped
});
```

The most specific resolver wins. The damage resolver above replaces the `EntityEvent` one for damage events, so it lists the target as well as the attacker.

You only need this for events that no registered resolver covers yet. Listening to an event without a resolver throws an error that tells you to add one.

## 2. React to damage from a physique

The data class implements `DispatchableData`, and the physique implements `Dispatchable`:

```java
public class IronSkinData implements PhysiqueData, DispatchableData<IronSkinPhysique> {
    public float reduction = 0.2F;
}

public class IronSkinPhysique implements Physique<IronSkinData>, Dispatchable<IronSkinData> {

    @Override
    public void applyToEntity(LivingEntity entity, PhysiqueInstance<IronSkinData> instance) {
        entity.getData(RPGEngineAttachments.ENTITY_EVENT_DISPATCHER).registerListener(
                LivingIncomingDamageEvent.class,
                instance.getPhysiqueId(),
                IronSkinPhysique::data,
                (self, event, data) -> {
                    if (event.getEntity() != self) return; // only when we are the one hurt, not the attacker
                    event.setAmount(event.getAmount() * (1 - data.reduction));
                });
    }

    @Override
    public void removeFromEntity(LivingEntity entity, PhysiqueInstance<IronSkinData> instance) {
        if (entity.hasData(RPGEngineAttachments.ENTITY_EVENT_DISPATCHER)) {
            entity.getData(RPGEngineAttachments.ENTITY_EVENT_DISPATCHER).unregister(instance.getPhysiqueId());
        }
    }

    // gets this physique's data from the entity, or null if the entity no longer has it
    private static @Nullable IronSkinData data(Entity entity) {
        if (!(entity instanceof LivingEntity living)) return null;
        PhysiqueInstance<?> physique = AscensionOriginSourceHelper.getPhysique(AscensionOriginSourceHelper.getEntitySource(living));
        if (physique == null) return null;
        PhysiqueInstance<IronSkinData> typed = physique.as(IronSkinPhysique.class);
        return typed == null ? null : typed.getData();
    }

    // ... the rest of Physique
}
```

`registerListener` takes:
- **Event class:** the event to listen to.
- **Id:** your id, used to unregister. Registering the same id again replaces the old consumer.
- **Data getter:** returns your data for the entity, or `null` once the entity no longer has your thing. A `null` unregisters the consumer automatically.
- **Consumer:** your code, given the entity, the event and your data. The entity is the one your consumer is registered on. In an event with several entities, check what part it plays yourself, as the example does with `event.getEntity() != self`.

## Rules

- **Register in `applyToEntity`, unregister in `removeFromEntity`.** Registrations aren't saved, and `applyToEntity` runs again after respawns and reloads.
- **A forgotten unregister cleans itself up.** The next time the event fires, your data getter returns `null` (the entity no longer has your thing), and the consumer is removed without running. This only works if your data getter really returns `null` once your thing is gone. Unregister properly anyway, or the consumer stays registered until that event next fires.
- **You can unregister from inside a consumer.**
- **Inside a consumer, you can't register a new id for the event that's currently firing.** Do it on the next tick instead.

package net.zic.ascension.api.rpg_engine;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.resource.DatapackResourceData;
import net.zic.ascension.api.rpg_engine.event_dispatch.dispatch.EntityEventDispatcher;

import java.util.function.Supplier;

public class RPGEngineAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, AscensionCraft.MOD_ID);

    public static final Supplier<AttachmentType<EntityEventDispatcher>> ENTITY_EVENT_DISPATCHER = ATTACHMENT_TYPES.register(
            "entity_event_dispatcher", () -> AttachmentType.builder(holder -> new EntityEventDispatcher((Entity) holder))
                    .build()
    );

    public static void register(IEventBus bus){
        ATTACHMENT_TYPES.register(bus);
    }
}

package net.zic.ascension.world_protection.event;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class WorldProtectionEvents {
    private WorldProtectionEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerTickStart(ServerTickEvent.Pre event) {
        WorldProtectionEngine.beginTick(event.getServer());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerTick(ServerTickEvent.Post event) {
        WorldProtectionEngine.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getChunk().getLevel() instanceof ServerLevel level) {
            WorldProtectionEngine.onChunkLoad(level, event.getChunk());
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getChunk().getLevel() instanceof ServerLevel level) {
            WorldProtectionEngine.onChunkUnload(level, event.getChunk());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        WorldProtectionEngine.beforeStop(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WorldProtectionEngine.stop(event.getServer());
    }
}

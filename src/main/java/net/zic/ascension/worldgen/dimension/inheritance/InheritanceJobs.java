package net.zic.ascension.worldgen.dimension.inheritance;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zic.ascension.AscCommonConfig;
import net.zic.ascension.AscConsole;
import net.zic.ascension.AscensionCraft;

import java.util.ArrayDeque;
import java.util.Queue;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class InheritanceJobs {
    private static final Queue<Runnable> QUEUE = new ArrayDeque<>();

    private InheritanceJobs() {
    }

    public static void submit(Runnable job) {
        QUEUE.add(job);
    }

    public static void clear() {
        QUEUE.clear();
    }

    public static int pending() {
        return QUEUE.size();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (QUEUE.isEmpty()) {
            return;
        }
        long deadline = System.nanoTime() + AscCommonConfig.workBudgetNanos();
        do {
            Runnable job = QUEUE.poll();
            try {
                job.run();
            } catch (Exception exception) {
                AscConsole.log("Inheritance: job failed: {}", exception.toString());
            }
        } while (!QUEUE.isEmpty() && System.nanoTime() < deadline);
    }
}



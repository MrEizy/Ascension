package net.zic.ascension.impl.core.skill.castable.debug;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class WorldProtectionBenchmarkCommand {
    private static final Logger LOGGER = LogUtils.getLogger();
    private WorldProtectionBenchmarkCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("wspebench")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("start").executes(context -> {
                    WorldProtectionEngine.startBenchmark(context.getSource().getServer());
                    LOGGER.info("WSPE benchmark started (counters reset).");
                    context.getSource().sendSuccess(() -> Component.literal("WSPE benchmark started (counters reset)."), false);
                    return 1;
                }))
                .then(Commands.literal("status").executes(context -> {
                    String report = WorldProtectionEngine.benchmarkReport(context.getSource().getServer(), false);
                    LOGGER.info("{}", report);
                    context.getSource().sendSuccess(() -> Component.literal(report), false);
                    return 1;
                }))
                .then(Commands.literal("stop").executes(context -> {
                    String report = WorldProtectionEngine.benchmarkReport(context.getSource().getServer(), true);
                    LOGGER.info("{}", report);
                    context.getSource().sendSuccess(() -> Component.literal(report), false);
                    return 1;
                })));
    }
}

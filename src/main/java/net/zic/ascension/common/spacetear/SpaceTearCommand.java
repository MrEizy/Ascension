package net.zic.ascension.common.spacetear;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.command.AscensionCommand;

/**
 * /spacetear tear open a space tear 2 blocks ahead
 * /spacetear spawn [distance] same, with a chosen distance
 * /spacetear inheritance [distance] tear that leads into the Inheritance dimension
 * /spacetear close, close the tear you are aiming at, otherwise the nearest
 * /spacetear clear close every tear
 */
@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class SpaceTearCommand {
    private static final double DEFAULT_DISTANCE = 2.0D;

    private SpaceTearCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("spacetear")
                .requires(AscensionCommand::isAdmin)
                .executes(context -> spawn(context, DEFAULT_DISTANCE))
                .then(Commands.literal("spawn")
                        .executes(context -> spawn(context, DEFAULT_DISTANCE))
                        .then(Commands.argument("distance", DoubleArgumentType.doubleArg(1.0D, 32.0D))
                                .executes(context -> spawn(context, DoubleArgumentType.getDouble(context, "distance")))))
                .then(Commands.literal("inheritance")
                        .executes(context -> spawn(context, DEFAULT_DISTANCE, SpaceTearService.Destination.INHERITANCE))
                        .then(Commands.argument("distance", DoubleArgumentType.doubleArg(1.0D, 32.0D))
                                .executes(context -> spawn(context, DoubleArgumentType.getDouble(context, "distance"),
                                        SpaceTearService.Destination.INHERITANCE))))
                .then(Commands.literal("close").executes(SpaceTearCommand::close))
                .then(Commands.literal("clear").executes(SpaceTearCommand::clear)));
    }

    private static int spawn(CommandContext<CommandSourceStack> context, double distance) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return spawn(context, distance, SpaceTearService.Destination.VANILLA);
    }

    private static int spawn(CommandContext<CommandSourceStack> context, double distance,
                             SpaceTearService.Destination destination) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Vec3 center = SpaceTearService.spawnAhead(player, distance, destination);
        context.getSource().sendSuccess(() -> Component.literal(String.format(
                "Space tear opened %.1f blocks ahead at %.1f %.1f %.1f", distance, center.x, center.y, center.z)), false);
        return 1;
    }

    private static int close(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (SpaceTearService.closeAimedOrNearest(player)) {
            context.getSource().sendSuccess(() -> Component.literal("Space tear closed"), false);
            return 1;
        }
        context.getSource().sendFailure(Component.literal("No space tear nearby"));
        return 0;
    }

    private static int clear(CommandContext<CommandSourceStack> context) {
        int closed = SpaceTearService.closeAll(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.literal("Closed " + closed + " space tear(s)"), false);
        return closed;
    }
}
package net.zic.ascension.worldgen.dimension.inheritance;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.command.AscensionCommand;
import net.zic.ascension.common.spacetear.SpaceTearService;

import java.util.List;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class InheritanceCommand {
    private InheritanceCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("inheritance")
                .requires(AscensionCommand::isAdmin)
                .then(Commands.literal("spawn")
                        .executes(context -> spawn(context, null, -1.0D))
                        .then(Commands.argument("structure", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(ids(), builder))
                                .executes(context -> spawn(context, StringArgumentType.getString(context, "structure"), -1.0D))
                                .then(Commands.argument("minutes", DoubleArgumentType.doubleArg(0.0D))
                                        .executes(context -> spawn(context, StringArgumentType.getString(context, "structure"),
                                                DoubleArgumentType.getDouble(context, "minutes"))))))
                .then(Commands.literal("list").executes(InheritanceCommand::list))
                .then(Commands.literal("open").executes(InheritanceCommand::open))
                .then(Commands.literal("clear").executes(InheritanceCommand::clear))
                .then(Commands.literal("random").executes(InheritanceCommand::random))
                .then(Commands.literal("reload").executes(InheritanceCommand::reload))
                .then(Commands.literal("refresh")
                        .then(Commands.argument("structure", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(ids(), builder))
                                .executes(context -> refresh(context, StringArgumentType.getString(context, "structure")))))
                .then(Commands.literal("enter")
                        .then(Commands.argument("structure", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(ids(), builder))
                                .executes(context -> enter(context, StringArgumentType.getString(context, "structure"))))));
    }

    private static List<String> ids() {
        return InheritanceStructures.all().stream().map(InheritanceStructure::id).toList();
    }

    private static int spawn(CommandContext<CommandSourceStack> context, String id, double minutes)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        InheritanceStructure structure = id != null ? InheritanceStructures.get(id) : InheritanceGates.pickStructure();
        if (structure == null) {
            context.getSource().sendFailure(Component.literal(id != null ? "Unknown structure '" + id + "'"
                    : "No ready structure is listed under any tier"));
            return 0;
        }
        String blocker = InheritanceGates.spawnBlocker(structure);
        if (blocker != null) {
            context.getSource().sendFailure(Component.literal(blocker));
            return 0;
        }
        ServerLevel level = (ServerLevel) player.level();
        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z);
        forward = forward.lengthSqr() > 1.0E-4D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 center = player.position().add(forward.scale(3.0D)).add(0.0D, SpaceTearService.FLOOR_TO_CENTER, 0.0D);
        InheritanceGates.Gate gate = InheritanceGates.spawn(level, center, forward.reverse(), structure, minutes);
        context.getSource().sendSuccess(() -> Component.literal("Gate to " + structure.displayName() + " opened: "
                + InheritanceGates.describe(gate) + (gate.opened ? " (open)" : " (opens in "
                                                                               + InheritanceGates.format(gate.openTicks) + ")")), false);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        long now = context.getSource().getServer().overworld().getGameTime();
        List<InheritanceGates.Gate> gates = InheritanceGates.gates();
        if (gates.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.literal("No active gate"), false);
        }
        for (InheritanceGates.Gate gate : gates) {
            String state = gate.opened ? "OPEN" : "opens in " + InheritanceGates.format(gate.openTicks - (now - gate.startTick));
            context.getSource().sendSuccess(() -> Component.literal(gate.structureId + "  "
                    + InheritanceGates.describe(gate) + "  " + state), false);
        }
        for (InheritanceStructure structure : InheritanceStructures.all()) {
            String state = InheritanceStructures.isResetting(structure.id()) ? "rebuilding"
                    : InheritanceStructures.isReady(structure.id()) ? "ready" : "not prepared";
            context.getSource().sendSuccess(() -> Component.literal("  " + structure.id() + " ["
                    + structure.tier().label + (structure.listed() ? "" : ", not listed in any tier") + "] " + state), false);
        }
        return gates.size();
    }

    private static int open(CommandContext<CommandSourceStack> context) {
        for (InheritanceGates.Gate gate : InheritanceGates.gates()) {
            if (!gate.opened) {
                InheritanceGates.openNow(context.getSource().getServer(), gate);
                return 1;
            }
        }
        context.getSource().sendFailure(Component.literal("No opening gate"));
        return 0;
    }

    private static int clear(CommandContext<CommandSourceStack> context) {
        int count = InheritanceGates.collapseAll(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.literal("Collapsed " + count + " gate(s)"), false);
        return count;
    }

    private static int random(CommandContext<CommandSourceStack> context) {
        boolean spawned = InheritanceGates.trySpawnRandom(context.getSource().getServer());
        if (!spawned) {
            context.getSource().sendFailure(Component.literal("Could not place a gate (one already exists, no eligible player, or no ready structure)"));
        }
        return spawned ? 1 : 0;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        int count = InheritanceStructures.reload();
        context.getSource().sendSuccess(() -> Component.literal("Loaded " + count + " structure definition(s)"), false);
        return count;
    }

    private static int refresh(CommandContext<CommandSourceStack> context, String id) {
        InheritanceStructure structure = InheritanceStructures.get(id);
        if (structure == null) {
            context.getSource().sendFailure(Component.literal("Unknown structure '" + id + "'"));
            return 0;
        }
        InheritanceStructures.refresh(context.getSource().getServer(), structure);
        context.getSource().sendSuccess(() -> Component.literal("Rebuilding " + id), false);
        return 1;
    }

    private static int enter(CommandContext<CommandSourceStack> context, String id) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        InheritanceStructure structure = InheritanceStructures.get(id);
        ServerLevel to = context.getSource().getServer().getLevel(InheritanceDimension.KEY);
        if (structure == null || to == null || !InheritanceStructures.isReady(id)) {
            context.getSource().sendFailure(Component.literal("Unknown, unprepared or rebuilding structure"));
            return 0;
        }
        SpaceTearService.rememberReturn(player, player.position());
        InheritanceGates.markInside(player.getUUID(), structure.id());
        SpaceTearService.teleport(player, to, structure.arrivalPos(), structure.arrivalYaw(), 0.0F);
        return 1;
    }
}

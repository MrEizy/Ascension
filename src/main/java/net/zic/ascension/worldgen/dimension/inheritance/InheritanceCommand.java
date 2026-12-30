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
            context.getSource().sendFailure(id != null
                    ? Component.translatable("ascension.inheritance.command.unknown_structure", id)
                    : Component.translatable("ascension.inheritance.command.none_ready"));
            return 0;
        }
        Component blocker = InheritanceGates.spawnBlocker(structure);
        if (blocker != null) {
            context.getSource().sendFailure(blocker);
            return 0;
        }
        ServerLevel level = (ServerLevel) player.level();
        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z);
        forward = forward.lengthSqr() > 1.0E-4D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 center = player.position().add(forward.scale(3.0D)).add(0.0D, SpaceTearService.FLOOR_TO_CENTER, 0.0D);
        InheritanceGates.Gate gate = InheritanceGates.spawn(level, center, forward.reverse(), structure, minutes);
        context.getSource().sendSuccess(() -> gate.opened
                ? Component.translatable("ascension.inheritance.command.spawned_open",
                structure.displayComponent(), InheritanceGates.describe(gate))
                : Component.translatable("ascension.inheritance.command.spawned_opening",
                structure.displayComponent(), InheritanceGates.describe(gate),
                InheritanceGates.format(gate.openTicks)), false);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        long now = context.getSource().getServer().overworld().getGameTime();
        List<InheritanceGates.Gate> gates = InheritanceGates.gates();
        if (gates.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.translatable("ascension.inheritance.command.no_gate"), false);
        }
        for (InheritanceGates.Gate gate : gates) {
            String left = InheritanceGates.format(gate.openTicks - (now - gate.startTick));
            context.getSource().sendSuccess(() -> gate.opened
                    ? Component.translatable("ascension.inheritance.command.list_gate_open",
                    gate.structureId, InheritanceGates.describe(gate))
                    : Component.translatable("ascension.inheritance.command.list_gate_opening",
                    gate.structureId, InheritanceGates.describe(gate), left), false);
        }
        for (InheritanceStructure structure : InheritanceStructures.all()) {
            String state = InheritanceStructures.isResetting(structure.id()) ? "rebuilding"
                    : InheritanceStructures.isReady(structure.id()) ? "ready" : "unprepared";
            Component unlisted = structure.listed() ? Component.empty()
                    : Component.translatable("ascension.inheritance.command.unlisted");
            context.getSource().sendSuccess(() -> Component.translatable("ascension.inheritance.command.list_structure",
                    structure.id(), structure.tier().displayComponent(), unlisted,
                    Component.translatable("ascension.inheritance.command.state." + state)), false);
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
        context.getSource().sendFailure(Component.translatable("ascension.inheritance.command.no_opening_gate"));
        return 0;
    }

    private static int clear(CommandContext<CommandSourceStack> context) {
        int count = InheritanceGates.collapseAll(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.translatable("ascension.inheritance.command.collapsed", count), false);
        return count;
    }

    private static int random(CommandContext<CommandSourceStack> context) {
        boolean spawned = InheritanceGates.trySpawnRandom(context.getSource().getServer());
        if (!spawned) {
            context.getSource().sendFailure(Component.translatable("ascension.inheritance.command.random_failed"));
        }
        return spawned ? 1 : 0;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        int count = InheritanceStructures.reload();
        context.getSource().sendSuccess(() -> Component.translatable("ascension.inheritance.command.reloaded", count), false);
        return count;
    }

    private static int refresh(CommandContext<CommandSourceStack> context, String id) {
        InheritanceStructure structure = InheritanceStructures.get(id);
        if (structure == null) {
            context.getSource().sendFailure(Component.translatable("ascension.inheritance.command.unknown_structure", id));
            return 0;
        }
        InheritanceStructures.refresh(context.getSource().getServer(), structure);
        context.getSource().sendSuccess(() -> Component.translatable("ascension.inheritance.command.rebuilding", id), false);
        return 1;
    }

    private static int enter(CommandContext<CommandSourceStack> context, String id) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        InheritanceStructure structure = InheritanceStructures.get(id);
        ServerLevel to = context.getSource().getServer().getLevel(InheritanceDimension.KEY);
        if (structure == null || to == null || !InheritanceStructures.isReady(id)
                || InheritanceState.isClaimed(id)) {
            context.getSource().sendFailure(Component.translatable("ascension.inheritance.command.cannot_enter"));
            return 0;
        }
        SpaceTearService.rememberReturn(player, player.position());
        InheritanceGates.markInside(player.getUUID(), structure.id());
        SpaceTearService.teleport(player, to, InheritanceStructures.arrival(structure), structure.arrivalYaw(), 0.0F);
        return 1;
    }
}
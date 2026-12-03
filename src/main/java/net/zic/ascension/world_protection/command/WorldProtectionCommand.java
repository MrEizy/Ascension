package net.zic.ascension.world_protection.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine.AdministrativeAction;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine.AdministrativeResult;
import net.zic.ascension.world_protection.storage.ChunkRestorationData;
import net.zic.ascension.world_protection.storage.RestorationRecord;
import net.zic.ascension.world_protection.storage.WorldProtectionStorage;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class WorldProtectionCommand {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_CHUNKS = 64;
    private static final int MAX_RECORDS = 65536;
    private static final int MAX_ACTIONS = 1024;
    private static final int MAX_SAMPLES = 10;

    private WorldProtectionCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("wspe")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .executes(context -> status(context.getSource()))
                .then(Commands.literal("status").executes(context -> status(context.getSource()))
                        .then(Commands.argument("from", BlockPosArgument.blockPos())
                                .then(Commands.argument("to", BlockPosArgument.blockPos())
                                        .executes(context -> region(context, null, false)))))
                .then(Commands.literal("inspect")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(context -> inspect(context.getSource(), BlockPosArgument.getBlockPos(context, "pos")))))
                .then(Commands.literal("conflicts")
                        .then(Commands.argument("from", BlockPosArgument.blockPos())
                                .then(Commands.argument("to", BlockPosArgument.blockPos())
                                        .executes(context -> region(context, null, true)))))
                .then(action("restore", AdministrativeAction.RESTORE))
                .then(action("retry", AdministrativeAction.RETRY))
                .then(confirmed("force", AdministrativeAction.FORCE))
                .then(confirmed("forget", AdministrativeAction.FORGET)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> action(String name, AdministrativeAction action) {
        return Commands.literal(name).then(Commands.argument("from", BlockPosArgument.blockPos())
                .executes(context -> single(context.getSource(), BlockPosArgument.getBlockPos(context, "from"), action))
                .then(Commands.argument("to", BlockPosArgument.blockPos())
                        .executes(context -> region(context, action, false))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> confirmed(String name, AdministrativeAction action) {
        return Commands.literal(name).then(Commands.argument("pos", BlockPosArgument.blockPos())
                .then(Commands.literal("confirm").executes(context -> single(context.getSource(),
                        BlockPosArgument.getBlockPos(context, "pos"), action))));
    }

    private static int status(CommandSourceStack source) {
        return success(source, WorldProtectionEngine.administrativeStatus(source.getServer()), 1);
    }

    private static int inspect(CommandSourceStack source, BlockPos position) {
        ServerLevel level = source.getLevel();
        if (!level.isInWorldBounds(position)) {
            return failure(source, "Position is outside the world bounds.");
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
        if (chunk == null) {
            return failure(source, "Chunk is not loaded.");
        }
        ChunkRestorationData data = WorldProtectionStorage.existing(chunk);
        if (data == null) {
            return failure(source, "No restoration record at " + position + ".");
        }
        if (!data.isReadable()) {
            return failure(source, "Chunk restoration data is unreadable and has been preserved.");
        }
        RestorationRecord record = data.get(position.asLong());
        if (record == null) {
            return failure(source, "No restoration record at " + position + ".");
        }
        long remaining = Math.max(0L, record.restoreAt() - source.getServer().overworld().getGameTime());
        return success(source, "WSPE | pos=" + coordinates(position) + " | dimension=" + level.dimension()
                + " | status=" + (record.conflicted() ? "conflict" : "pending")
                + " | original=" + record.originalState() + " | expected=" + record.temporaryState()
                + " | current=" + chunk.getBlockState(position) + " | restoreAt=" + record.restoreAt()
                + record.fallbackState().map(state -> " | fallback=" + state + " | fallbackRestoreAt=" + record.fallbackRestoreAt()).orElse("")
                + " | remainingTicks=" + remaining + (record.conflicted() ? " (not scheduled)" : ""), 1);
    }

    private static int single(CommandSourceStack source, BlockPos position, AdministrativeAction action) {
        AdministrativeResult result = WorldProtectionEngine.administer(source.getLevel(), position, action);
        String message = "WSPE " + action + " | pos=" + coordinates(position) + " | result=" + result;
        LOGGER.info("WSPE administration | actor={} | dimension={} | {}", source.getTextName(), source.getLevel().dimension(), message);
        return switch (result) {
            case QUEUED -> success(source, message + " | Scheduled, not yet restored.", 1);
            case FORGOTTEN -> success(source, message + " | Original record removed; terrain unchanged.", 1);
            case ALREADY_DUE -> success(source, message + " | Already eligible for restoration.", 0);
            default -> failure(source, message);
        };
    }

    private static int region(CommandContext<CommandSourceStack> context, AdministrativeAction action,
                              boolean listConflicts) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos from = BlockPosArgument.getBlockPos(context, "from");
        BlockPos to = BlockPosArgument.getBlockPos(context, "to");
        if (!level.isInWorldBounds(from) || !level.isInWorldBounds(to)) {
            return failure(source, "Region corners must be within world bounds.");
        }
        Region region = Region.between(from, to);
        if (region.chunkCount() > MAX_CHUNKS) {
            return failure(source, "Region exceeds " + MAX_CHUNKS + " chunks; select a smaller region.");
        }
        List<LevelChunk> chunks = new ArrayList<>();
        int unloaded = 0, unreadable = 0, scanned = 0;
        for (int x = region.minX >> 4; x <= region.maxX >> 4; x++) {
            for (int z = region.minZ >> 4; z <= region.maxZ >> 4; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    unloaded++;
                    continue;
                }
                ChunkRestorationData data = WorldProtectionStorage.existing(chunk);
                if (data == null) {
                    continue;
                }
                if (!data.isReadable()) {
                    unreadable++;
                    continue;
                }
                if (data.size() > MAX_RECORDS - scanned) {
                    return failure(source, "Region scan exceeds " + MAX_RECORDS + " records; select fewer chunks or use a single position.");
                }
                scanned += data.size();
                chunks.add(chunk);
            }
        }
        int pending = 0, conflicts = 0, invalid = 0, deferred = 0, queued = 0;
        long now = source.getServer().overworld().getGameTime();
        List<String> samples = new ArrayList<>();
        EnumMap<AdministrativeResult, Integer> results = new EnumMap<>(AdministrativeResult.class);
        for (LevelChunk owner : chunks) {
            ChunkRestorationData data = WorldProtectionStorage.existing(owner);
            if (data == null || !data.isReadable()) {
                continue;
            }
            for (RestorationRecord record : data.records()) {
                BlockPos position = BlockPos.of(record.packedPosition());
                if (!region.contains(position)) {
                    continue;
                }
                if ((position.getX() >> 4) != owner.getPos().x() || (position.getZ() >> 4) != owner.getPos().z()
                        || !level.isInWorldBounds(position)) {
                    invalid++;
                    continue;
                }
                if (record.conflicted()) {
                    conflicts++;
                    if (listConflicts && samples.size() < MAX_SAMPLES) {
                        samples.add(coordinates(position));
                    }
                } else {
                    pending++;
                }
                if (action == null || record.conflicted() != (action == AdministrativeAction.RETRY)) {
                    continue;
                }
                if (action == AdministrativeAction.RESTORE && record.restoreAt() <= now) {
                    results.merge(AdministrativeResult.ALREADY_DUE, 1, Integer::sum);
                    continue;
                }
                if (queued >= MAX_ACTIONS) {
                    deferred++;
                    continue;
                }
                AdministrativeResult result = WorldProtectionEngine.administer(level, position, action);
                results.merge(result, 1, Integer::sum);
                if (result == AdministrativeResult.QUEUED) {
                    queued++;
                }
            }
        }
        String message = "WSPE region | pending=" + pending + " | conflicts=" + conflicts + " | unloadedChunks=" + unloaded
                + " | unreadableChunks=" + unreadable + " | invalidRecords=" + invalid;
        if (listConflicts) {
            message += " | conflictSamples=" + samples + " (up to " + MAX_SAMPLES + ")";
        }
        if (action != null) {
            message += " | action=" + action + " | results=" + results + " | deferred=" + deferred
                    + " | Queued records remain subject to the normal restoration scheduler.";
            LOGGER.info("WSPE administration | actor={} | dimension={} | from={} | to={} | {}", source.getTextName(),
                    level.dimension(), from, to, message);
        }
        return success(source, message, action == null ? (listConflicts ? conflicts : pending + conflicts)
                : results.getOrDefault(AdministrativeResult.QUEUED, 0));
    }

    private static String coordinates(BlockPos position) {
        return position.getX() + " " + position.getY() + " " + position.getZ();
    }

    private static int success(CommandSourceStack source, String message, int result) {
        source.sendSuccess(() -> Component.literal(message), false);
        return result;
    }

    private static int failure(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal("WSPE | " + message));
        return 0;
    }

    private record Region(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        static Region between(BlockPos a, BlockPos b) {
            return new Region(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                    Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        }

        long chunkCount() {
            return ((long) (maxX >> 4) - (minX >> 4) + 1) * ((long) (maxZ >> 4) - (minZ >> 4) + 1);
        }

        boolean contains(BlockPos position) {
            return position.getX() >= minX && position.getX() <= maxX && position.getY() >= minY
                    && position.getY() <= maxY && position.getZ() >= minZ && position.getZ() <= maxZ;
        }
    }
}

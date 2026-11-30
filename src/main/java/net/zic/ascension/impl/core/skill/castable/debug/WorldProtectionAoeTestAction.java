package net.zic.ascension.impl.core.skill.castable.debug;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.skill.castable.action.ActionSubject;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.api.ascension.datapack.TypeRegistries;
import net.zic.ascension.world_protection.api.ModificationTicket;
import net.zic.ascension.world_protection.api.ModificationTicket.Status;
import net.zic.ascension.world_protection.api.WorldProtectionAPI;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public record WorldProtectionAoeTestAction(int radius, int restorationDelayTicks, int destructionAttemptsPerTick) implements SkillAction {
    private static final Identifier ID = AscensionCraft.prefix("wpe_aoe_test");

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int DESTRUCTION_ATTEMPTS_PER_TICK = 256;
    private static final int MAX_QUEUED_CASTS = 64;
    private static final int UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final Map<MinecraftServer, ArrayDeque<DestructionJob>> JOBS = new IdentityHashMap<>();

    public static final MapCodec<WorldProtectionAoeTestAction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(1, 96).optionalFieldOf("radius", 32).forGetter(WorldProtectionAoeTestAction::radius),
            Codec.intRange(1, 72000).optionalFieldOf("restoration_delay_ticks", (int) WorldProtectionAPI.DEFAULT_RESTORATION_DELAY_TICKS)
                    .forGetter(WorldProtectionAoeTestAction::restorationDelayTicks),
            Codec.intRange(1, 2048).optionalFieldOf("destruction_attempts_per_tick", DESTRUCTION_ATTEMPTS_PER_TICK)
                    .forGetter(WorldProtectionAoeTestAction::destructionAttemptsPerTick)
    ).apply(instance, WorldProtectionAoeTestAction::new));

    private static final CodecType<SkillAction> TYPE = new CodecType<>(CODEC);

    @Override
    public CodecType<SkillAction> getType() {
        return TYPE;
    }

    @Override
    public ActionSubject subject() {
        return ActionSubject.CASTER;
    }

    @Override
    public void apply(SkillActionContext context) {
        if (!(context.caster() instanceof ServerPlayer player) || !player.isCreative()) {
            if (context.caster() instanceof ServerPlayer caster) {
                caster.sendSystemMessage(Component.literal("WPE AOE Test requires Creative mode."));
            }
            return;
        }

        ArrayDeque<DestructionJob> jobs = JOBS.computeIfAbsent(context.level().getServer(), ignored -> new ArrayDeque<>());
        if (jobs.size() >= MAX_QUEUED_CASTS) {
            player.sendSystemMessage(Component.literal("WPE AOE Test: destruction queue full."));
            return;
        }

        BlockPos center = player.blockPosition().immutable();
        Iterable<BlockPos> positions = () -> BlockPos.betweenClosedStream(
                center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius)
        ).filter(pos -> {
            int dx = pos.getX() - center.getX();
            int dy = pos.getY() - center.getY();
            int dz = pos.getZ() - center.getZ();
            return dx * dx + dy * dy + dz * dz <= radius * radius;
        }).iterator();

        player.sendSystemMessage(Component.literal("WPE AOE Test: radius " + radius
                + ", center " + center.toShortString() + ", effective restoration delay " + WorldProtectionAPI.effectiveRestorationDelayTicks(restorationDelayTicks) + " ticks."));

        jobs.addLast(new DestructionJob(context.level(), player.getUUID(), context.skill(), positions.iterator(),
                restorationDelayTicks, destructionAttemptsPerTick));
    }

    private static final class DestructionJob {
        private final ServerLevel level;
        private final UUID caster;
        private final Identifier source;
        private final Iterator<BlockPos> positions;
        private final int delayTicks, attemptsPerTick;
        private final Map<Status, Integer> counts = new EnumMap<>(Status.class);

        private DestructionJob(ServerLevel level, UUID caster, Identifier source, Iterator<BlockPos> positions,
                               int delayTicks, int attemptsPerTick) {
            this.level = level;
            this.caster = caster;
            this.source = source;
            this.positions = positions;
            this.delayTicks = delayTicks;
            this.attemptsPerTick = attemptsPerTick;
        }

        private void destroyNext() {
            BlockPos position = positions.next();
            BlockState replacement = Blocks.AIR.defaultBlockState();
            try (ModificationTicket ticket = WorldProtectionAPI.beginModification(level, source, position,
                    replacement, delayTicks)) {
                Status result = ticket.status();
                if (ticket.allowed()) {
                    if (!level.getBlockState(position).equals(replacement)) {
                        level.setBlock(position, replacement, UPDATE_FLAGS);
                    }
                    result = ticket.commit();
                }
                counts.merge(result, 1, Integer::sum);
            }
        }

        private int count(Status status) {
            return counts.getOrDefault(status, 0);
        }

        private void finish(String status) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(caster);
            if (player != null) {
                int processed = counts.values().stream().mapToInt(Integer::intValue).sum();
                player.sendSystemMessage(Component.literal("WPE AOE Test: " + status
                        + " | processed=" + processed
                        + " | modified=" + count(Status.MODIFIED)
                        + " | extended=" + count(Status.EXTENDED)
                        + " | unchanged=" + count(Status.UNCHANGED)
                        + " | protected=" + count(Status.PROTECTED)
                        + " | disabled=" + count(Status.DISABLED)
                        + " | unavailable=" + count(Status.UNAVAILABLE)
                        + " | conflicts=" + count(Status.CONFLICT)
                        + " | capacityRejected=" + count(Status.CAPACITY_REJECTED)
                        + " | failed=" + count(Status.FAILED)));
            }
        }
    }

    @EventBusSubscriber(modid = AscensionCraft.MOD_ID)
    public static final class DestructionEvents {
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onServerTick(ServerTickEvent.Post event) {
            ArrayDeque<DestructionJob> jobs = JOBS.get(event.getServer());
            if (jobs == null) {
                return;
            }
            int attempts = DESTRUCTION_ATTEMPTS_PER_TICK;
            if (!jobs.isEmpty()) {
                attempts = jobs.stream().mapToInt(job -> job.attemptsPerTick).min().orElse(DESTRUCTION_ATTEMPTS_PER_TICK);
            }
            for (int i = 0; i < attempts && !jobs.isEmpty(); i++) {
                DestructionJob job = jobs.removeFirst();
                try {
                    if (!job.positions.hasNext()) {
                        job.finish("COMPLETED");
                        continue;
                    }
                    job.destroyNext();
                    jobs.addLast(job);
                } catch (RuntimeException exception) {
                    job.counts.merge(Status.FAILED, 1, Integer::sum);
                    LOGGER.error("WPE AOE Test destruction failed", exception);
                    job.finish("FAILED");
                }
            }
            if (jobs.isEmpty()) {
                JOBS.remove(event.getServer());
            }
        }

        @SubscribeEvent
        public static void onServerStopped(ServerStoppedEvent event) {
            JOBS.remove(event.getServer());
        }
    }

    @EventBusSubscriber(modid = AscensionCraft.MOD_ID)
    public static final class Registration {
        @SubscribeEvent
        public static void onRegister(RegisterEvent event) {
            if (event.getRegistryKey().equals(TypeRegistries.SKILL_ACTION_TYPE_REGISTRY.key())) {
                event.register(TypeRegistries.SKILL_ACTION_TYPE_REGISTRY.key(), helper -> helper.register(ID, TYPE));
            }
        }
    }
}

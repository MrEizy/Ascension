package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.GameMasterBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.world_protection.api.WorldProtectionAPI;
import net.zic.ascension.world_protection.api.ModificationTicket;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Block destruction engine: any area shape (sphere, crater, tunnel, cone...), instant or rippling outward over time, filtered by
 * hardness/tags, optional drops, debris particles, replacement blocks, regeneration, and protection-plugin friendly (fires
 * BreakBlockEvent for players).
 */
public final class FxBlocks {
    private FxBlocks() {
    }

    public enum Mode implements FxEnum {
        INSTANT, RIPPLE;
        public static final Codec<Mode> CODEC = FxEnum.codec(Mode.class);
    }

    public record Pacing(Mode mode, int duration, int blocksPerTick, int maxBlocks) {
        public static final Pacing DEFAULT = new Pacing(Mode.INSTANT, 10, 0, 20000);
        public static final Codec<Pacing> CODEC = RecordCodecBuilder.create(i -> i.group(
                Mode.CODEC.optionalFieldOf("mode", Mode.INSTANT).forGetter(Pacing::mode),
                Codec.INT.optionalFieldOf("duration", 10).forGetter(Pacing::duration),
                Codec.INT.optionalFieldOf("blocks_per_tick", 0).forGetter(Pacing::blocksPerTick),
                Codec.INT.optionalFieldOf("max_blocks", 20000).forGetter(Pacing::maxBlocks)
        ).apply(i, Pacing::new));
    }

    public record Filter(double maxHardness, Optional<Identifier> whitelist, Optional<Identifier> blacklist,
                         boolean destroyUnbreakable, boolean skipBlockEntities, boolean breakFluids) {
        public static final Filter DEFAULT = new Filter(-1.0D, Optional.empty(), Optional.empty(), false, true, false);
        public static final Codec<Filter> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.optionalFieldOf("max_hardness", -1.0D).forGetter(Filter::maxHardness),
                Identifier.CODEC.optionalFieldOf("whitelist_tag").forGetter(Filter::whitelist),
                Identifier.CODEC.optionalFieldOf("blacklist_tag").forGetter(Filter::blacklist),
                Codec.BOOL.optionalFieldOf("destroy_unbreakable", false).forGetter(Filter::destroyUnbreakable),
                Codec.BOOL.optionalFieldOf("skip_block_entities", true).forGetter(Filter::skipBlockEntities),
                Codec.BOOL.optionalFieldOf("break_fluids", false).forGetter(Filter::breakFluids)
        ).apply(i, Filter::new));
    }

    public record Result(boolean drops, double dropChance, Optional<Identifier> replaceWith, int regenAfter, int debris,
                         double debrisSpeed, double effectChance) {
        public static final Result DEFAULT = new Result(false, 1.0D, Optional.empty(), 0, 0, 0.3D, 0.2D);
        public static final Codec<Result> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.BOOL.optionalFieldOf("drops", false).forGetter(Result::drops),
                Codec.DOUBLE.optionalFieldOf("drop_chance", 1.0D).forGetter(Result::dropChance),
                Identifier.CODEC.optionalFieldOf("replace_with").forGetter(Result::replaceWith),
                Codec.INT.optionalFieldOf("regen_after", 0).forGetter(Result::regenAfter),
                Codec.INT.optionalFieldOf("debris", 0).forGetter(Result::debris),
                Codec.DOUBLE.optionalFieldOf("debris_speed", 0.3D).forGetter(Result::debrisSpeed),
                Codec.DOUBLE.optionalFieldOf("effect_chance", 0.2D).forGetter(Result::effectChance)
        ).apply(i, Result::new));
    }

    public record Spec(FxTargeting.Area area, Pacing pacing, Filter filter, Result result, boolean respectProtection) {
        public static final com.mojang.serialization.MapCodec<Spec> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                FxTargeting.Area.CODEC.optionalFieldOf("area", FxTargeting.Area.DEFAULT).forGetter(Spec::area),
                Pacing.CODEC.optionalFieldOf("pacing", Pacing.DEFAULT).forGetter(Spec::pacing),
                Filter.CODEC.optionalFieldOf("filter", Filter.DEFAULT).forGetter(Spec::filter),
                Result.CODEC.optionalFieldOf("result", Result.DEFAULT).forGetter(Spec::result),
                Codec.BOOL.optionalFieldOf("respect_protection", true).forGetter(Spec::respectProtection)
        ).apply(i, Spec::new));
        public static final Codec<Spec> CODEC = MAP_CODEC.codec();
    }

    // ── runtime ────────────────────────────────────────────────────────────────────────

    private static final List<Job> JOBS = new ArrayList<>();
    private static final Identifier DEFAULT_SOURCE = AscensionCraft.prefix("block_break");

    private static final class Job {
        ServerLevel level;
        UUID owner;
        Identifier source;
        Spec spec;
        Vec3 origin;
        List<BlockPos> positions;
        int next;
        int perTick;
    }

    public static void start(ServerLevel level, LivingEntity caster, Vec3 anchor, float yaw, float pitch, SkillActionContext sv, Spec spec) {
        FxTargeting.Resolved area = spec.area().resolve(sv);
        Vec3 origin = anchor.add(spec.area().frame().toWorld(spec.area().offset(), yaw, pitch));
        int ext = (int) Math.ceil(Math.min(area.extent(), 64.0D));
        BlockPos center = BlockPos.containing(origin);
        List<BlockPos> list = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = -ext; x <= ext; x++) {
            for (int y = -ext; y <= ext; y++) {
                for (int z = -ext; z <= ext; z++) {
                    cursor.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    Vec3 local = spec.area().frame().toLocal(Vec3.atCenterOf(cursor).subtract(origin), yaw, pitch);
                    if (area.contains(local, 0.0D)) list.add(cursor.immutable());
                }
            }
        }
        list.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(origin.x, origin.y, origin.z)));
        int max = Math.max(1, spec.pacing().maxBlocks());
        if (list.size() > max) list = new ArrayList<>(list.subList(0, max));
        Job job = new Job();
        job.level = level;
        job.owner = caster == null ? null : caster.getUUID();
        job.source = sv.skill();
        job.spec = spec;
        job.origin = origin;
        job.positions = list;
        if (spec.pacing().mode() == Mode.INSTANT) {
            job.perTick = list.size();
        } else if (spec.pacing().blocksPerTick() > 0) {
            job.perTick = spec.pacing().blocksPerTick();
        } else {
            job.perTick = (int) Math.ceil(list.size() / (double) Math.max(1, spec.pacing().duration()));
        }
        job.perTick = Math.max(1, job.perTick);
        step(job); // first batch right away
        if (job.next < job.positions.size()) JOBS.add(job);
    }

    private static void step(Job job) {
        ServerLevel level = job.level;
        RandomSource rng = level.getRandom();
        LivingEntity owner = job.owner == null ? null : level.getEntity(job.owner) instanceof LivingEntity l ? l : null;
        if (job.owner != null && owner == null && job.spec.respectProtection()) {
            job.next = job.positions.size();
            return;
        }
        int end = Math.min(job.positions.size(), job.next + job.perTick);
        for (; job.next < end; job.next++) {
            breakBlock(job, job.positions.get(job.next), owner, rng);
        }
    }

    private static void breakBlock(Job job, BlockPos pos, LivingEntity owner, RandomSource rng) {
        breakOne(job.level, pos, owner, job.origin, job.spec.filter(), job.spec.result(), job.spec.respectProtection(), rng, job.source);
    }

    /**
     * Breaks one block the way block_break does (filters, protection, effects, drops, replacement, regrowth). For other systems
     * that carve terrain, such as slash_wave is where debris flies away from.
     */
    public static void breakOne(ServerLevel level, BlockPos pos, LivingEntity owner, Vec3 origin, Filter f, Result res,
                                boolean respectProtection, RandomSource rng) {
        breakOne(level, pos, owner, origin, f, res, respectProtection, rng, DEFAULT_SOURCE);
    }

    public static void breakOne(ServerLevel level, BlockPos pos, LivingEntity owner, Vec3 origin, Filter f, Result res,
                                boolean respectProtection, RandomSource rng, Identifier source) {
        if (!level.isInWorldBounds(pos)) return;
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return;
        BlockState state = chunk.getBlockState(pos);
        if (state.isAir()) return;
        if (!f.destroyUnbreakable() && state.getDestroySpeed(level, pos) < 0.0F) return;
        if (f.maxHardness() >= 0.0D && state.getDestroySpeed(level, pos) > f.maxHardness()) return;
        if (f.whitelist().isPresent() && !state.is(TagKey.create(Registries.BLOCK, f.whitelist().get()))) return;
        if (f.blacklist().isPresent() && state.is(TagKey.create(Registries.BLOCK, f.blacklist().get()))) return;
        if (f.skipBlockEntities() && level.getBlockEntity(pos) != null) return;
        if (!f.breakFluids() && state.getBlock() instanceof LiquidBlock) return;
        if (respectProtection && owner instanceof ServerPlayer player) {
            if (!level.mayInteract(player, pos) || player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())
                    || (state.getBlock() instanceof GameMasterBlock && !player.canUseGameMasterBlocks())
                    || NeoForge.EVENT_BUS.post(new BreakBlockEvent(level, pos, state, player)).isCanceled()) return;
            if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != chunk
                    || !chunk.getBlockState(pos).equals(state)) return;
        }

        BlockState replacement = res.replaceWith()
                .map(id -> BuiltInRegistries.BLOCK.getValue(id).defaultBlockState())
                .orElse(Blocks.AIR.defaultBlockState());
        if (state.equals(replacement)) return;
        Identifier attribution = source == null ? DEFAULT_SOURCE : source;
        try (ModificationTicket ticket = res.regenAfter() > 0
                ? WorldProtectionAPI.beginModification(level, attribution, pos, replacement, res.regenAfter())
                : WorldProtectionAPI.beginModification(level, attribution, pos, replacement)) {
            if (ticket.status() == ModificationTicket.Status.DISABLED) {
                if (WorldProtectionAPI.isMutationBlocked(level, pos)) return;
                if (res.drops() && rng.nextDouble() < res.dropChance()) {
                    if (!level.destroyBlock(pos, true, owner)) return;
                    if (!replacement.isAir()) level.setBlock(pos, replacement, Block.UPDATE_CLIENTS);
                } else if (!level.setBlock(pos, replacement, Block.UPDATE_CLIENTS)) {
                    return;
                }
            } else {
                if (!ticket.allowed()) return;
                boolean modified = level.setBlock(pos, replacement, Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
                ModificationTicket.Status result = ticket.commit();
                if (!modified || result != ModificationTicket.Status.MODIFIED) return;
            }
        }
        if (res.debris() > 0) {
            Vec3 c = Vec3.atCenterOf(pos);
            Vec3 out = c.subtract(origin);
            Vec3 dir = out.lengthSqr() < 1.0E-6D ? new Vec3(0, 1, 0) : out.normalize();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), c.x, c.y, c.z, res.debris(),
                    dir.x * 0.3D, dir.y * 0.3D + 0.2D, dir.z * 0.3D, res.debrisSpeed());
        }
        if (rng.nextDouble() < res.effectChance()) {
            level.levelEvent(2001, pos, Block.getId(state));
        }
    }

    @EventBusSubscriber(modid = AscensionCraft.MOD_ID)
    public static final class Events {
        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            if (!JOBS.isEmpty()) {
                for (Job job : new ArrayList<>(JOBS)) {
                    step(job);
                    if (job.next >= job.positions.size()) JOBS.remove(job);
                }
            }
        }

        @SubscribeEvent
        public static void onServerStopping(ServerStoppingEvent event) {
            JOBS.clear();
        }

        @SubscribeEvent
        public static void onServerStopped(ServerStoppedEvent event) {
            JOBS.clear();
        }
    }

}

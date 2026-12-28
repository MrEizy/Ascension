package net.zic.ascension.worldgen.dimension.inheritance;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.zic.ascension.api.ascension.capabilities.AscensionEntityDataProvider;
import net.zic.ascension.api.ascension.capabilities.CoreCapabilities;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.bloodline.Bloodline;
import net.zic.ascension.api.ascension.core.bloodline.BloodlineInstance;
import net.zic.ascension.api.ascension.core.physique.Physique;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.ascension.core.technique.Technique;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.common.blocks.inheritance.InheritanceSteleBlock;
import net.zic.ascension.impl.core.connection.Connected;
import net.zic.ascension.impl.core.evolution.EvolutionService;
import net.zic.ascension.impl.core.technique.AlchemyTechnique;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class InheritanceGrants {
    public record Outcome(Identifier granted, Component failure) {
    }

    private InheritanceGrants() {
    }

    public static Outcome grantAny(ServerPlayer player, InheritanceSteleBlock.Kind kind, List<String> pool, int bloodlinePurity) {
        List<String> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled);
        Component failure = null;
        for (String entry : shuffled) {
            Identifier id = InheritanceStructures.parseId(entry);
            Component result = switch (kind) {
                case TECHNIQUE -> technique(player, id);
                case PHYSIQUE -> physique(player, id);
                case BLOODLINE -> bloodline(player, id, bloodlinePurity);
            };
            if (result == null) {
                return new Outcome(id, null);
            }
            failure = result;
        }
        return new Outcome(null, failure);
    }

    private static OriginSource source(ServerPlayer player) {
        AscensionEntityDataProvider holder = player.getCapability(CoreCapabilities.ASCENSION_ENTITY_DATA_PROVIDER_CAPABILITY);
        if (holder == null || holder.getData() == null) {
            return null;
        }
        return holder.getData().getSource();
    }

    private static Component technique(ServerPlayer player, Identifier id) {
        Level level = player.level();
        Technique<?> target = CoreRegistries.safeAccess(CoreRegistries.TECHNIQUE_REGISTRY, id, level.registryAccess());
        OriginSource source = source(player);
        if (target == null || source == null) {
            return Component.translatable("ascension.inheritance.grant.unknown_technique", id.toString());
        }
        if (AscensionOriginSourceHelper.hasTechnique(source, id)) {
            return Component.translatable("ascension.inheritance.grant.already_technique");
        }
        if (target instanceof Connected connected) {
            Component failure = connected.connections().failureMessage(source, level.registryAccess());
            if (failure != null) {
                return failure;
            }
        }
        if (target instanceof AlchemyTechnique alchemy && !alchemy.basic()) {
            long specialized = AscensionOriginSourceHelper.getTechniques(source).stream()
                    .map(known -> CoreRegistries.TECHNIQUE_REGISTRY.get(level.registryAccess()).getValue(known))
                    .filter(known -> known instanceof AlchemyTechnique knownAlchemy && !knownAlchemy.basic())
                    .count();
            if (specialized >= AlchemyTechnique.MAX_LEARNED_SPECIALIZED) {
                return Component.translatable("ascension.alchemy.technique.limit_reached", AlchemyTechnique.MAX_LEARNED_SPECIALIZED);
            }
        }
        return AscensionOriginSourceHelper.addTechnique(source, id) ? null : Component.translatable("ascension.inheritance.grant.technique_failed");
    }

    private static Component physique(ServerPlayer player, Identifier id) {
        Level level = player.level();
        OriginSource source = source(player);
        if (source == null) {
            return Component.translatable("ascension.inheritance.grant.no_data");
        }
        if (EvolutionService.isRepeatOfPhysiqueEvolution(player, id)) {
            return Component.translatable("ascension.inheritance.grant.already_physique");
        }
        EvolutionService.Result evolution = EvolutionService.tryEvolvePhysique(player, source, id, level.registryAccess());
        if (evolution == EvolutionService.Result.EVOLVED) {
            return null;
        }
        if (evolution == EvolutionService.Result.FAILED) {
            return Component.translatable("ascension.inheritance.grant.physique_blocked");
        }
        Physique<?> definition = CoreRegistries.safeAccess(CoreRegistries.PHYSIQUE_REGISTRY, id, level.registryAccess());
        if (definition instanceof Connected connected) {
            Component failure = connected.connections().failureMessage(source, level.registryAccess());
            if (failure != null) {
                return failure;
            }
        }
        return AscensionOriginSourceHelper.setPhysique(source, id) ? null : Component.translatable("ascension.inheritance.grant.physique_failed");
    }

    private static Component bloodline(ServerPlayer player, Identifier id, int purity) {
        Level level = player.level();
        OriginSource source = source(player);
        BloodlineInstance<?> bloodline = BloodlineInstance.create(id, level.registryAccess());
        if (source == null || bloodline == null) {
            return Component.translatable("ascension.inheritance.grant.unknown_bloodline", id.toString());
        }
        bloodline.getData().setPurity(purity);
        Bloodline<?> definition = CoreRegistries.safeAccess(CoreRegistries.BLOODLINE_REGISTRY, id, level.registryAccess());
        if (definition instanceof Connected connected) {
            Component failure = connected.connections().failureMessage(source, level.registryAccess());
            if (failure != null) {
                return failure;
            }
        }
        return AscensionOriginSourceHelper.addBloodline(source, bloodline, true) ? null : Component.translatable("ascension.inheritance.grant.bloodline_failed");
    }
}

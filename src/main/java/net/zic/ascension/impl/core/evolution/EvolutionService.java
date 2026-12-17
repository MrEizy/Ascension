package net.zic.ascension.impl.core.evolution;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.bloodline.Bloodline;
import net.zic.ascension.api.ascension.core.bloodline.BloodlineInstance;
import net.zic.ascension.api.ascension.core.physique.Physique;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.ascension.core.skill.ProgressingSkillData;
import net.zic.ascension.api.ascension.core.skill.SkillProgressionResolver;
import net.zic.ascension.api.ascension.core.skill.SkillProgressionService;
import net.zic.ascension.api.ascension.core.skill.SkillProgressionSnapshot;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.impl.core.connection.ConnectionRequirements;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Runs evolutions. There are two ways to trigger one:
 * <ul>
 *   <li>catalyst: the transfer items call tryEvolve... when a bloodline / physique item is used</li>
 *   <li>absorb_catalyst: an absorption_cultivation skill finishes absorbing an item or block, see checkAbsorb / applyAbsorb</li>
 * </ul>
 */
public final class EvolutionService {
    // The catalyst used for each player's last physique evolution, and when. Holding right click on a stack repeats the use,
    // and the repeat would otherwise swap the freshly evolved physique for the catalyst's own.
    private static final Map<UUID, RecentEvolution> RECENT_PHYSIQUE = new HashMap<>();
    private static final long REPEAT_GUARD_TICKS = 100L;

    private record RecentEvolution(Identifier catalyst, long gameTime) {
    }

    private EvolutionService() {
    }

    /** true if this player evolved their physique with this catalyst a moment ago, so this use is a repeat of the same click */
    public static boolean isRepeatOfPhysiqueEvolution(Player player, Identifier catalystId) {
        RecentEvolution recent = RECENT_PHYSIQUE.get(player.getUUID());
        return recent != null && recent.catalyst().equals(catalystId)
                && player.level().getGameTime() - recent.gameTime() < REPEAT_GUARD_TICKS;
    }

    public enum Result {
        /** the item is not a catalyst for anything the player has, handle it as a normal transfer item */
        NOT_APPLICABLE,
        EVOLVED,
        /** it is a catalyst but the evolution did not happen, the player was told why */
        FAILED
    }

    /**
     * @param result  EVOLVED means an evolution is possible right now, FAILED means something matched but its requirements are not met
     * @param failure the first unmet requirement when result is FAILED
     */
    public record AbsorbCheck(Result result, @Nullable Component failure) {
        public boolean possible() {
            return result == Result.EVOLVED;
        }
    }

    // ── catalyst (bloodline / physique items) ──────────────────────────────────────────

    public static Result tryEvolveBloodline(Player player, OriginSource source, Identifier catalystId, RegistryAccess access) {
        Component firstFailure = null;
        for (Identifier heldId : List.copyOf(AscensionOriginSourceHelper.getBloodlines(source))) {
            Bloodline<?> definition = CoreRegistries.safeAccess(CoreRegistries.BLOODLINE_REGISTRY, heldId, access);
            if (!(definition instanceof Evolving evolving)) continue;
            int purity = AscensionOriginSourceHelper.getBloodlineData(source, heldId).getPurity();
            for (EvolutionRequirements evolution : evolving.evolutions()) {
                if (!evolution.catalysts().contains(catalystId)) continue;
                Component failure = bloodlineFailure(source, heldId, evolution, access, purity);
                if (failure == null) failure = evolveBloodline(player, source, heldId, evolution, access);
                if (failure == null) return Result.EVOLVED;
                if (firstFailure == null) firstFailure = failure;
            }
        }
        return transferResult(player, firstFailure);
    }

    public static Result tryEvolvePhysique(Player player, OriginSource source, Identifier catalystId, RegistryAccess access) {
        Identifier heldId = AscensionOriginSourceHelper.getPhysiqueId(source);
        if (heldId == null) return Result.NOT_APPLICABLE;
        Physique<?> definition = CoreRegistries.safeAccess(CoreRegistries.PHYSIQUE_REGISTRY, heldId, access);
        if (!(definition instanceof Evolving evolving)) return Result.NOT_APPLICABLE;
        Component firstFailure = null;
        for (EvolutionRequirements evolution : evolving.evolutions()) {
            if (!evolution.catalysts().contains(catalystId)) continue;
            Component failure = physiqueFailure(source, heldId, evolution, access);
            if (failure == null) {
                if (evolvePhysique(player, source, heldId, evolution, access)) {
                    RECENT_PHYSIQUE.put(player.getUUID(), new RecentEvolution(catalystId, player.level().getGameTime()));
                    return Result.EVOLVED;
                }
                failure = Component.translatable("ascension.evolution.fail.cannot_add");
            }
            if (firstFailure == null) firstFailure = failure;
        }
        return transferResult(player, firstFailure);
    }

    private static Result transferResult(Player player, @Nullable Component failure) {
        if (failure == null) return Result.NOT_APPLICABLE;
        player.sendOverlayMessage(failure);
        return Result.FAILED;
    }

    public static AbsorbCheck checkAbsorb(OriginSource source, Identifier absorbedId, RegistryAccess access) {
        Component firstFailure = null;
        Identifier physiqueId = AscensionOriginSourceHelper.getPhysiqueId(source);
        if (physiqueId != null
                && CoreRegistries.safeAccess(CoreRegistries.PHYSIQUE_REGISTRY, physiqueId, access) instanceof Evolving evolving) {
            for (EvolutionRequirements evolution : evolving.evolutions()) {
                if (!evolution.absorbCatalysts().contains(absorbedId)) continue;
                Component failure = physiqueFailure(source, physiqueId, evolution, access);
                if (failure == null) return new AbsorbCheck(Result.EVOLVED, null);
                if (firstFailure == null) firstFailure = failure;
            }
        }
        for (Identifier heldId : List.copyOf(AscensionOriginSourceHelper.getBloodlines(source))) {
            if (!(CoreRegistries.safeAccess(CoreRegistries.BLOODLINE_REGISTRY, heldId, access) instanceof Evolving evolving)) continue;
            int purity = AscensionOriginSourceHelper.getBloodlineData(source, heldId).getPurity();
            for (EvolutionRequirements evolution : evolving.evolutions()) {
                if (!evolution.absorbCatalysts().contains(absorbedId)) continue;
                Component failure = bloodlineFailure(source, heldId, evolution, access, purity);
                if (failure == null) return new AbsorbCheck(Result.EVOLVED, null);
                if (firstFailure == null) firstFailure = failure;
            }
        }
        return firstFailure == null ? new AbsorbCheck(Result.NOT_APPLICABLE, null) : new AbsorbCheck(Result.FAILED, firstFailure);
    }

    public static boolean applyAbsorb(Player player, OriginSource source, Identifier absorbedId, RegistryAccess access) {
        boolean evolved = false;
        Identifier physiqueId = AscensionOriginSourceHelper.getPhysiqueId(source);
        if (physiqueId != null
                && CoreRegistries.safeAccess(CoreRegistries.PHYSIQUE_REGISTRY, physiqueId, access) instanceof Evolving evolving) {
            for (EvolutionRequirements evolution : evolving.evolutions()) {
                if (evolution.absorbCatalysts().contains(absorbedId)
                        && physiqueFailure(source, physiqueId, evolution, access) == null
                        && evolvePhysique(player, source, physiqueId, evolution, access)) {
                    evolved = true;
                    break;
                }
            }
        }
        for (Identifier heldId : List.copyOf(AscensionOriginSourceHelper.getBloodlines(source))) {
            if (!(CoreRegistries.safeAccess(CoreRegistries.BLOODLINE_REGISTRY, heldId, access) instanceof Evolving evolving)) continue;
            int purity = AscensionOriginSourceHelper.getBloodlineData(source, heldId).getPurity();
            for (EvolutionRequirements evolution : evolving.evolutions()) {
                if (evolution.absorbCatalysts().contains(absorbedId)
                        && bloodlineFailure(source, heldId, evolution, access, purity) == null
                        && evolveBloodline(player, source, heldId, evolution, access) == null) {
                    evolved = true;
                    break;
                }
            }
        }
        return evolved;
    }

    private static @Nullable Component physiqueFailure(OriginSource source, Identifier heldId,
                                                       EvolutionRequirements evolution, RegistryAccess access) {
        Component failure = evolution.failureMessage(source, access, 0);
        if (failure != null) return failure;
        Physique<?> target = CoreRegistries.safeAccess(CoreRegistries.PHYSIQUE_REGISTRY, evolution.into(), access);
        if (target == null) return Component.translatable("ascension.evolution.fail.unknown_target");
        if (heldId.equals(evolution.into()) || !target.requirements().test(source)) {
            return Component.translatable("ascension.evolution.fail.cannot_add");
        }
        return null;
    }

    private static @Nullable Component bloodlineFailure(OriginSource source, Identifier heldId,
                                                         EvolutionRequirements evolution, RegistryAccess access, int purity) {
        Component failure = evolution.failureMessage(source, access, purity);
        if (failure != null) return failure;
        Bloodline<?> target = CoreRegistries.safeAccess(CoreRegistries.BLOODLINE_REGISTRY, evolution.into(), access);
        if (target == null) return Component.translatable("ascension.evolution.fail.unknown_target");
        if (heldId.equals(evolution.into()) || !target.requirements().test(source)) {
            return Component.translatable("ascension.evolution.fail.cannot_add");
        }
        return null;
    }

    // ── shared ────────────────────────────────────────────────────────────────────────

    /** @return null if it evolved, otherwise why it did not */
    private static @Nullable Component evolveBloodline(Player player, OriginSource source, Identifier heldId,
                                                       EvolutionRequirements evolution, RegistryAccess access) {
        BloodlineInstance<?> target = BloodlineInstance.create(evolution.into(), access);
        if (target == null) {
            return Component.translatable("ascension.evolution.fail.unknown_target");
        }
        target.getData().setPurity(evolution.resultPurity());
        // the new bloodline goes on first, so a failed add never costs the player the one they have
        if (!AscensionOriginSourceHelper.addBloodline(source, target, true)) {
            return Component.translatable("ascension.evolution.fail.cannot_add");
        }
        AscensionOriginSourceHelper.removeBloodline(source, heldId);
        player.sendOverlayMessage(Component.translatable("ascension.evolution.success",
                ConnectionRequirements.bloodlineName(evolution.into(), access)));
        return null;
    }

    private static boolean evolvePhysique(Player player, OriginSource source, Identifier heldId,
                                          EvolutionRequirements evolution, RegistryAccess access) {
        if (CoreRegistries.safeAccess(CoreRegistries.PHYSIQUE_REGISTRY, evolution.into(), access) == null) {
            AscensionCraft.LOGGER.warn("[Evolution] {} evolves into {}, which is not registered", heldId, evolution.into());
            return false;
        }
        Map<Identifier, SkillProgressionSnapshot> inherited = new HashMap<>();
        for (Identifier skill : List.copyOf(AscensionOriginSourceHelper.getSkills(source))) {
            if (AscensionOriginSourceHelper.getSkillOwners(source, skill).contains(heldId)
                    && AscensionOriginSourceHelper.getSkillData(source, skill) instanceof ProgressingSkillData) {
                inherited.put(skill, SkillProgressionResolver.resolve(source, skill));
            }
        }
        if (!AscensionOriginSourceHelper.setPhysique(source, evolution.into())) {
            return false;
        }
        inherited.forEach((skill, progression) -> {
            if (AscensionOriginSourceHelper.getSkillOwners(source, skill).contains(evolution.into())) {
                SkillProgressionService.inheritProgression(source, skill, progression);
            }
        });
        player.sendOverlayMessage(Component.translatable("ascension.evolution.success",
                ConnectionRequirements.physiqueName(evolution.into(), access)));
        return true;
    }
}
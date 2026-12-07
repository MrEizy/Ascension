package net.zic.ascension.impl.core.skill.mode;

import com.google.common.collect.MapMaker;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.progression.ProgressAction;
import net.zic.ascension.api.ascension.core.progression.ProgressActionReference;
import net.zic.ascension.api.ascension.core.skill.Skill;
import net.zic.ascension.api.ascension.core.skill.mode.ManualSkill;
import net.zic.ascension.api.ascension.core.skill.mode.ModeEntry;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.ascension.core.technique.Technique;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.common.util.ModTags;
import net.zic.ascension.impl.core.progression.GrantSkillsAction;
import net.zic.ascension.impl.core.skill.passive.PassiveSkill;
import net.zic.ascension.impl.core.technique.SimpleTechnique;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Works out which passive skills a cultivation manual absorbs, so a datapack technique needs no extra fields: when a
 * technique grants a manual, every always-on (non-toggleable) passive the same technique grants belongs to that manual.
 * Absorbed passives stay real skills (their modifiers, triggers and levels run as before); only the skill menu changes,
 * which hides them from the list and shows them under the manual. A passive tagged {@code ascension:not_absorbed} keeps
 * its own entry. A toggleable passive that one of the manual's modes switches is also left out of the list while the
 * manual is owned, since the mode wheel reaches it. Read by
 * SkillDisplayContainer.
 */
@NullMarked
public final class ManualAbsorption {
    //built from the technique and skill registries, which are fixed for the life of a RegistryAccess; tags are checked per call
    //because /reload rebinds them on the same registries
    private static final Map<RegistryAccess, Links> CACHE = new MapMaker().weakKeys().makeMap();

    private ManualAbsorption() {
    }

    /**
     * The manual that absorbs this skill for the given origin, or null when the skill keeps its own entry. A passive is
     * only absorbed while the origin owns the manual, so it never disappears from the menu altogether.
     */
    public static @Nullable Identifier absorbedBy(OriginSource source, Identifier skillId) {
        RegistryAccess access = source.getRegistryAccess();
        if (access == null) {
            return null;
        }
        Links links = links(access);
        Identifier manualId = links.manualOf.get(skillId);
        if (manualId == null) {
            manualId = links.toggledBy.get(skillId);
        }
        if (manualId == null || !AscensionOriginSourceHelper.hasSkill(source, manualId) || optedOut(skillId, access)) {
            return null;
        }
        return manualId;
    }

    //the absorbed passives the origin owns, in the order the technique grants them
    public static List<Identifier> absorbed(OriginSource source, Identifier manualId) {
        RegistryAccess access = source.getRegistryAccess();
        if (access == null) {
            return List.of();
        }
        List<Identifier> passives = links(access).passivesOf.get(manualId);
        if (passives == null || !AscensionOriginSourceHelper.hasSkill(source, manualId)) {
            return List.of();
        }
        List<Identifier> owned = new ArrayList<>(passives.size());
        for (int i = 0; i < passives.size(); i++) {
            Identifier passive = passives.get(i);
            if (AscensionOriginSourceHelper.hasSkill(source, passive) && !optedOut(passive, access)) {
                owned.add(passive);
            }
        }
        return owned;
    }

    private static boolean optedOut(Identifier skillId, RegistryAccess access) {
        return CoreRegistries.SKILL_REGISTRY.get(access).get(skillId)
                .map(holder -> holder.is(ModTags.Skills.NOT_ABSORBED))
                .orElse(false);
    }

    private static Links links(RegistryAccess access) {
        return CACHE.computeIfAbsent(access, ManualAbsorption::build);
    }

    private static Links build(RegistryAccess access) {
        Map<Identifier, Identifier> manualOf = new HashMap<>();
        Map<Identifier, List<Identifier>> passivesOf = new HashMap<>();
        Registry<Technique<?>> techniques = CoreRegistries.TECHNIQUE_REGISTRY.get(access);
        //sorted so a passive granted by two techniques always lands under the same manual
        List<Identifier> techniqueIds = new ArrayList<>(techniques.keySet());
        techniqueIds.sort(Comparator.comparing(Identifier::toString));

        for (Identifier techniqueId : techniqueIds) {
            if (!(techniques.getValue(techniqueId) instanceof SimpleTechnique technique)) {
                continue;
            }
            List<Identifier> granted = grantedSkills(technique, access);
            Identifier manualId = firstManual(granted, access);
            if (manualId == null) {
                continue;
            }
            for (int i = 0; i < granted.size(); i++) {
                Identifier skillId = granted.get(i);
                Skill<?> skill = CoreRegistries.safeAccess(CoreRegistries.SKILL_REGISTRY, skillId, access);
                //toggleable passives are switched on and off from the menu, so they keep their own entry
                if (!(skill instanceof PassiveSkill passive) || passive.isToggleable() || manualOf.containsKey(skillId)) {
                    continue;
                }
                manualOf.put(skillId, manualId);
                passivesOf.computeIfAbsent(manualId, key -> new ArrayList<>()).add(skillId);
            }
        }
        //a passive one of a manual's modes switches (Reaper's Veil) is reached from the mode wheel, so the list leaves it out too
        Map<Identifier, Identifier> toggledBy = new HashMap<>();
        Registry<Skill<?>> skills = CoreRegistries.SKILL_REGISTRY.get(access);
        List<Identifier> skillIds = new ArrayList<>(skills.keySet());
        skillIds.sort(Comparator.comparing(Identifier::toString));
        for (Identifier skillId : skillIds) {
            if (!(skills.getValue(skillId) instanceof ManualSkill manual) || !manual.isManual()) {
                continue;
            }
            List<ModeEntry> modes = ManualModeService.modes(manual, access);
            for (int i = 0; i < modes.size(); i++) {
                Identifier passive = modes.get(i).skill().isPresent()
                        ? ManualModeService.toggledPassive(modes.get(i).skill().get(), access) : null;
                if (passive != null) {
                    toggledBy.putIfAbsent(passive, skillId);
                }
            }
        }
        return new Links(manualOf, passivesOf, toggledBy);
    }

    private static List<Identifier> grantedSkills(SimpleTechnique technique, RegistryAccess access) {
        List<Identifier> granted = new ArrayList<>();
        List<ProgressActionReference> actions = technique.getOnAddedActions().actions();
        for (int i = 0; i < actions.size(); i++) {
            ProgressAction action = actions.get(i).resolve(access);
            if (action instanceof GrantSkillsAction grant) {
                granted.addAll(grant.skills());
            }
        }
        return granted;
    }

    private static @Nullable Identifier firstManual(List<Identifier> granted, RegistryAccess access) {
        for (int i = 0; i < granted.size(); i++) {
            Skill<?> skill = CoreRegistries.safeAccess(CoreRegistries.SKILL_REGISTRY, granted.get(i), access);
            if (skill instanceof ManualSkill manual && manual.isManual()) {
                return granted.get(i);
            }
        }
        return null;
    }

    private record Links(Map<Identifier, Identifier> manualOf, Map<Identifier, List<Identifier>> passivesOf,
                         Map<Identifier, Identifier> toggledBy) {
    }
}

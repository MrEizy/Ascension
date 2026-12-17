package net.zic.ascension.impl.core.technique;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.technique.Technique;
import net.zic.ascension.api.ascension.datapack.technique.TechniqueType;
import net.zic.ascension.impl.datapack.technique.AscensionTechniqueTypes;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class EvolutionTechnique extends SimpleTechnique {
    private final Identifier evolvesFrom;
    private final Map<Identifier, Identifier> skillInheritance;

    public EvolutionTechnique(SimpleTechnique base, Identifier evolvesFrom, Map<Identifier, Identifier> skillInheritance) {
        super(base.getName(null), base.getDescription(null), base.getOnAddedActions(), base.getRealmStatGrowth(),
                base.getStatsPerRealm(), base.getCultivationPaths(), base.getMaxRealm(), base.getMaxMinorRealm(),
                base.itemTooltip(), base.requirements());
        this.evolvesFrom = evolvesFrom;
        this.skillInheritance = Map.copyOf(skillInheritance);
    }

    public Identifier evolvesFrom() {
        return evolvesFrom;
    }

    public Map<Identifier, Identifier> skillInheritance() {
        return skillInheritance;
    }

    public static Optional<Set<Identifier>> ancestors(Identifier techniqueId, RegistryAccess access) {
        Set<Identifier> visited = new LinkedHashSet<>();
        Identifier current = techniqueId;
        while (true) {
            if (!visited.add(current)) return Optional.empty();
            Technique<?> technique = CoreRegistries.safeAccess(CoreRegistries.TECHNIQUE_REGISTRY, current, access);
            if (technique == null) return Optional.empty();
            if (!(technique instanceof EvolutionTechnique evolution)) {
                visited.remove(techniqueId);
                return Optional.of(Set.copyOf(visited));
            }
            current = evolution.evolvesFrom();
        }
    }

    @Override
    public TechniqueType getType() {
        return AscensionTechniqueTypes.EVOLUTION_TECHNIQUE_TYPE.get();
    }
}

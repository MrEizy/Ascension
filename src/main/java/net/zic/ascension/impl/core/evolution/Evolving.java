package net.zic.ascension.impl.core.evolution;

import java.util.List;

/**
 * Implemented by evolution_bloodline and evolution_physique definitions.
 */
public interface Evolving {
    List<EvolutionRequirements> evolutions();
}
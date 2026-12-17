package net.zic.ascension.impl.datapack.technique;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.core.technique.Technique;
import net.zic.ascension.api.ascension.datapack.technique.TechniqueType;
import net.zic.ascension.impl.core.technique.EvolutionTechnique;

import java.util.Map;

public final class EvolutionTechniqueType extends TechniqueType {
    @Override
    public MapCodec<? extends Technique<?>> codec() {
        return RecordCodecBuilder.<EvolutionTechnique>mapCodec(instance -> instance.group(
                SimpleTechniqueCodecs.simple().forGetter((EvolutionTechnique technique) -> technique),
                Identifier.CODEC.fieldOf("evolves_from").forGetter(EvolutionTechnique::evolvesFrom),
                Codec.unboundedMap(Identifier.CODEC, Identifier.CODEC).optionalFieldOf("skill_inheritance", Map.of())
                        .forGetter(EvolutionTechnique::skillInheritance)
        ).apply(instance, EvolutionTechnique::new));
    }
}

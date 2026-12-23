package net.zic.ascension.impl.datapack.technique;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.zic.ascension.api.ascension.core.technique.Technique;
import net.zic.ascension.api.ascension.datapack.technique.TechniqueType;
import net.zic.ascension.impl.core.technique.RealmRefinementTechnique;

public class RealmRefinementTechniqueType extends TechniqueType {
    @Override
    public MapCodec<? extends Technique<?>> codec() {
        return RecordCodecBuilder.<RealmRefinementTechnique>mapCodec(instance -> instance.group(
                SimpleTechniqueCodecs.simple().forGetter(technique -> technique),
                Codec.intRange(0, 1000).fieldOf("refinement_realm").forGetter(RealmRefinementTechnique::refinementRealm),
                Codec.intRange(0, 1000).fieldOf("refinement_minor_limit").forGetter(RealmRefinementTechnique::refinementMinorLimit)
        ).apply(instance, RealmRefinementTechnique::new));
    }
}

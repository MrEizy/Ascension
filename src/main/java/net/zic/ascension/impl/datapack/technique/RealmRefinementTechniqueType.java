package net.zic.ascension.impl.datapack.technique;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.List;
import java.util.HashSet;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.zic.ascension.api.ascension.core.technique.Technique;
import net.zic.ascension.api.ascension.datapack.technique.TechniqueType;
import net.zic.ascension.impl.core.technique.RealmRefinementTechnique;

public class RealmRefinementTechniqueType extends TechniqueType {
    private static final Codec<List<RealmRefinementTechnique.Refinement>> REFINEMENTS =
            RealmRefinementTechnique.Refinement.CODEC.listOf().validate(entries -> {
                if (entries.isEmpty()) return DataResult.error(() -> "At least one refinement is required");
                HashSet<Integer> realms = new HashSet<>();
                for (var entry : entries) {
                    if (!realms.add(entry.realm())) return DataResult.error(() -> "Duplicate refinement realm: " + entry.realm());
                }
                return DataResult.success(entries);
            });

    @Override
    public MapCodec<? extends Technique<?>> codec() {
        return RecordCodecBuilder.<RealmRefinementTechnique>mapCodec(instance -> instance.group(
                SimpleTechniqueCodecs.simple().forGetter(technique -> technique),
                REFINEMENTS.fieldOf("refinements").forGetter(RealmRefinementTechnique::refinements)
        ).apply(instance, RealmRefinementTechnique::new));
    }
}

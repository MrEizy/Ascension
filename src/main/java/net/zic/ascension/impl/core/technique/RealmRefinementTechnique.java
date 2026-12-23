package net.zic.ascension.impl.core.technique;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.core.path.Path;
import net.zic.ascension.api.ascension.core.path.realm.Realm;
import org.jspecify.annotations.Nullable;

import java.util.List;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.ascension.core.technique.TechniqueInstance;
import net.zic.ascension.api.ascension.datapack.path.realm.PathRealmChangeEvent;
import net.zic.ascension.api.ascension.datapack.technique.TechniqueType;
import net.zic.ascension.api.ascension.event.path.PathAddedEvent;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.api.rpg_engine.source.OriginSourceEvent;
import net.zic.ascension.impl.core.path.simple.SimplePath;
import net.zic.ascension.impl.core.path.simple.SimplePathData;
import net.zic.ascension.impl.datapack.technique.AscensionTechniqueTypes;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public class RealmRefinementTechnique extends SimpleTechnique {
    public record Refinement(int realm, int minorLimit) {
        public static final Codec<Refinement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(0, 1000).fieldOf("realm").forGetter(Refinement::realm),
                Codec.intRange(0, 1000).fieldOf("minor_limit").forGetter(Refinement::minorLimit)
        ).apply(instance, Refinement::new));
    }

    private final List<Refinement> refinements;

    public RealmRefinementTechnique(SimpleTechnique base, List<Refinement> refinements) {
        super(base.getName(null), base.getDescription(null), base.getOnAddedActions(), base.getRealmStatGrowth(),
                base.getStatsPerRealm(), base.getCultivationPaths(), base.getMaxRealm(), base.getMaxMinorRealm(),
                base.itemTooltip(), base.requirements());
        this.refinements = List.copyOf(refinements);
    }

    public List<Refinement> refinements() { return refinements; }

    @Override
    protected @Nullable Realm getCultivationLimit(Identifier pathId, Path<?> path) {
        Realm limit = super.getCultivationLimit(pathId, path);
        if (limit == null || !(path instanceof SimplePath)) return limit;
        for (Refinement refinement : refinements) {
            if (refinement.realm() == limit.majorRealm()) {
                return Realm.of(limit.majorRealm(), Math.max(limit.minorRealm(), refinement.minorLimit()));
            }
        }
        return limit;
    }

    @Override
    public TechniqueType getType() { return AscensionTechniqueTypes.REALM_REFINEMENT_TECHNIQUE_TYPE.get(); }

    @Override
    public void onAdded(OriginSource source, TechniqueInstance<Data> instance) {
        super.onAdded(source, instance);
        for (Identifier path : getCultivationPaths()) apply(source, path);
    }

    private void apply(OriginSource source, Identifier path) {
        if (!getCultivationPaths().contains(path)) return;
        PathInstance<?> instance = AscensionOriginSourceHelper.getPathInstance(source, path);
        if (instance == null) return;
        PathInstance<SimplePathData> simple = instance.as(SimplePath.class);
        if (simple == null) return;
        for (Refinement refinement : refinements) {
            if (instance.getCurrentMajorRealm() == refinement.realm()) {
                ((SimplePath) simple.getPath()).extendRefinement(simple, refinement.realm(), refinement.minorLimit());
            }
        }
    }

    private static void refresh(OriginSource source, Identifier path) {
        for (TechniqueInstance<?> instance : AscensionOriginSourceHelper.getTechniqueInstances(source))
            if (instance.getTechnique() instanceof RealmRefinementTechnique technique) technique.apply(source, path);
    }

    @SubscribeEvent
    public static void onSourceFinishedLoading(OriginSourceEvent.OriginSourceFinishedLoadingEvent event) {
        for (TechniqueInstance<?> instance : AscensionOriginSourceHelper.getTechniqueInstances(event.getSource()))
            if (instance.getTechnique() instanceof RealmRefinementTechnique technique)
                for (Identifier path : technique.getCultivationPaths()) technique.apply(event.getSource(), path);
    }

    @SubscribeEvent
    public static void onRealmUp(PathRealmChangeEvent.PathRealmUpEvent event) { refresh(event.getSource(), event.getPathId()); }

    @SubscribeEvent
    public static void onRealmDown(PathRealmChangeEvent.PathRealmDownEvent event) { refresh(event.getSource(), event.getPathId()); }

    @SubscribeEvent
    public static void onPathAdded(PathAddedEvent.Post event) { refresh(event.getSource(), event.getPathIdentifier()); }
}

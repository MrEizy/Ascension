package net.zic.ascension.impl.core.technique;

import net.minecraft.resources.Identifier;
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
    private final int refinementRealm;
    private final int refinementMinorLimit;

    public RealmRefinementTechnique(SimpleTechnique base, int refinementRealm, int refinementMinorLimit) {
        super(base.getName(null), base.getDescription(null), base.getOnAddedActions(), base.getRealmStatGrowth(),
                base.getStatsPerRealm(), base.getCultivationPaths(), base.getMaxRealm(), base.getMaxMinorRealm(),
                base.itemTooltip(), base.requirements());
        this.refinementRealm = refinementRealm;
        this.refinementMinorLimit = refinementMinorLimit;
    }

    public int refinementRealm() { return refinementRealm; }
    public int refinementMinorLimit() { return refinementMinorLimit; }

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
        if (instance == null || instance.getCurrentMajorRealm() != refinementRealm) return;
        PathInstance<SimplePathData> simple = instance.as(SimplePath.class);
        if (simple != null) ((SimplePath) simple.getPath()).extendRefinement(simple, refinementRealm, refinementMinorLimit);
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

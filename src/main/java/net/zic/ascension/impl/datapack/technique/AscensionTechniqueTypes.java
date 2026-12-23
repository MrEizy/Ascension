package net.zic.ascension.impl.datapack.technique;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.datapack.TypeRegistries;
import net.zic.ascension.api.ascension.datapack.technique.TechniqueType;

public class AscensionTechniqueTypes {
    public static final DeferredRegister<TechniqueType> TECHNIQUE_TYPES =
            DeferredRegister.create(TypeRegistries.TECHNIQUE_TYPE_REGISTRY, AscensionCraft.MOD_ID);
    public static final DeferredHolder<TechniqueType,TechniqueType> SIMPLE_TECHNIQUE_TYPE = TECHNIQUE_TYPES.register(
            "simple_technique",
            SimpleTechniqueType::new
    );
    public static final DeferredHolder<TechniqueType,TechniqueType> LOST_TECHNIQUE_TYPE = TECHNIQUE_TYPES.register(
            "lost_technique",
            LostTechniqueType::new
    );


    public static final DeferredHolder<TechniqueType,TechniqueType> CONNECTED_TECHNIQUE_TYPE = TECHNIQUE_TYPES.register(
            "connected_technique",
            ConnectedTechniqueType::new
    );

    public static final DeferredHolder<TechniqueType, TechniqueType> ALCHEMY_TECHNIQUE_TYPE = TECHNIQUE_TYPES.register(
            "alchemy_technique",
            AlchemyTechniqueType::new
    );

    public static final DeferredHolder<TechniqueType, TechniqueType> EVOLUTION_TECHNIQUE_TYPE = TECHNIQUE_TYPES.register(
            "evolution_technique",
            EvolutionTechniqueType::new
    );

    public static final DeferredHolder<TechniqueType, TechniqueType> REALM_REFINEMENT_TECHNIQUE_TYPE = TECHNIQUE_TYPES.register(
            "realm_refinement_technique", RealmRefinementTechniqueType::new);

    public static void register(IEventBus eventBus){

        TECHNIQUE_TYPES.register(eventBus);
    }
}

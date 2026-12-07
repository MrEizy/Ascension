package net.zic.ascension.api.ascension.core.path;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.path.interaction.PathInteraction;
import net.zic.ascension.api.ascension.core.path.interaction.PathInteractionHelper;
import net.zic.ascension.api.ascension.core.path.interaction.PathInteractionType;
import net.zic.ascension.api.ascension.core.path.realm.CompositeRealmDefinition;
import net.zic.ascension.api.ascension.core.path.realm.Realm;
import net.zic.ascension.api.ascension.core.path.realm.TribulationMode;
import net.zic.ascension.api.ascension.core.tribulation.Tribulation;
import net.zic.ascension.api.ascension.core.tribulation.TribulationInstance;
import net.zic.ascension.api.ascension.datapack.path.PathType;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SerializerHandler;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SyncHandler;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.function.Consumer;

/**
 * A path as defined in the path registry.
 * Holds the realm definitions and the progression logic, per-origin state belongs in {@link PathData}.
 * Paths held by an origin are always accessed through a {@link PathInstance}, which pairs the path with its typed data.
 * @param <D> the data this path creates and runs on
 */
public interface Path<D extends PathData> {

    PathType getType();

    //data is null when the path is displayed without an owner
    Component getName(@Nullable D data);
    Component getDescription(@Nullable D data);

    default Identifier getId(RegistryAccess access){
        return CoreRegistries.PATH_REGISTRY.get(access).getKey(this);
    }
    //──Realms────────────────────────────────────────────────────────
    int getMaxMajorRealm();
    int getMaxMinorRealm(int majorRealm);

    Component getMajorRealmName(int majorRealm);
    Component getMinorRealmName(int majorRealm,int minorRealm);
    Component getRealmName(int majorRealm,int minorRealm);

    CompositeRealmDefinition getRealmDefinition(int majorRealm);

    double getMaxProgress(int majorRealm,int minorRealm);



    //id of the tribulation in the tribulation registry, null if there is none
    @Nullable Identifier getTribulationId(int majorRealm, int minorRealm);
    @Nullable Tribulation<?> getTribulation(int majorRealm, int minorRealm, RegistryAccess access);
    boolean hasTribulation(int majorRealm, int minorRealm);
    //how the realm's tribulation is started, AUTO if the realm has no tribulation
    TribulationMode getTribulationMode(int majorRealm, int minorRealm);

    /**
     * if an external source can trigger the current realm's tribulation right now.
     * true only if the current realm's tribulation is the given one, it is MANUAL, the realm is ready to break through
     * and no tribulation is running
     * @param tribulation the tribulation the caller expects to trigger
     */
    boolean canTriggerTribulation(D data, Identifier tribulation);

    /**
     * triggers the current realm's MANUAL tribulation, see {@link #canTriggerTribulation}
     * @param tribulation the tribulation the caller expects to trigger, used to validate the realm still has it
     * @param target the entity the tribulation targets
     * @param beforeStart runs before the tribulation starts, used to modify its data
     * @return the started tribulation, or null if it could not be triggered
     */
    @Nullable TribulationInstance<?> triggerTribulation(OriginSource source, PathInstance<D> instance, Identifier tribulation, LivingEntity target,
                                                         @Nullable Consumer<TribulationInstance<?>> beforeStart);

    //the running breakthrough tribulation of this path, null if there is none
    @Nullable TribulationInstance<?> getActiveTribulation(D data);

    //──Path Interactions────────────────────────────────────────────────────────

    // methods marked with source treat this path as source, and opposite for those marked with target
    // interactions are read from the path interactions data map, see PathInteractionHelper

    default boolean hasSourceInteraction(Identifier target,RegistryAccess access){
        return PathInteractionHelper.hasInteraction(access,getId(access),target);
    }
    default boolean hasSourceInteraction(Identifier target,PathInteractionType type,RegistryAccess access){
        return PathInteractionHelper.hasInteraction(access,getId(access),target,type);
    }
    default boolean hasTargetInteraction(Identifier source,RegistryAccess access){
        return PathInteractionHelper.hasInteraction(access,source,getId(access));
    }
    default boolean hasTargetInteraction(Identifier source,PathInteractionType type,RegistryAccess access){
        return PathInteractionHelper.hasInteraction(access,source,getId(access),type);
    }

    default @Nullable PathInteraction getSourceInteraction(Identifier target,RegistryAccess access){
        return PathInteractionHelper.getInteraction(access,getId(access),target);
    }
    default @Nullable PathInteraction getTargetInteraction(Identifier source,RegistryAccess access){
        return PathInteractionHelper.getInteraction(access,source,getId(access));
    }

    default Collection<PathInteraction> getAllSourceInteractions(RegistryAccess access){
        return PathInteractionHelper.getInteractionsFrom(access,getId(access));
    }
    default Collection<PathInteraction> getAllTargetInteractions(RegistryAccess access){
        return PathInteractionHelper.getInteractions(access,getId(access));
    }

    //──Progression────────────────────────────────────────────────────────

    /**
     * progresses the path by amount
     * @param source the origin source this path is attached too
     * @param instance the instance being progressed
     * @param amount the amount we are progressing by
     * @param entitySource the entity that caused the path to progress
     */
    void progress(OriginSource source, PathInstance<D> instance, double amount, LivingEntity entitySource);

    double getMaxProgress(D data);

    //while they may be "opposite" that is only in our implementation, and there could be scenarios
    //where progress is blocked but they cannot progress
    boolean canProgress(D data);
    boolean canBreakthrough(D data);

    /**
     * Breaks through a full bar on purpose (the Breakthrough mode of a cultivation manual). Players never break through
     * from progress alone, see SimplePath.breaksThroughAutomatically.
     * @param source the origin source this path is attached too
     * @param instance the instance breaking through
     * @param entity the entity breaking through, the target of any tribulation
     * @return true if the realm changed or a breakthrough tribulation started
     */
    default boolean breakthrough(OriginSource source, PathInstance<D> instance, LivingEntity entity) {
        return false;
    }

    int getMaxMinorRealm(D data, int majorRealm);
    Realm getPreviousRealm(D data);
    Realm getNextRealm(D data);

    //moves the instance to newRealm, running the realm logic of every realm it passes through
    void changeRealm(OriginSource source, PathInstance<D> instance, Realm newRealm);

    //──Data Simulation────────────────────────────────────────────────────────
    //caches the current state then simulates applying it
    void simulateProgression(OriginSource source, PathInstance<D> instance);

    //removes it from a specific source while maintaining data
    void removeFromSource(OriginSource source, PathInstance<D> instance);

    //──Data────────────────────────────────────────────────────────

    //creates fresh data, also used as the target when decoding
    D newData(RegistryAccess access);

    //saves and loads the data, read is expected to return new data
    SerializerHandler<D> serializerHandler();

    /**
     * syncs the data to clients. decode writes into existing data, so always call {@link #newData} first and decode into that.
     * <p>
     * Do not use {@link SyncHandler.StreamCodecSyncHandler}, its decode does nothing.
     */
    SyncHandler<D> syncHandler();
}

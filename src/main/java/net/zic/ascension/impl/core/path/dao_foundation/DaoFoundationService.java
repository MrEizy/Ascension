package net.zic.ascension.impl.core.path.dao_foundation;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalImpurities;
import net.zic.ascension.api.ascension.core.path.Path;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.progression.ProgressDirection;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.ascension.datapack.path.realm.PathRealmChangeEvent;
import net.zic.ascension.api.ascension.event.path.PathAddedEvent;
import net.zic.ascension.api.ascension.event.path.PathMajorRealmLostEvent;
import net.zic.ascension.api.ascension.event.path.PathRemovedEvent;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.impl.core.path.realms.DaoFoundationRequirement;
import net.zic.ascension.impl.core.path.realms.MinorRealmDefinition;
import net.zic.ascension.impl.core.path.simple.SimplePath;
import net.zic.ascension.impl.core.path.simple.SimplePathData;
import net.zic.ascension.impl.core.progression.GiveScaledRealmStatsUsingDaoFoundationAction;
import net.zic.ascension.util.CultivationUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Owns the link between a path and its foundation (a DaoFoundationPath naming it in {@code parent}): finding a path's
 * foundation, granting it, keeping its major realms in step with the parent, re-applying the parent's foundation scaled
 * stats when a tier changes, and the Peerless requirements. Only players get foundations: during play one is granted when
 * the origin is attached to a ServerPlayer, while an origin loads (before it attaches) only a saved foundation is granted
 * back, and players who had a path before foundations existed get theirs once on login.
 */
@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class DaoFoundationService {

    private DaoFoundationService() {
    }

    //──Lookups────────────────────────────────────────────────────────

    /**
     * The foundation the origin holds for a parent path, or null. Looks through the origin's own few paths.
     */
    public static @Nullable PathInstance<SimplePathData> daoFoundationOf(OriginSource source, Identifier parentId) {
        for (PathInstance<?> instance : AscensionOriginSourceHelper.getPathInstances(source)) {
            if (instance.getPath() instanceof DaoFoundationPath foundation && foundation.parent().equals(parentId)) {
                return instance.as(DaoFoundationPath.class);
            }
        }
        return null;
    }

    /**
     * The id of the foundation path defined for a parent path, or null if no datapack defines one. Only used when paths are
     * added, so the registry scan is rare.
     */
    public static @Nullable Identifier daoFoundationPathFor(Identifier parentId, RegistryAccess access) {
        Registry<Path<?>> registry = CoreRegistries.PATH_REGISTRY.get(access);
        for (Identifier id : registry.keySet()) {
            if (registry.getValue(id) instanceof DaoFoundationPath foundation && foundation.parent().equals(parentId)) {
                return id;
            }
        }
        return null;
    }

    public static boolean isDaoFoundation(@Nullable PathInstance<?> instance) {
        return instance != null && instance.getPath() instanceof DaoFoundationPath;
    }

    /**
     * The stat scale of the foundation tier held in one of the parent's major realms, 0 without a foundation.
     */
    public static double scale(@Nullable PathInstance<SimplePathData> foundation, int majorRealm) {
        if (foundation == null || !(foundation.getPath() instanceof DaoFoundationPath path)) {
            return 0.0D;
        }
        return path.statScale(foundation.getData(), majorRealm);
    }

    /**
     * The authority stages of the Dao Foundation tier held in one of the parent's major realms, 0 without a Dao Foundation.
     */
    public static double authority(@Nullable PathInstance<SimplePathData> foundation, int majorRealm) {
        if (foundation == null || !(foundation.getPath() instanceof DaoFoundationPath path)) {
            return 0.0D;
        }
        return path.authority(foundation.getData(), majorRealm);
    }

    /**
     * Why breaking through into {@code tier} is blocked (a lang key), or null if its requirements pass.
     */
    public static @Nullable String blockedReason(OriginSource source, Identifier parentId, MinorRealmDefinition tier, @Nullable LivingEntity entity) {
        if (tier.requires().isEmpty()) {
            return null;
        }
        DaoFoundationRequirement requires = tier.requires().get();
        if (requires.parentMinorRealmBelow().isPresent()) {
            PathInstance<?> parent = AscensionOriginSourceHelper.getPathInstance(source, parentId);
            if (parent == null || parent.getCurrentMinorRealm() >= requires.parentMinorRealmBelow().get()) {
                return "ascension.dao_foundation.blocked.realm";
            }
        }
        if (requires.maxImpurities().isPresent()
                && (entity == null || MedicinalImpurities.get(entity) > requires.maxImpurities().get())) {
            return "ascension.dao_foundation.blocked.impurities";
        }
        return null;
    }

    //──Keeping in step────────────────────────────────────────────────────────

    /**
     * Adds a Weak major realm to the foundation for every parent major realm it doesn't have yet.
     */
    public static void keepInStep(OriginSource source, PathInstance<SimplePathData> foundation) {
        if (!(foundation.getPath() instanceof DaoFoundationPath path)) {
            return;
        }
        PathInstance<?> parent = AscensionOriginSourceHelper.getPathInstance(source, path.parent());
        if (parent != null && path.addMissingRealms(foundation.getData(), parent.getCurrentMajorRealm(), 0)) {
            AscensionOriginSourceHelper.markPathDirty(source, foundation.getPathId());
        }
    }

    /**
     * Re-applies the parent's foundation scaled stats after a tier changed. Only those actions run, so skill grants and the
     * like never repeat.
     */
    public static void refreshParentStats(OriginSource source, PathInstance<?> foundation) {
        if (!(foundation.getPath() instanceof DaoFoundationPath path)) {
            return;
        }
        PathInstance<?> parent = AscensionOriginSourceHelper.getPathInstance(source, path.parent());
        if (parent == null || !(parent.getPath() instanceof SimplePath parentPath) || parent.getCurrentMajorRealm() < 0) {
            return;
        }
        parentPath.getProgressActionHolder().runMatching(
                action -> action instanceof GiveScaledRealmStatsUsingDaoFoundationAction,
                source, path.parent(), parent, ProgressDirection.UP, parent.getCurrentRealm().asSalt());
    }

    private static boolean attachedToPlayer(OriginSource source) {
        for (LivingEntity entity : source.getAttachedEntities()) {
            if (entity instanceof ServerPlayer) {
                return true;
            }
        }
        return false;
    }

    //──Events────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onPathAdded(PathAddedEvent.Post event) {
        OriginSource source = event.getSource();
        PathInstance<?> added = event.getPathInstance();
        if (isDaoFoundation(added)) {
            //its tiers are readable now, so the parent's stats can use them
            refreshParentStats(source, added);
            return;
        }
        Identifier parentId = event.getPathIdentifier();
        Identifier foundationId = daoFoundationPathFor(parentId, source.getRegistryAccess());
        if (foundationId == null || AscensionOriginSourceHelper.hasPath(source, foundationId)) {
            return;
        }
        //a saved foundation comes back while loading; a new one only for players, never mobs
        boolean saved = AscensionOriginSourceHelper.hasCachedPath(source, foundationId);
        if (!saved && !attachedToPlayer(source)) {
            return;
        }
        AscensionOriginSourceHelper.addPath(source, foundationId, parentId);
        PathInstance<SimplePathData> foundation = daoFoundationOf(source, parentId);
        if (foundation != null && !saved) {
            keepInStep(source, foundation);
            refreshParentStats(source, foundation);
        }
    }

    @SubscribeEvent
    public static void onPathRemoved(PathRemovedEvent.Post event) {
        if (isDaoFoundation(event.getPathInstance())) {
            return;
        }
        OriginSource source = event.getSource();
        PathInstance<SimplePathData> foundation = daoFoundationOf(source, event.getPathIdentifier());
        if (foundation != null) {
            AscensionOriginSourceHelper.removePath(source, foundation.getPathId(), event.getPathIdentifier());
        }
    }

    @SubscribeEvent
    public static void onRealmUp(PathRealmChangeEvent.PathRealmUpEvent event) {
        if (isDaoFoundation(event.getPathInstance()) || event.getRealm().majorRealm() == event.getOldRealm().majorRealm()) {
            return;
        }
        PathInstance<SimplePathData> foundation = daoFoundationOf(event.getSource(), event.getPathId());
        if (foundation != null) {
            keepInStep(event.getSource(), foundation);
        }
    }

    @SubscribeEvent
    public static void onMajorRealmLost(PathMajorRealmLostEvent event) {
        OriginSource source = event.getSource();
        PathInstance<SimplePathData> foundation = daoFoundationOf(source, event.getPathIdentifier());
        if (foundation == null || !(foundation.getPath() instanceof DaoFoundationPath path)) {
            return;
        }
        if (path.dropRealmsAbove(foundation.getData(), event.getPathInstance().getCurrentMajorRealm())) {
            refreshParentStats(source, foundation);
            AscensionOriginSourceHelper.markPathDirty(source, foundation.getPathId());
        }
    }

    /**
     * Retries a full foundation tier whose next tier was blocked (a Peerless needing fewer impurities). Progress sources skip
     * a full bar, so without this the tier would stay stuck after the player met the requirement. Only while Foundation mode
     * is on, so the blocked reason only shows to someone building a foundation.
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || player.tickCount % DaoFoundationPath.BLOCKED_MESSAGE_INTERVAL != 0
                || !CultivationUtil.isCultivationSuppressed(player)) {
            return;
        }
        OriginSource source = AscensionOriginSourceHelper.getEntitySource(player);
        if (source == null) {
            return;
        }
        for (PathInstance<?> instance : AscensionOriginSourceHelper.getPathInstances(source)) {
            if (instance.getPath() instanceof DaoFoundationPath foundation
                    && foundation.canBreakthrough(instance.as(DaoFoundationPath.class).getData())
                    && foundation.breakthrough(source, instance.as(DaoFoundationPath.class), player)) {
                AscensionOriginSourceHelper.markPathDirty(source, instance.getPathId());
                //one tier per check
                return;
            }
        }
    }

    /**
     * Players who had a path before foundations existed get its foundation once, at the path's {@code migration_tier}
     * (Normal) for every major realm they hold, and their suppression switched off so their qi doesn't silently go
     * elsewhere. Runs after the origin has loaded and attached (EntityHandler).
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        OriginSource source = AscensionOriginSourceHelper.getEntitySource(player);
        if (source == null) {
            return;
        }
        boolean migrated = false;
        List<PathInstance<?>> paths = new ArrayList<>(AscensionOriginSourceHelper.getPathInstances(source));
        for (int i = 0; i < paths.size(); i++) {
            PathInstance<?> parent = paths.get(i);
            if (isDaoFoundation(parent) || parent.getCurrentMajorRealm() < 0) {
                continue;
            }
            Identifier foundationId = daoFoundationPathFor(parent.getPathId(), source.getRegistryAccess());
            if (foundationId == null || AscensionOriginSourceHelper.hasPath(source, foundationId)) {
                continue;
            }
            AscensionOriginSourceHelper.addPath(source, foundationId, parent.getPathId());
            PathInstance<SimplePathData> foundation = daoFoundationOf(source, parent.getPathId());
            if (foundation == null || !(foundation.getPath() instanceof DaoFoundationPath path)) {
                continue;
            }
            path.setAllRealms(foundation.getData(), parent.getCurrentMajorRealm(), path.migrationTier());
            refreshParentStats(source, foundation);
            AscensionOriginSourceHelper.markPathDirty(source, foundationId);
            migrated = true;
        }
        if (migrated) {
            CultivationUtil.setCultivationSuppressed(player, false);
        }
    }
}

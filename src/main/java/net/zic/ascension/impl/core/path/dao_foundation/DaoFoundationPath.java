package net.zic.ascension.impl.core.path.dao_foundation;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.path.realm.Realm;
import net.zic.ascension.api.ascension.core.progression.ProgressActionHolder;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.ascension.datapack.path.PathType;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.impl.core.path.realms.MajorRealm;
import net.zic.ascension.impl.core.path.realms.MajorRealmDefinition;
import net.zic.ascension.impl.core.path.realms.MinorRealmDefinition;
import net.zic.ascension.impl.core.path.simple.SimplePath;
import net.zic.ascension.impl.core.path.simple.SimplePathData;
import net.zic.ascension.impl.datapack.path.AscensionPathTypes;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A foundation ({@code ascension:dao_foundation_path}): the foundation built under each major realm of its parent path
 * ({@code parent}). It holds one major realm per parent major realm, and each one's minor realm is the tier reached
 * there (Weak, Flawed, Normal, Strong, Peerless in the shipped files). A tier's {@code stat_scale} scales what that parent
 * major realm gave, through the parent's {@code give_scaled_realm_stats_using_dao_foundation} actions.
 * <p>
 * Only the parent's current major realm can be built. Progress arrives through CultivationUtil while cultivation is
 * suppressed (the Foundation mode). A full bar breaks through to the next tier on its own, once the next tier's
 * {@code requires} pass. The path never runs realm actions, and simulating or removing it never touches its tiers, so
 * reloads keep every tier. DaoFoundationService keeps its major realms in step with the parent.
 */
public class DaoFoundationPath extends SimplePath {
    //it mirrors the parent's major realms, which a path can't look up without an origin
    private static final int MAX_MAJOR_REALMS = 1000;
    //how often a blocked Peerless repeats its reason while progress keeps arriving
    private static final int BLOCKED_MESSAGE_INTERVAL = 40;

    private final Identifier parent;
    private final int migrationTier;
    private final List<MajorRealmDefinition> tierLadders;

    public DaoFoundationPath(Component name, Component description, Identifier parent, int migrationTier,
                             List<MajorRealmDefinition> tierLadders) {
        super(name, description, tierLadders, ProgressActionHolder.from(List.of()));
        this.parent = parent;
        this.migrationTier = migrationTier;
        this.tierLadders = List.copyOf(tierLadders);
    }

    public Identifier parent() {
        return parent;
    }

    public int migrationTier() {
        return migrationTier;
    }

    @Override
    public PathType getType() {
        return AscensionPathTypes.DAO_FOUNDATION_PATH_TYPE.get();
    }

    //──Realms────────────────────────────────────────────────────────

    @Override
    public int getMaxMajorRealm() {
        return MAX_MAJOR_REALMS;
    }

    //fewer ladders than parent major realms reuses the last one, so one ladder can serve every realm
    @Override
    public MajorRealmDefinition getRealmDefinition(int majorRealm) {
        if (tierLadders.isEmpty()) {
            return null;
        }
        return tierLadders.get(Math.clamp(majorRealm, 0, tierLadders.size() - 1));
    }

    /**
     * The stat scale of the tier held in a parent major realm, or of the first tier (Weak) if none is held there yet.
     */
    public double statScale(SimplePathData data, int majorRealm) {
        MajorRealmDefinition ladder = getRealmDefinition(majorRealm);
        if (ladder == null || majorRealm < 0) {
            return 0.0D;
        }
        List<MajorRealm> held = heldRealms(data);
        int tier = majorRealm < held.size() ? held.get(majorRealm).getCurrentRealm() : 0;
        MinorRealmDefinition definition = ladder.realmDefinition(Math.clamp(tier, 0, ladder.getMaxRealm()));
        return definition == null ? 0.0D : definition.statScale();
    }

    /**
     * The authority stages of the tier held in a parent major realm, or of the first tier (Weak) if none is held there yet.
     * CultivationAuthority reads it for the parent's current major realm only.
     */
    public double authority(SimplePathData data, int majorRealm) {
        MajorRealmDefinition ladder = getRealmDefinition(majorRealm);
        if (ladder == null || majorRealm < 0) {
            return 0.0D;
        }
        List<MajorRealm> held = heldRealms(data);
        int tier = majorRealm < held.size() ? held.get(majorRealm).getCurrentRealm() : 0;
        MinorRealmDefinition definition = ladder.realmDefinition(Math.clamp(tier, 0, ladder.getMaxRealm()));
        return definition == null ? 0.0D : definition.authority();
    }

    /**
     * Adds major realms at the given tier until one is held for every parent major realm up to {@code parentMajorRealm}.
     * Never removes any, so a parent simulating its way down and back up leaves the tiers alone.
     */
    public boolean addMissingRealms(SimplePathData data, int parentMajorRealm, int tier) {
        List<MajorRealm> held = heldRealms(data);
        boolean changed = false;
        while (held.size() <= parentMajorRealm) {
            MajorRealm realm = MajorRealm.of(getRealmDefinition(held.size()));
            realm.setCurrentRealm(Math.clamp(tier, 0, realm.definition().getMaxRealm()));
            held.add(realm);
            changed = true;
        }
        if (changed) {
            setProgress(data, 0.0D);
        }
        return changed;
    }

    /**
     * Sets every held major realm (and any missing up to {@code parentMajorRealm}) to one tier. Used once, for players
     * who had the parent path before foundations existed.
     */
    public void setAllRealms(SimplePathData data, int parentMajorRealm, int tier) {
        List<MajorRealm> held = heldRealms(data);
        held.clear();
        addMissingRealms(data, Math.max(0, parentMajorRealm), tier);
    }

    /**
     * Drops the foundations of the major realms the parent genuinely lost. Climbing back up starts them again at Weak.
     */
    public boolean dropRealmsAbove(SimplePathData data, int parentMajorRealm) {
        List<MajorRealm> held = heldRealms(data);
        int keep = Math.max(1, parentMajorRealm + 1);
        if (held.size() <= keep) {
            return false;
        }
        while (held.size() > keep) {
            held.removeLast();
        }
        setProgress(data, 0.0D);
        return true;
    }

    //──Progression────────────────────────────────────────────────────────

    @Override
    public boolean canProgress(SimplePathData data) {
        return !atTopTier(data) && !isBreakingThrough(data) && data.getProgress() < getMaxProgress(data);
    }

    @Override
    public boolean canBreakthrough(SimplePathData data) {
        return !atTopTier(data) && !isBreakingThrough(data) && data.getProgress() >= getMaxProgress(data);
    }

    @Override
    public void progress(OriginSource source, PathInstance<SimplePathData> instance, double amount, LivingEntity entitySource) {
        DaoFoundationService.keepInStep(source, instance);
        SimplePathData data = instance.getData();
        if (atTopTier(data)) {
            return;
        }
        setProgress(data, Math.min(data.getProgress() + amount, getMaxProgress(data)));
        if (canBreakthrough(data)) {
            breakthrough(source, instance, entitySource);
        }
    }

    //tiers break through on their own, once the next tier's requirements pass
    @Override
    protected boolean breaksThroughAutomatically(@Nullable LivingEntity entitySource) {
        return true;
    }

    @Override
    public boolean breakthrough(OriginSource source, PathInstance<SimplePathData> instance, LivingEntity entity) {
        SimplePathData data = instance.getData();
        if (!canBreakthrough(data)) {
            return false;
        }
        MajorRealmDefinition ladder = getRealmDefinition(data.getCurrentMajorRealm());
        MinorRealmDefinition next = ladder == null ? null : ladder.realmDefinition(data.getCurrentMinorRealm() + 1);
        String blocked = next == null ? null : DaoFoundationService.blockedReason(source, parent, next, entity);
        if (blocked != null) {
            if (entity instanceof ServerPlayer player && player.tickCount % BLOCKED_MESSAGE_INTERVAL == 0) {
                player.sendOverlayMessage(Component.translatable(blocked));
            }
            return false;
        }
        return super.breakthrough(source, instance, entity);
    }

    /**
     * Moves the tier inside the current major realm only (a breakthrough, a tribulation, or {@code /cultivation} on the
     * foundation path). The major realms follow the parent through DaoFoundationService, never through here.
     */
    @Override
    public void changeRealm(OriginSource source, PathInstance<SimplePathData> instance, Realm newRealm) {
        SimplePathData data = instance.getData();
        List<MajorRealm> held = heldRealms(data);
        if (held.isEmpty() || newRealm.majorRealm() != held.size() - 1) {
            return;
        }
        MajorRealm current = held.getLast();
        int tier = Math.clamp(newRealm.minorRealm(), 0, current.definition().getMaxRealm());
        if (current.getCurrentRealm() == tier) {
            return;
        }
        current.setCurrentRealm(tier);
        setProgress(data, 0.0D);
        DaoFoundationService.refreshParentStats(source, instance);
        AscensionOriginSourceHelper.markPathDirty(source, instance.getPathId());
    }

    //a foundation applies nothing itself (the parent's actions read its tiers), so there is nothing to simulate or undo
    @Override
    public void simulateProgression(OriginSource source, PathInstance<SimplePathData> instance) {
    }

    @Override
    public void removeFromSource(OriginSource source, PathInstance<SimplePathData> instance) {
    }

    private boolean atTopTier(SimplePathData data) {
        MajorRealmDefinition ladder = getRealmDefinition(data.getCurrentMajorRealm());
        return ladder == null || data.getCurrentMinorRealm() >= ladder.getMaxRealm();
    }
}

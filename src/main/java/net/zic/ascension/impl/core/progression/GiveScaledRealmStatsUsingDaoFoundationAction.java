package net.zic.ascension.impl.core.progression;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.progression.*;
import net.zic.ascension.api.ascension.datapack.progresison.ProgressActionType;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.configuration.ConfigurationRegistries;
import net.zic.ascension.configuration.cultivation.RealmStatScaling;
import net.zic.ascension.impl.core.path.dao_foundation.DaoFoundationService;
import net.zic.ascension.impl.core.path.simple.SimplePathData;
import net.zic.ascension.impl.datapack.progression.AscensionProgressActionTypes;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * {@code ascension:give_scaled_realm_stats_using_dao_foundation}: the same JSON and modifier as {@code give_scaled_realm_stats}
 * (it wraps that action), but each major realm's share of the total is scaled by the foundation tier the player built there
 * ({@code 1 + stat_scale} of the tier, see DaoFoundationPath). A major realm's share is what the profile adds from the end of the
 * realm before to the end of it (or to the current minor realm, for the current one). Without a foundation every scale is 0
 * and the total is exactly the plain action's. The modifier is recomputed whole each time, so DaoFoundationService can re-run
 * it when a tier changes.
 *
 * @param plain the plain action's fields: {@code id} names the modifier, {@code scaling} is the realm stat scaling profile
 *              (by id or inline) and {@code stats} is each stat's base value (the total at the first low)
 */
public record GiveScaledRealmStatsUsingDaoFoundationAction(GiveScaledRealmStatsAction plain) implements ProgressAction {
    public static final MapCodec<GiveScaledRealmStatsUsingDaoFoundationAction> CODEC = GiveScaledRealmStatsAction.CODEC
            .xmap(GiveScaledRealmStatsUsingDaoFoundationAction::new, GiveScaledRealmStatsUsingDaoFoundationAction::plain);

    @Override public UUID getUniqueId() { return plain.uuid(); }
    @Override public ProgressActionType getType() { return AscensionProgressActionTypes.GIVE_SCALED_REALM_STATS_USING_FOUNDATION.get(); }

    @Override
    public void run(UUID holderId, OriginSource source, Identifier contextIdentifier, Object contextData,
                    ProgressDirection direction, String salt) {
        if (!(contextData instanceof PathInstance<?> path)) return;
        int major = path.getCurrentMajorRealm();
        int minor = path.getCurrentMinorRealm();
        RealmStatScaling profile = ScalingProfiles.resolve(source.getRegistryAccess(), ConfigurationRegistries.REALM_STAT_SCALING_REGISTRY, plain.scaling());
        PathInstance<SimplePathData> foundation = DaoFoundationService.daoFoundationOf(source, contextIdentifier);
        for (Map.Entry<Identifier, Double> stat : plain.stats().entrySet()) {
            ProgressionModifiers.setScaledFlat(source, stat.getKey(),
                    ProgressionModifiers.scaledId("realm", contextIdentifier, plain.id(), stat.getKey(), "flat"),
                    scaledTotal(profile, stat.getValue(), path, major, minor, foundation));
        }
        source.updateEntityStatHolder();
    }

    private static double scaledTotal(RealmStatScaling profile, double base, PathInstance<?> path, int major, int minor,
                                      @Nullable PathInstance<SimplePathData> foundation) {
        if (major < 0) return 0;
        double total = 0;
        double previousEnd = 0;
        for (int realm = 0; realm <= major; realm++) {
            int lastMinor = path.getPath().getMaxMinorRealm(realm);
            double end = profile.at(base, realm, realm == major ? minor : lastMinor, lastMinor);
            total += (end - previousEnd) * (1 + DaoFoundationService.scale(foundation, realm));
            previousEnd = end;
        }
        return total;
    }

    //the descriptions show the base values, like the plain action's (the foundation scaling isn't shown yet)
    @Override
    public List<ProgressActionDescription> getDescriptions(RegistryAccess access) {
        return plain.getDescriptions(access);
    }
}

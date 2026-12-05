package net.zic.ascension.impl.datapack.progression.action;

import com.mojang.serialization.MapCodec;
import net.zic.ascension.api.ascension.core.progression.ProgressAction;
import net.zic.ascension.api.ascension.datapack.progresison.ProgressActionType;
import net.zic.ascension.impl.core.progression.GiveScaledRealmStatsUsingDaoFoundationAction;

//the give_scaled_realm_stats_using_dao_foundation type, see GiveScaledRealmStatsUsingDaoFoundationAction
public final class GiveScaledRealmStatsUsingDaoFoundationActionType extends ProgressActionType {
    @Override public MapCodec<? extends ProgressAction> codec() { return GiveScaledRealmStatsUsingDaoFoundationAction.CODEC; }
}

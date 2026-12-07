package net.zic.ascension.impl.datapack.progression;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.datapack.TypeRegistries;
import net.zic.ascension.api.ascension.datapack.progresison.ProgressActionType;
import net.zic.ascension.impl.datapack.progression.action.GivePathBonusesActionType;
import net.zic.ascension.impl.datapack.progression.action.GivePathBonusesUsingPurityActionType;
import net.zic.ascension.impl.datapack.progression.action.GiveStatsActionType;
import net.zic.ascension.impl.datapack.progression.action.GiveScaledRealmStatsActionType;
import net.zic.ascension.impl.datapack.progression.action.GiveScaledRealmStatsUsingDaoFoundationActionType;
import net.zic.ascension.impl.datapack.progression.action.GiveScaledPathBonusActionType;
import net.zic.ascension.impl.datapack.progression.action.GiveScaledPurityStatsActionType;
import net.zic.ascension.impl.datapack.progression.action.GiveStatsUsingPurityActionType;
import net.zic.ascension.impl.datapack.progression.action.GrantSkillsActionType;
import net.zic.ascension.impl.datapack.progression.action.RemoveSkillsActionType;

public final class AscensionProgressActionTypes {
    public static final DeferredRegister<ProgressActionType> PROGRESS_ACTION_TYPES =
            DeferredRegister.create(TypeRegistries.PROGRESS_ACTION_TYPE_REGISTRY, AscensionCraft.MOD_ID);

    public static final DeferredHolder<ProgressActionType, ProgressActionType> GIVE_STATS_ACTION = PROGRESS_ACTION_TYPES.register(
            "give_stats",
            GiveStatsActionType::new
    );

    public static final DeferredHolder<ProgressActionType, ProgressActionType> GIVE_PATH_BONUSES_TYPE = PROGRESS_ACTION_TYPES.register(
            "give_path_bonuses",
            GivePathBonusesActionType::new
    );

    public static final DeferredHolder<ProgressActionType, ProgressActionType> GIVE_STATS_USING_PURITY_TYPE = PROGRESS_ACTION_TYPES.register(
            "give_stats_using_purity",
            GiveStatsUsingPurityActionType::new
    );

    public static final DeferredHolder<ProgressActionType, ProgressActionType> GIVE_PATH_BONUSES_USING_PURITY_TYPE = PROGRESS_ACTION_TYPES.register(
            "give_path_bonuses_using_purity",
            GivePathBonusesUsingPurityActionType::new
    );

    public static final DeferredHolder<ProgressActionType, ProgressActionType> GRANT_SKILLS_TYPE = PROGRESS_ACTION_TYPES.register(
            "grant_skills",
            GrantSkillsActionType::new
    );

    public static final DeferredHolder<ProgressActionType, ProgressActionType> REMOVE_SKILLS_TYPE = PROGRESS_ACTION_TYPES.register(
            "remove_skills",
            RemoveSkillsActionType::new
    );

    public static final DeferredHolder<ProgressActionType, ProgressActionType> GIVE_SCALED_REALM_STATS = PROGRESS_ACTION_TYPES.register(
            "give_scaled_realm_stats", GiveScaledRealmStatsActionType::new);
    public static final DeferredHolder<ProgressActionType, ProgressActionType> GIVE_SCALED_REALM_STATS_USING_FOUNDATION = PROGRESS_ACTION_TYPES.register(
            "give_scaled_realm_stats_using_dao_foundation", GiveScaledRealmStatsUsingDaoFoundationActionType::new);
    public static final DeferredHolder<ProgressActionType, ProgressActionType> GIVE_SCALED_PURITY_STATS = PROGRESS_ACTION_TYPES.register(
            "give_scaled_purity_stats", GiveScaledPurityStatsActionType::new);

    public static final DeferredHolder<ProgressActionType, ProgressActionType> GIVE_SCALED_PATH_BONUS = PROGRESS_ACTION_TYPES.register(
            "give_scaled_path_bonus", GiveScaledPathBonusActionType::new);

    private AscensionProgressActionTypes() {
    }

    public static void register(IEventBus eventBus) {
        PROGRESS_ACTION_TYPES.register(eventBus);
    }
}

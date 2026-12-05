package net.zic.ascension.impl.datapack.skill;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.datapack.TypeRegistries;
import net.zic.ascension.api.ascension.datapack.skill.SkillType;
import net.zic.ascension.impl.datapack.skill.active.ActiveSkillAdvancedType;
import net.zic.ascension.impl.datapack.skill.active.ActiveSkillType;
import net.zic.ascension.impl.datapack.skill.body.BodyCultivationSkillType;
import net.zic.ascension.impl.datapack.skill.concealment.ConcealmentSkillType;
import net.zic.ascension.impl.datapack.skill.cultivation.AbsorptionCultivationSkillType;
import net.zic.ascension.impl.datapack.skill.golden_core.GoldenCoreFormingSkillType;
import net.zic.ascension.impl.datapack.skill.passive.PassiveSkillType;

public final class AscensionSkillTypes {
    public static final DeferredRegister<SkillType> SKILL_TYPES =
            DeferredRegister.create(TypeRegistries.SKILL_TYPE_REGISTRY, AscensionCraft.MOD_ID);

    public static final DeferredHolder<SkillType, SkillType> PASSIVE_SKILL_TYPE = SKILL_TYPES.register(
            "passive",
            PassiveSkillType::new
    );
    public static final DeferredHolder<SkillType, SkillType> CONCEALMENT_SKILL_TYPE = SKILL_TYPES.register(
            "concealment",
            ConcealmentSkillType::new
    );
    public static final DeferredHolder<SkillType, SkillType> ACTIVE_SKILL_TYPE = SKILL_TYPES.register(
            "active",
            ActiveSkillType::new
    );
    public static final DeferredHolder<SkillType, SkillType> ACTIVE_ADVANCED_SKILL_TYPE = SKILL_TYPES.register(
            "active_advanced",
            ActiveSkillAdvancedType::new
    );
    public static final DeferredHolder<SkillType, SkillType> BODY_CULTIVATION_SKILL_TYPE = SKILL_TYPES.register(
            "body_cultivation",
            BodyCultivationSkillType::new
    );
    public static final DeferredHolder<SkillType, SkillType> ABSORPTION_CULTIVATION_SKILL_TYPE = SKILL_TYPES.register(
            "absorption_cultivation",
            AbsorptionCultivationSkillType::new
    );
    public static final DeferredHolder<SkillType, SkillType> GOLDEN_CORE_FORMING_SKILL_TYPE = SKILL_TYPES.register(
            "golden_core_forming",
            GoldenCoreFormingSkillType::new
    );

    private AscensionSkillTypes() {
    }

    public static void register(IEventBus eventBus) {
        SKILL_TYPES.register(eventBus);
    }
}
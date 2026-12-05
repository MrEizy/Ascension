package net.zic.ascension.impl.datapack.skill.active;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.ComponentSerialization;
import net.zic.ascension.api.ascension.core.skill.Skill;
import net.zic.ascension.api.ascension.core.skill.SkillDefinitions;
import net.zic.ascension.api.ascension.core.skill.SkillMasteryRank;
import net.zic.ascension.api.ascension.core.skill.castable.ActiveCastDefinition;
import net.zic.ascension.api.ascension.core.skill.castable.ActiveSkillCostDefinition;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.targeting.TargetingDefinition;
import net.zic.ascension.api.ascension.datapack.skill.SkillType;
import net.zic.ascension.api.ascension.value.ScaledValue;
import net.zic.ascension.impl.core.skill.castable.ActiveSkill;
import net.zic.ascension.api.ascension.core.skill.mode.ManualDefinition;
import net.zic.ascension.impl.core.targeting.TargetingDefinitions;

import java.util.List;
import java.util.Map;

public final class ActiveSkillType extends SkillType {
    @Override
    public MapCodec<? extends Skill<?>> codec() {
        return RecordCodecBuilder.<ActiveSkill>mapCodec(instance -> instance.group(
                ComponentSerialization.CODEC.fieldOf("name").forGetter(ActiveSkill::getName),
                ComponentSerialization.CODEC.fieldOf("description").forGetter(ActiveSkill::getDescription),
                SkillDefinitions.CODEC.codec().optionalFieldOf("definitions", SkillDefinitions.EMPTY).forGetter(ActiveSkill::definitions),
                ActiveCastDefinition.CODEC.optionalFieldOf("cast", ActiveCastDefinition.instant()).forGetter(ActiveSkill::cast),
                TargetingDefinition.CODEC.optionalFieldOf("target", new TargetingDefinitions.Self()).forGetter(ActiveSkill::target),
                Codec.BOOL.optionalFieldOf("require_targets", true).forGetter(ActiveSkill::requireTargets),
                SkillAction.CODEC.listOf().optionalFieldOf("actions", List.of()).forGetter(ActiveSkill::actions),
                ActiveSkillCostDefinition.LIST_CODEC.optionalFieldOf("cost", List.of()).forGetter(ActiveSkill::costs),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("cooldown", ScaledValue.constant(0.0D)).forGetter(ActiveSkill::cooldown),
                SkillMasteryRank.CODEC.optionalFieldOf("mastery_cap", SkillMasteryRank.TRANSCENDENCE).forGetter(ActiveSkill::defaultMasteryCap),
                Codec.DOUBLE.optionalFieldOf("mastery_xp_per_use", 1.0D).forGetter(ActiveSkill::masteryExperiencePerUse),
                Codec.unboundedMap(SkillMasteryRank.CODEC, Codec.DOUBLE).optionalFieldOf("mastery_xp", Map.of())
                        .forGetter(ActiveSkill::masteryRequirements),
                ManualDefinition.MAP_CODEC.forGetter(ActiveSkill::manual)
        ).apply(instance, ActiveSkill::new));
    }
}

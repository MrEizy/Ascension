package net.zic.ascension.impl.datapack.skill.active;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.zic.ascension.api.ascension.core.skill.Skill;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.datapack.skill.SkillType;
import net.zic.ascension.impl.core.skill.castable.ActiveSkillAdvanced;
import net.zic.ascension.impl.core.skill.castable.BlockHighlights;

import java.util.List;

/**
 * ascension:active_advanced. Every field of active plus the optional "on_remove" and "end_auras_on_remove".
 */
public final class ActiveSkillAdvancedType extends SkillType {
    @Override
    public MapCodec<? extends Skill<?>> codec() {
        return RecordCodecBuilder.<ActiveSkillAdvanced>mapCodec(instance -> instance.group(
                ActiveSkillCodecs.active().forGetter((ActiveSkillAdvanced skill) -> skill),
                SkillAction.CODEC.listOf().optionalFieldOf("on_remove", List.of()).forGetter(ActiveSkillAdvanced::onRemove),
                Codec.BOOL.optionalFieldOf("end_auras_on_remove", true).forGetter(ActiveSkillAdvanced::endAurasOnRemove),
                BlockHighlights.CODEC.optionalFieldOf("block_list", BlockHighlights.EMPTY).forGetter(ActiveSkillAdvanced::blockList),
                ActiveSkillAdvanced.CastRequirement.CODEC.listOf().optionalFieldOf("cast_requirements", List.of()).forGetter(ActiveSkillAdvanced::castRequirements)
        ).apply(instance, ActiveSkillAdvanced::new));
    }
}
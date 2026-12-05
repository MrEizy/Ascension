package net.zic.ascension.impl.datapack.skill.body;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.ComponentSerialization;
import net.zic.ascension.api.ascension.core.skill.Skill;
import net.zic.ascension.api.ascension.datapack.skill.SkillType;
import net.zic.ascension.api.ascension.value.ScaledValue;
import net.zic.ascension.impl.core.skill.body.BodyCultivationSkill;
import net.zic.ascension.api.ascension.core.skill.mode.ManualDefinition;

import java.util.List;

public final class BodyCultivationSkillType extends SkillType {
    @Override
    public MapCodec<? extends Skill<?>> codec() {
        return RecordCodecBuilder.<BodyCultivationSkill>mapCodec(instance -> instance.group(
                ComponentSerialization.CODEC.fieldOf("name").forGetter(BodyCultivationSkill::getName),
                ComponentSerialization.CODEC.fieldOf("description").forGetter(BodyCultivationSkill::getDescription),
                net.minecraft.resources.Identifier.CODEC.fieldOf("path").forGetter(BodyCultivationSkill::path),
                Codec.INT.optionalFieldOf("priority", 0).forGetter(BodyCultivationSkill::priority),
                Codec.BOOL.optionalFieldOf("enabled_by_default", false).forGetter(BodyCultivationSkill::enabledByDefault),
                BodyCultivationSkill.Stimulus.CODEC.listOf().fieldOf("stimuli").forGetter(BodyCultivationSkill::stimuli),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("maximum_tempering", ScaledValue.constant(100.0D)).forGetter(BodyCultivationSkill::maximumTempering),
                BodyCultivationSkill.Conversion.CODEC.fieldOf("conversion").forGetter(BodyCultivationSkill::conversion),
                BodyCultivationSkill.Multiplier.CODEC.listOf().optionalFieldOf("multipliers", List.of()).forGetter(BodyCultivationSkill::multipliers),
                ManualDefinition.MAP_CODEC.forGetter(BodyCultivationSkill::manual)
        ).apply(instance, BodyCultivationSkill::new));
    }
}

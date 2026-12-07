package net.zic.ascension.impl.datapack.skill.body;

import com.mojang.serialization.Codec;
import com.mojang.datafixers.util.Either;
import net.minecraft.resources.Identifier;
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
    private static final Codec<List<Identifier>> CULTIVATION_PATHS = Codec.either(Identifier.CODEC, Identifier.CODEC.listOf())
            .xmap(value -> value.map(List::of, List::copyOf),
                    paths -> paths.size() == 1 ? Either.left(paths.getFirst()) : Either.right(paths))
            .validate(paths -> paths.isEmpty()
                    ? com.mojang.serialization.DataResult.error(() -> "Body cultivation requires at least one path")
                    : com.mojang.serialization.DataResult.success(paths));

    @Override
    public MapCodec<? extends Skill<?>> codec() {
        return RecordCodecBuilder.<BodyCultivationSkill>mapCodec(instance -> instance.group(
                ComponentSerialization.CODEC.fieldOf("name").forGetter(BodyCultivationSkill::getName),
                ComponentSerialization.CODEC.fieldOf("description").forGetter(BodyCultivationSkill::getDescription),
                CULTIVATION_PATHS.fieldOf("path").forGetter(BodyCultivationSkill::paths),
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

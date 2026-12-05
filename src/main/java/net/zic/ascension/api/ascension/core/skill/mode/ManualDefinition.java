package net.zic.ascension.api.ascension.core.skill.mode;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.zic.ascension.api.ascension.core.skill.passive.PassiveModifier;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import org.jspecify.annotations.NullMarked;

import java.util.List;
import java.util.Optional;

/**
 * The manual part of a cultivation skill: what it does while owned and which modes its wheel offers. Flattened into the
 * skill's own JSON (qi manuals of type {@code ascension:active}, body manuals of type {@code ascension:body_cultivation}),
 * so a manual without these fields gets no effect and the default modes. The skill calls the effect helpers from its own
 * lifecycle methods.
 *
 * @param effect          passive modifiers that are always on while the skill is owned, equipped or not
 * @param modes           the manual's own modes: an id of a default mode overrides that mode's fields, a new id adds a mode
 * @param useDefaultModes whether the shared default set is offered as well
 * @param modeSet         the shared set to use ({@code mode_set}), else the manual type's own: {@code ascension:body} for
 *                        body manuals (Tempering instead of Cultivation), {@code ascension:default} for the rest
 */
@NullMarked
public record ManualDefinition(List<PassiveModifier> effect, List<ModeEntry> modes, boolean useDefaultModes,
                               Optional<Identifier> modeSet) {
    public static final ManualDefinition EMPTY = new ManualDefinition(List.of(), List.of(), true, Optional.empty());

    public static final MapCodec<ManualDefinition> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.compactListCodec(PassiveModifier.CODEC).optionalFieldOf("effect", List.of()).forGetter(ManualDefinition::effect),
            ExtraCodecs.compactListCodec(ModeEntry.CODEC).optionalFieldOf("modes", List.of()).forGetter(ManualDefinition::modes),
            Codec.BOOL.optionalFieldOf("use_default_modes", true).forGetter(ManualDefinition::useDefaultModes),
            Identifier.CODEC.optionalFieldOf("mode_set").forGetter(ManualDefinition::modeSet)
    ).apply(instance, ManualDefinition::new));

    public ManualDefinition {
        effect = List.copyOf(effect);
        modes = List.copyOf(modes);
    }

    public void applyEffect(OriginSource source, Identifier skillId) {
        for (int i = 0; i < effect.size(); i++) {
            effect.get(i).apply(source, skillId);
        }
    }

    public void removeEffect(OriginSource source, Identifier skillId) {
        for (int i = 0; i < effect.size(); i++) {
            effect.get(i).remove(source, skillId);
        }
    }

    public void applyEffectToEntity(LivingEntity entity, Identifier skillId) {
        for (int i = 0; i < effect.size(); i++) {
            effect.get(i).applyToEntity(entity, skillId);
        }
    }

    public void removeEffectFromEntity(LivingEntity entity, Identifier skillId) {
        for (int i = 0; i < effect.size(); i++) {
            effect.get(i).removeFromEntity(entity, skillId);
        }
    }
}

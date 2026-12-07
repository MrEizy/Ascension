package net.zic.ascension.api.ascension.core.skill.mode;

import net.minecraft.resources.Identifier;
import net.zic.ascension.AscensionCraft;
import org.jspecify.annotations.NullMarked;

import java.util.Optional;

/**
 * A skill that can act as a cultivation manual: one hotbar slot with an always-on effect and a mode wheel. Implemented by
 * ActiveSkill (a manual when it has a {@code cultivate} action) and BodyCultivationSkill (always a manual). Read by
 * ManualModeService, the slot redirect in SkillCastHandler and the mode wheel.
 */
@NullMarked
public interface ManualSkill {
    Identifier DEFAULT_MODE_SET = AscensionCraft.prefix("default");

    ManualDefinition manual();

    //the path the manual cultivates, which Breakthrough breaks through. Empty means the skill isn't acting as a manual
    Optional<Identifier> manualPath();

    default boolean isManual() {
        return manualPath().isPresent();
    }

    //the shared mode set ({@code skill_system/cultivation_modes/<id>}) this kind of manual uses unless its JSON names one
    default Identifier defaultModeSet() {
        return DEFAULT_MODE_SET;
    }
}

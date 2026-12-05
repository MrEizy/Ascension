package net.zic.ascension.impl.datapack.skill.active;

import com.mojang.serialization.MapCodec;
import net.zic.ascension.impl.core.skill.castable.ActiveSkill;

/**
 * The codec of ascension:active as a MapCodec of ActiveSkill, so new skill types can extend it with
 * their own fields without repeating (and having to keep up with) the ActiveSkill's fields.
 */
final class ActiveSkillCodecs {
    private ActiveSkillCodecs() {
    }

    @SuppressWarnings("unchecked")
    static MapCodec<ActiveSkill> active() {
        return (MapCodec<ActiveSkill>) (MapCodec<?>) new ActiveSkillType().codec();
    }
}
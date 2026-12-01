package net.zic.ascension.impl.core.skill.castable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.zic.ascension.api.ascension.core.skill.SkillInstance;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.impl.core.skill.castable.fx.FxAura;
import net.zic.ascension.impl.datapack.skill.AscensionSkillTypes;
import net.zic.ascension.api.ascension.datapack.skill.SkillType;

import java.util.List;
import java.util.Map;

/**
 * ascension:active_advanced. Everything ascension:active does (it is built from the same codec), plus lifecycle handling for the
 * long-lived effects the fx actions create (aura, particle_shape follow, block_break...):
 * <ul>
 *   <li>{@code on_remove}: actions run on every entity holding the skill when the skill is removed from them.</li>
 *   <li>{@code end_auras_on_remove} (default true): auras this skill started end quietly when the skill is removed/detached.</li>
 * </ul>
 * The fx actions themselves are registered globally, so plain ascension:active skills can still use them; this type is for
 * skills whose effects must be cleaned up with the skill.
 */
public class ActiveSkillAdvanced extends ActiveSkill {
    private final List<SkillAction> onRemove;
    private final boolean endAurasOnRemove;
    private final BlockHighlights blockList;

    public ActiveSkillAdvanced(ActiveSkill base, List<SkillAction> onRemove, boolean endAurasOnRemove, BlockHighlights blockList) {
        super(base.getName(), base.getDescription(), base.definitions(), base.cast(), base.target(), base.requireTargets(),
                base.actions(), base.costs(), base.cooldown(), base.defaultMasteryCap(), base.masteryExperiencePerUse(),
                base.masteryRequirements());
        this.onRemove = onRemove == null ? List.of() : List.copyOf(onRemove);
        this.endAurasOnRemove = endAurasOnRemove;
        this.blockList = blockList == null ? BlockHighlights.EMPTY : blockList;
    }

    public List<SkillAction> onRemove() {
        return onRemove;
    }

    public boolean endAurasOnRemove() {
        return endAurasOnRemove;
    }

    public BlockHighlights blockList() {
        return blockList;
    }

    @Override
    public SkillType getType() {
        return AscensionSkillTypes.ACTIVE_ADVANCED_SKILL_TYPE.get();
    }

    @Override
    public void onRemoved(OriginSource source, SkillInstance<Data> instance) {
        super.onRemoved(source, instance);
        for (var attached : source.getAttachedEntities()) {
            if (!(attached instanceof LivingEntity entity)) continue;
            if (endAurasOnRemove) FxAura.endAllForSkill(entity, instance.getSkillId());
            if (!onRemove.isEmpty() && entity.level() instanceof ServerLevel level) {
                SkillActionRuntime.execute(new SkillActionContext(level, entity, instance.getSkillId(), null,
                        entity.getBoundingBox().getCenter(), 0.0D, Map.of()), onRemove);
            }
        }
    }

    @Override
    public void removeFromEntity(LivingEntity entity, SkillInstance<Data> instance) {
        super.removeFromEntity(entity, instance);
        if (endAurasOnRemove) FxAura.endAllForSkill(entity, instance.getSkillId());
    }
}
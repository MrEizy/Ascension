package net.zic.ascension.impl.core.skill.castable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.zic.ascension.api.ascension.core.skill.SkillInstance;
import net.zic.ascension.api.ascension.core.skill.castable.ActiveCastData;
import net.zic.ascension.api.ascension.core.skill.castable.CastingSkillInstance;
import net.zic.ascension.api.ascension.core.skill.castable.EquipSkillData;
import net.zic.ascension.api.ascension.core.skill.castable.SkillCondition;
import net.zic.ascension.api.ascension.core.skill.castable.data.CastResult;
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
    private final List<CastRequirement> castRequirements;

    public ActiveSkillAdvanced(ActiveSkill base, List<SkillAction> onRemove, boolean endAurasOnRemove, BlockHighlights blockList,
                               List<CastRequirement> castRequirements) {
        super(base.getName(), base.getDescription(), base.definitions(), base.cast(), base.target(), base.requireTargets(),
                base.actions(), base.costs(), base.cooldown(), base.defaultMasteryCap(), base.masteryExperiencePerUse(),
                base.masteryRequirements(), base.manual());
        this.onRemove = onRemove == null ? List.of() : List.copyOf(onRemove);
        this.endAurasOnRemove = endAurasOnRemove;
        this.blockList = blockList == null ? BlockHighlights.EMPTY : blockList;
        this.castRequirements = castRequirements == null ? List.of() : List.copyOf(castRequirements);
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

    public List<CastRequirement> castRequirements() {
        return castRequirements;
    }

    /** A condition that must hold to cast, and what the player is told when it does not. */
    public record CastRequirement(SkillCondition condition, Component message) {
        public static final Codec<CastRequirement> CODEC = RecordCodecBuilder.create(i -> i.group(
                SkillCondition.CODEC.fieldOf("condition").forGetter(CastRequirement::condition),
                ComponentSerialization.CODEC.optionalFieldOf("message", Component.literal("Requirements not met")).forGetter(CastRequirement::message)
        ).apply(i, CastRequirement::new));
    }

    /** The server checks every requirement first, so the player is told what is missing; the client leaves it to the server. */
    @Override
    public CastResult tryCast(CastingSkillInstance<Data, ActiveCastData, EquipSkillData.Empty> instance) {
        LivingEntity caster = instance.getCaster();
        if (!castRequirements.isEmpty() && caster.level() instanceof ServerLevel level) {
            SkillActionContext context = new SkillActionContext(level, caster, instance.getSkillId(), null,
                    caster.getBoundingBox().getCenter(), 0.0D, Map.of());
            for (CastRequirement requirement : castRequirements) {
                if (!requirement.condition().test(context)) {
                    return CastResult.fail(requirement.message());
                }
            }
        }
        return super.tryCast(instance);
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

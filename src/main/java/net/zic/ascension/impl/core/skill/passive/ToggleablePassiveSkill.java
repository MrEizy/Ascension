package net.zic.ascension.impl.core.skill.passive;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.zic.ascension.api.ascension.core.resource.ResourceSourceIdentity;
import net.zic.ascension.api.ascension.core.resource.ResourceOperation;
import net.zic.ascension.api.ascension.core.resource.ResourceTransactionRequest;
import net.zic.ascension.api.ascension.core.resource.ResourceTransactionService;
import net.zic.ascension.api.ascension.core.skill.SkillDefinitions;
import net.zic.ascension.api.ascension.core.skill.SkillInstance;
import net.zic.ascension.api.ascension.core.skill.SkillProgressionService;
import net.zic.ascension.api.ascension.core.skill.SkillProgressionData;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.ascension.core.skill.castable.SkillCondition;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.core.skill.passive.PassiveModifier;
import net.zic.ascension.api.ascension.core.skill.passive.PassiveTrigger;
import net.zic.ascension.api.ascension.core.skill.toggleable.ToggleableSkill;
import net.zic.ascension.api.ascension.value.ScaledValue;
import net.zic.ascension.api.rpg_engine.source.OriginSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// extracted it from PassiveSkill so that I can use it in other places :)
public class ToggleablePassiveSkill extends PassiveSkill implements ToggleableSkill<PassiveSkill.Data> {
    private final int duration;

    protected ToggleablePassiveSkill(
            Component name,
            Component description,
            ProgressionSettings progressionSettings,
            List<PassiveModifier> modifiers,
            List<PassiveTrigger> triggers,
            SkillDefinitions definitions,
            boolean enabledByDefault,
            Optional<Upkeep> upkeep,
            Optional<Identifier> stateGroup,
            List<Identifier> grantedSkills,
            List<SkillCondition> enableConditions,
            List<SkillAction> enableActions,
            List<SkillAction> disableActions
    ) {
        this(name, description, progressionSettings, modifiers, triggers, definitions, enabledByDefault, upkeep, stateGroup, grantedSkills, enableConditions, enableActions, disableActions, 0);
    }

    /**
     * @param duration ticks the passive stays on before it switches itself off (a timed mode), 0 for no limit
     */
    protected ToggleablePassiveSkill(
            Component name,
            Component description,
            ProgressionSettings progressionSettings,
            List<PassiveModifier> modifiers,
            List<PassiveTrigger> triggers,
            SkillDefinitions definitions,
            boolean enabledByDefault,
            Optional<Upkeep> upkeep,
            Optional<Identifier> stateGroup,
            List<Identifier> grantedSkills,
            List<SkillCondition> enableConditions,
            List<SkillAction> enableActions,
            List<SkillAction> disableActions,
            int duration
    ) {
        super(name, description, progressionSettings, modifiers, triggers, definitions, enabledByDefault, upkeep, stateGroup, grantedSkills, enableConditions, enableActions, disableActions);
        this.duration = Math.max(0, duration);
    }

    public int duration() {
        return duration;
    }

    @Override
    public boolean isEnabled(Data data) {
        return data.isEnabled();
    }

    @Override
    public void setEnabled(Data data, boolean enabled) {
        data.setEnabled(enabled);
    }

    @Override
    public boolean canEnable(LivingEntity entity, OriginSource source, SkillInstance<Data> instance) {
        if (!upkeepAvailable(entity, source, instance.getSkillId(), true) || !(entity.level() instanceof ServerLevel level)) {
            return false;
        }
        SkillActionContext context = new SkillActionContext(level, entity, instance.getSkillId(), null, null, 0.0D, Map.of());
        return enableConditions().stream().allMatch(condition -> condition != null && condition.test(context));
    }

    @Override
    public void onEnabled(OriginSource source, SkillInstance<Data> instance) {
        instance.getData().resetEnabledTicks();
        activateState(source, instance.getSkillId());
    }

    @Override
    public void onDisabled(OriginSource source, SkillInstance<Data> instance) {
        deactivateState(source, instance.getSkillId());
    }

    @Override
    public boolean tickEnabled(LivingEntity entity, OriginSource source, SkillInstance<Data> instance) {
        //a timed passive (an Empower-style mode) switches itself off once its duration has run out
        if (duration > 0 && instance.getData().addEnabledTick() > duration) {
            return false;
        }

        if (getUpkeep().isEmpty() || entity.level().getGameTime() % getUpkeep().get().interval() != 0L) {
            return true;
        }

        if (modifiers().stream().anyMatch(PassiveModifiers.DualWield.class::isInstance)
                && (!(entity instanceof Player player) || !DualWielding.isActive(player))) {
            return true;
        }

        Upkeep upkeep = getUpkeep().get();

        ResourceTransactionService.Result result = transactUpkeep(entity, source, instance.getSkillId(), false);
        if (!result.succeeded()) {
            return false;
        }
        Training training = training();
        if (!training.hasPaidTraining()
                || (upkeep.operation() != ResourceOperation.CONSUME
                && upkeep.operation() != ResourceOperation.DRAIN)
                || result.status() != ResourceTransactionService.Status.SUCCESS
                || result.appliedAmount() <= 0.0D) {
            return true;
        }
        SkillProgressionData progression = instance.getData().getSkillProgression();
        if (progression.getTrainedProgression() >= progression.getAccessibleCap(getDefaultProgressionCap(), getMaximumProgression())) {
            return true;
        }
        int ticks = instance.getData().addPaidUptimeTicks(upkeep.interval(), training.paidUptimeTicks());
        if (ticks >= training.paidUptimeTicks()) {
            instance.getData().resetPaidUptimeTicks();
            SkillProgressionService.addExperience(source, instance.getSkillId(), training.experience());
        } else if (ticks % 200 < upkeep.interval()) {
            AscensionOriginSourceHelper.markSkillDirty(source, instance.getSkillId());
        }
        return true;
    }

    private boolean upkeepAvailable(LivingEntity entity, OriginSource source, Identifier skillId, boolean simulate) {
        if (getUpkeep().isEmpty()) {
            return true;
        }
        return transactUpkeep(entity, source, skillId, simulate).succeeded();
    }

    private ResourceTransactionService.Result transactUpkeep(LivingEntity entity, OriginSource source, Identifier skillId, boolean simulate) {
        Upkeep upkeep = getUpkeep().orElseThrow();
        double maximum = ResourceTransactionService.getMaximum(entity, upkeep.resource());
        ScaledValue.Context valueContext = new ScaledValue.Context(source, skillId, entity, null, 0.0D,
                Map.of(net.zic.ascension.AscensionCraft.prefix("resource/maximum_amount"),
                        Double.isFinite(maximum) ? Math.max(0.0D, maximum) : 0.0D));
        ResourceTransactionRequest request = ResourceTransactionRequest.of(
                entity,
                upkeep.resource(),
                upkeep.operation(),
                Math.max(0.0D, upkeep.amount().resolve(valueContext)),
                new ResourceSourceIdentity.Simple(upkeep.source(), Set.of(ResourceSourceIdentity.Tags.SKILL))
        ).withSkill(skillId);
        if (simulate) {
            request = request.withFlags(Set.of(ResourceTransactionRequest.Flag.SIMULATE));
        }
        return ResourceTransactionService.transact(request);
    }
}

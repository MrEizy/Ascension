package net.zic.ascension.impl.core.skill.passive;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.DamageTypeTags;
import net.zic.ascension.handler.RecoveryTicker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.zic.ascension.api.ascension.capabilities.CoreCapabilities;
import net.zic.ascension.api.ascension.core.damage.AscensionDamageTypeHolders;
import net.zic.ascension.api.ascension.core.resource.ResourceTransactionService;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.value.ScaledValue;
import net.zic.ascension.api.rpg_engine.damage.RPGEngineEntityDamagedEvent;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.impl.resource.AscensionResourceSources;
import net.zic.ascension.impl.resource.AscensionResourceTypes;

import java.util.Map;

public final class PassiveCombatService {
    private PassiveCombatService() {
    }

    public static double outgoingDamageMultiplier(RPGEngineEntityDamagedEvent.Pre event) {
        if (event.getDamage() <= 0.0D || !(event.getSource().getEntity() instanceof LivingEntity attacker)) {
            return 1.0D;
        }
        OriginSource source = originSource(attacker);
        if (source == null) {
            return 1.0D;
        }

        double multiplier = 1.0D;
        if (attacker instanceof ServerPlayer player && !event.getSource().hasDamageTypeHolder(AscensionDamageTypeHolders.ATTRIBUTION)) {
            double bestWeaponMultiplier = 1.0D;
            for (PassiveSkillService.Entry<PassiveModifiers.WeaponDamage> entry : PassiveSkillService.modifiers(source, player.registryAccess(), PassiveModifiers.WeaponDamage.class)) {
                if (!matchesWeaponDamage(player, event.getSource().getDirectEntity(), entry.modifier())) {
                    continue;
                }
                double value = entry.modifier().multiplier().resolve(new ScaledValue.Context(
                        source,
                        entry.skillId(),
                        player,
                        event.getEntity(),
                        0.0D,
                        Map.of()
                ));
                if (Double.isFinite(value)) {
                    bestWeaponMultiplier = Math.max(bestWeaponMultiplier, Math.max(0.0D, value));
                }
            }
            multiplier *= bestWeaponMultiplier;
        }

        for (PassiveSkillService.Entry<PassiveModifiers.Combat> entry : PassiveSkillService.modifiers(source, attacker.registryAccess(), PassiveModifiers.Combat.class)) {
            double bonus = entry.modifier().outgoingDamage().resolve(new ScaledValue.Context(
                    source,
                    entry.skillId(),
                    attacker,
                    event.getEntity(),
                    0.0D,
                    Map.of(RecoveryTicker.MOVEMENT_SPEED, RecoveryTicker.movementSpeed(attacker))
            ));
            if (Double.isFinite(bonus)) {
                multiplier *= Math.max(0.0D, 1.0D + bonus);
            }
        }
        return multiplier;
    }

    public static double incomingDamage(RPGEngineEntityDamagedEvent.Pre event, double incomingDamage) {
        LivingEntity target = event.getEntity();
        OriginSource source = originSource(target);
        if (source == null || incomingDamage <= 0.0D) {
            return Math.max(0.0D, incomingDamage);
        }
        double flatReduction = 0.0D;
        double retainedDamage = 1.0D;
        double chanceToBeHit = 1.0D;
        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity living ? living : null;
        for (PassiveSkillService.Entry<PassiveModifiers.Defense> entry
                : PassiveSkillService.modifiers(source, target.registryAccess(), PassiveModifiers.Defense.class)) {
            PassiveModifiers.Defense defense = entry.modifier();
            if (!defense.filter().accepts(event.getSource())) {
                continue;
            }
            ScaledValue.Context context = new ScaledValue.Context(source, entry.skillId(), target, attacker, 0.0D, Map.of());
            if (attacker != null && attacker != target && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                double dodge = defense.dodgeChance().resolve(context);
                if (event.getSource().is(DamageTypeTags.IS_PROJECTILE)) dodge += defense.projectileDodgeBonus().resolve(context);
                if (Double.isFinite(dodge)) chanceToBeHit *= 1.0D - Math.clamp(dodge, 0.0D, 0.95D);
            }
            double flat = defense.flatReduction().resolve(context);
            double percentage = defense.percentageReduction().resolve(context);
            if (Double.isFinite(flat) && flat > 0.0D) {
                flatReduction += flat;
            }
            if (Double.isFinite(percentage) && percentage > 0.0D) {
                retainedDamage *= 1.0D - Math.clamp(percentage, 0.0D, 0.95D);
            }
        }
        if (chanceToBeHit < 1.0D && target.getRandom().nextDouble() < Math.min(0.95D, 1.0D - chanceToBeHit)) {
            return 0.0D;
        }
        double resolved = Math.max(0.0D, (incomingDamage - flatReduction) * retainedDamage);
        for (PassiveSkillService.Entry<PassiveModifiers.Combat> entry : PassiveSkillService.modifiers(source, target.registryAccess(), PassiveModifiers.Combat.class)) {
            double bonus = entry.modifier().incomingDamage().resolve(new ScaledValue.Context(
                    source,
                    entry.skillId(),
                    target,
                    attacker,
                    0.0D,
                    Map.of()
            ));
            if (Double.isFinite(bonus)) {
                resolved *= Math.max(0.0D, 1.0D + bonus);
            }
        }
        return Math.max(0.0D, absorbWithShields(event, source, target, attacker, resolved));
    }

    /**
     * Qi shields (PassiveModifiers.QiShield): each matching one pays its share of what is left of the hit with its resource,
     * draining what the target has, and the damage it paid for is taken off. A shield whose resource runs dry absorbs only what
     * it could pay for.
     */
    private static double absorbWithShields(RPGEngineEntityDamagedEvent.Pre event, OriginSource source, LivingEntity target,
                                            LivingEntity attacker, double damage) {
        for (PassiveSkillService.Entry<PassiveModifiers.QiShield> entry
                : PassiveSkillService.modifiers(source, target.registryAccess(), PassiveModifiers.QiShield.class)) {
            if (damage <= 0.0D) {
                break;
            }
            PassiveModifiers.QiShield shield = entry.modifier();
            if (!shield.filter().accepts(event.getSource())) {
                continue;
            }
            ScaledValue.Context context = new ScaledValue.Context(source, entry.skillId(), target, attacker, 0.0D, Map.of());
            double share = Math.clamp(shield.share().resolve(context), 0.0D, 1.0D);
            double costPerDamage = shield.costPerDamage().resolve(context);
            if (!Double.isFinite(share) || share <= 0.0D || !Double.isFinite(costPerDamage) || costPerDamage <= 0.0D) {
                continue;
            }
            double cost = damage * share * costPerDamage;
            ResourceTransactionService.Result paid = ResourceTransactionService.drain(target, shield.resource(), AscensionResourceSources.DAMAGE, cost);
            double spent = paid == null ? 0.0D : paid.appliedAmount();
            double debugBefore = damage;
            if (Double.isFinite(spent) && spent > 0.0D) {
                damage -= Math.min(damage * share, spent / costPerDamage);
            }
            // TEMP DEBUG (qi shield test): remove once confirmed.
            net.zic.ascension.AscensionCraft.LOGGER.info("[QiShieldDebug] {} from {}: damage {} -> {}, qi wanted {}, qi spent {}",
                    target.getScoreboardName(), entry.skillId(), debugBefore, damage, cost, spent);
        }
        return damage;
    }

    public static void applyLifesteal(RPGEngineEntityDamagedEvent.Post event) {
        if (event.getDamage() <= 0.0D
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || attacker == event.getEntity()
                || !attacker.isAlive()) {
            return;
        }
        OriginSource source = originSource(attacker);
        if (source == null) {
            return;
        }
        double fraction = 0.0D;
        for (PassiveSkillService.Entry<PassiveModifiers.Combat> entry : PassiveSkillService.modifiers(source, attacker.registryAccess(), PassiveModifiers.Combat.class)) {
            double value = entry.modifier().lifesteal().resolve(new ScaledValue.Context(
                    source,
                    entry.skillId(),
                    attacker,
                    event.getEntity(),
                    0.0D,
                    Map.of()
            ));
            if (Double.isFinite(value) && value > 0.0D) {
                fraction += value;
            }
        }
        if (fraction > 0.0D) {
            ResourceTransactionService.restore(
                    attacker,
                    AscensionResourceTypes.HEALTH.getId(),
                    AscensionResourceSources.LIFESTEAL,
                    event.getDamage() * fraction
            );
        }
    }

    public static double staggerResistance(LivingEntity target, SkillActionContext actionContext) {
        OriginSource source = originSource(target);
        if (source == null) {
            return 0.0D;
        }
        double retainedStagger = 1.0D;
        LivingEntity attacker = actionContext == null ? null : actionContext.caster();
        double charge = actionContext == null ? 0.0D : actionContext.charge();
        Map<Identifier, Double> variables = actionContext == null ? Map.of() : actionContext.variables();
        for (PassiveSkillService.Entry<PassiveModifiers.Defense> entry : PassiveSkillService.modifiers(source, target.registryAccess(), PassiveModifiers.Defense.class)) {
            ScaledValue.Context context = new ScaledValue.Context(source, entry.skillId(), target, attacker, charge, variables);
            double resistance = entry.modifier().staggerResistance().resolve(context);
            if (Double.isFinite(resistance) && resistance > 0.0D) {
                retainedStagger *= 1.0D - Math.clamp(resistance, 0.0D, 0.95D);
            }
        }
        return Math.clamp(1.0D - retainedStagger, 0.0D, 0.95D);
    }

    private static boolean matchesWeaponDamage(ServerPlayer player, Entity direct, PassiveModifiers.WeaponDamage modifier) {
        ItemStack stack = player.getMainHandItem();
        boolean tagMatch = modifier.weaponTag().isPresent() && !stack.isEmpty() && stack.is(TagKey.create(Registries.ITEM, modifier.weaponTag().get()));
        return switch (modifier.match()) {
            case HELD_WEAPON -> direct == player && tagMatch;
            case EMPTY_HAND_OR_TAG -> direct == player && (stack.isEmpty() || tagMatch);
            case ARROW -> direct instanceof AbstractArrow && !(direct instanceof ThrownTrident);
            case TRIDENT -> direct instanceof ThrownTrident || direct == player && tagMatch;
        };
    }

    private static OriginSource originSource(LivingEntity entity) {
        var provider = entity.getCapability(CoreCapabilities.ASCENSION_ENTITY_DATA_PROVIDER_CAPABILITY);
        return provider == null ? null : provider.getData().getSource();
    }
}

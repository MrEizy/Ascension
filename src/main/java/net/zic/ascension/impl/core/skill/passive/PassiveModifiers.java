package net.zic.ascension.impl.core.skill.passive;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.minecraft.util.StringRepresentable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.zic.ascension.api.ascension.core.skill.castable.ActiveSkillCostDefinition;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.path.bonus.PathBonus;
import net.zic.ascension.api.ascension.core.path.bonus.PathBonusHolder;
import net.zic.ascension.api.ascension.core.projectile.NormalProjectileDefinition;
import net.zic.ascension.api.ascension.core.resource.ResourceModifiers;
import net.zic.ascension.api.ascension.core.runtime.BarrierDefinition;
import net.zic.ascension.api.ascension.core.skill.passive.PassiveModifier;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.api.ascension.value.ScaledValue;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.zenithlib.registry.RegistryHelper;
import net.zic.zenithlib.stats.Stat;

import net.zic.zenithlib.stats.ZenithStatHelper;
import net.zic.zenithlib.value_containers.typed.Modifier;
import net.zic.zenithlib.value_containers.typed.ModifierHolder;
import net.zic.zenithlib.value_containers.typed.ValueContainerCodecHelper;

import org.jspecify.annotations.NullMarked;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class PassiveModifiers {
    public static final Registry<CodecType<PassiveModifier>> REGISTRY = RegistryHelper.registry(
            AscensionCraft.MOD_ID,
            "passive_modifier_type"
    );
    private static final DeferredRegister<CodecType<PassiveModifier>> TYPES = DeferredRegister.create(
            REGISTRY,
            AscensionCraft.MOD_ID
    );

    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> STATS = register("stats", Stats.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> DEFENSE = register("defense", Defense.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> COMBAT = register("combat", Combat.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> QI_SHIELD = register("qi_shield", QiShield.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> RESOURCES = register("resources", Resources.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> PROJECTILES = register("projectiles", Projectiles.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> WEAPON_DAMAGE = register("weapon_damage", WeaponDamage.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> DUAL_WIELD = register("dual_wield", DualWield.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> MOVEMENT = register("movement", Movement.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> ATTRIBUTES = register("attributes", AttributeModifiers.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> QI_STEP = register("qi_step", QiStep.CODEC);

    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> MEDICINAL = register("medicinal", Medicinal.CODEC);
    public static final DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> ATTRIBUTES = register("attributes", AttributeMultipliers.CODEC);

    public record Medicinal(ScaledValue effectiveness, ScaledValue duration) implements PassiveModifier {
        public static final MapCodec<Medicinal> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ScaledValue.COMPACT_CODEC.optionalFieldOf("pill_effectiveness_multiplier", ScaledValue.constant(1.0D)).forGetter(Medicinal::effectiveness),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("pill_duration_multiplier", ScaledValue.constant(1.0D)).forGetter(Medicinal::duration)
        ).apply(instance, Medicinal::new));

        @Override
        public CodecType<PassiveModifier> getType() {
            return MEDICINAL.get();
        }
    }

    public record AttributeMultipliers(Map<Identifier, Double> multipliers) implements PassiveModifier {
        public static final MapCodec<AttributeMultipliers> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.unboundedMap(Identifier.CODEC, Codec.doubleRange(0.0D, 20.0D))
                        .fieldOf("multipliers").forGetter(AttributeMultipliers::multipliers)
        ).apply(instance, AttributeMultipliers::new));

        public AttributeMultipliers {
            multipliers = Map.copyOf(multipliers);
        }

        @Override
        public CodecType<PassiveModifier> getType() { return ATTRIBUTES.get(); }

        @Override
        public void apply(OriginSource source, Identifier skillId) {
            source.getAttachedEntities().forEach(entity -> applyToEntity(entity, skillId));
        }

        @Override
        public void remove(OriginSource source, Identifier skillId) {
            source.getAttachedEntities().forEach(entity -> removeFromEntity(entity, skillId));
        }

        @Override
        public void applyToEntity(LivingEntity entity, Identifier skillId) {
            multipliers.forEach((id, multiplier) -> {
                var attribute = net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.get(id).orElse(null);
                if (attribute == null || !Double.isFinite(multiplier)) return;
                var instance = entity.getAttribute(attribute);
                if (instance != null) instance.addOrUpdateTransientModifier(new AttributeModifier(
                        modifierId(skillId, id), multiplier - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            });
        }

        @Override
        public void removeFromEntity(LivingEntity entity, Identifier skillId) {
            multipliers.keySet().forEach(id -> {
                var attribute = net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.get(id).orElse(null);
                if (attribute == null) return;
                var instance = entity.getAttribute(attribute);
                if (instance != null) instance.removeModifier(modifierId(skillId, id));
            });
        }

        private static Identifier modifierId(Identifier skillId, Identifier attribute) {
            return Identifier.fromNamespaceAndPath(skillId.getNamespace(), "skill/" + skillId.getPath()
                    + "/attributes/" + attribute.getNamespace() + "/" + attribute.getPath());
        }
    }

    private PassiveModifiers() {
    }

    private static DeferredHolder<CodecType<PassiveModifier>, CodecType<PassiveModifier>> register(
            String name,
            MapCodec<? extends PassiveModifier> codec
    ) {
        return TYPES.register(name, () -> new CodecType<>(codec));
    }

    public static void register(IEventBus eventBus) {
        TYPES.register(eventBus);
    }

    @SubscribeEvent
    public static void registerRegistry(NewRegistryEvent event) {
        event.register(REGISTRY);
    }

    public record Stats(
            Map<Identifier, ModifierHolder<Double>> statModifiers,
            Map<PathBonus, ModifierHolder<Double>> pathBonusModifiers
    ) implements PassiveModifier {
        public static final MapCodec<Stats> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ValueContainerCodecHelper.containersCodec(Codec.DOUBLE).optionalFieldOf("stats", Map.of()).forGetter(Stats::statModifiers),
                PathBonusHolder.MODIFIER_CODEC.optionalFieldOf("path_bonuses", Map.of()).forGetter(Stats::pathBonusModifiers)
        ).apply(instance, Stats::new));

        public Stats {

            statModifiers = statModifiers == null ? Map.of() : Map.copyOf(statModifiers);
            pathBonusModifiers = pathBonusModifiers == null ? Map.of() : Map.copyOf(pathBonusModifiers);
        }

        @Override
        public CodecType<PassiveModifier> getType() {
            return STATS.get();
        }

        @Override
        public void apply(OriginSource source, Identifier skillId) {
            for (Map.Entry<Identifier, ModifierHolder<Double>> modifiers : statModifiers.entrySet()) {
                Stat stat = ZenithStatHelper.stat(modifiers.getKey());
                for (Modifier<Double> modifier : modifiers.getValue().flat()) {
                    source.addFlatStatModifier(stat, modifier);
                }
                for (Modifier<Double> modifier : modifiers.getValue().multiplier()) {
                    source.addMultiplierStatModifier(stat, modifier);
                }
            }
            for (Map.Entry<PathBonus, ModifierHolder<Double>> modifiers : pathBonusModifiers.entrySet()) {
                PathBonus bonus = modifiers.getKey();
                for (Modifier<Double> modifier : modifiers.getValue().flat()) {
                    AscensionOriginSourceHelper.addBonusFlatModifier(
                            source,
                            bonus.category(),
                            bonus.path(),
                            modifier
                    );
                }
                for (Modifier<Double> modifier : modifiers.getValue().multiplier()) {
                    AscensionOriginSourceHelper.addBonusMultiplierModifier(
                            source,
                            bonus.category(),
                            bonus.path(),
                            modifier
                    );
                }
            }
        }

        @Override
        public void remove(OriginSource source, Identifier skillId) {
            for (Map.Entry<Identifier, ModifierHolder<Double>> modifiers : statModifiers.entrySet()) {
                Stat stat = ZenithStatHelper.stat(modifiers.getKey());
                for (Modifier<Double> modifier : modifiers.getValue().flat()) {
                    source.removeStatModifier(stat, modifier.id());
                }
                for (Modifier<Double> modifier : modifiers.getValue().multiplier()) {
                    source.removeStatModifier(stat, modifier.id());
                }
            }
            for (Map.Entry<PathBonus, ModifierHolder<Double>> modifiers : pathBonusModifiers.entrySet()) {
                PathBonus bonus = modifiers.getKey();
                for (Modifier<Double> modifier : modifiers.getValue().flat()) {
                    AscensionOriginSourceHelper.removeBonusModifier(
                            source,
                            bonus.category(),
                            bonus.path(),
                            modifier.id()
                    );
                }
                for (Modifier<Double> modifier : modifiers.getValue().multiplier()) {
                    AscensionOriginSourceHelper.removeBonusModifier(
                            source,
                            bonus.category(),
                            bonus.path(),
                            modifier.id()
                    );
                }
            }
        }
    }
    public record Defense(
            ScaledValue flatReduction,
            ScaledValue percentageReduction,
            ScaledValue staggerResistance,
            BarrierDefinition.DamageFilter filter,
            ScaledValue dodgeChance,
            ScaledValue projectileDodgeBonus
    ) implements PassiveModifier {
        public static final MapCodec<Defense> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ScaledValue.COMPACT_CODEC.optionalFieldOf("flat_reduction", ScaledValue.constant(0.0D)).forGetter(Defense::flatReduction),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("percentage_reduction", ScaledValue.constant(0.0D)).forGetter(Defense::percentageReduction),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("stagger_resistance", ScaledValue.constant(0.0D)).forGetter(Defense::staggerResistance),
                BarrierDefinition.DamageFilter.CODEC.optionalFieldOf("filter", BarrierDefinition.DamageFilter.EMPTY).forGetter(Defense::filter),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("dodge_chance", ScaledValue.constant(0.0D)).forGetter(Defense::dodgeChance),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("projectile_dodge_bonus", ScaledValue.constant(0.0D)).forGetter(Defense::projectileDodgeBonus)
        ).apply(instance, Defense::new));

        public Defense(ScaledValue flatReduction, ScaledValue percentageReduction, ScaledValue staggerResistance,
                       BarrierDefinition.DamageFilter filter) {
            this(flatReduction, percentageReduction, staggerResistance, filter,
                    ScaledValue.constant(0.0D), ScaledValue.constant(0.0D));
        }

        @Override
        public CodecType<PassiveModifier> getType() {
            return DEFENSE.get();
        }
    }

    public record Combat(
            ScaledValue outgoingDamage,
            ScaledValue incomingDamage,
            ScaledValue lifesteal
    ) implements PassiveModifier {
        public static final MapCodec<Combat> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ScaledValue.COMPACT_CODEC.optionalFieldOf("outgoing_damage", ScaledValue.constant(0.0D)).forGetter(Combat::outgoingDamage),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("incoming_damage", ScaledValue.constant(0.0D)).forGetter(Combat::incomingDamage),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("lifesteal", ScaledValue.constant(0.0D)).forGetter(Combat::lifesteal)
        ).apply(instance, Combat::new));

        public Combat {
            outgoingDamage = outgoingDamage == null ? ScaledValue.constant(0.0D) : outgoingDamage;
            incomingDamage = incomingDamage == null ? ScaledValue.constant(0.0D) : incomingDamage;
            lifesteal = lifesteal == null ? ScaledValue.constant(0.0D) : lifesteal;
        }

        @Override
        public CodecType<PassiveModifier> getType() {
            return COMBAT.get();
        }
    }

    /**
     * Pays part of each matching hit with a resource instead of health, until it runs out: `share` of the damage (after
     * defences) is absorbed at `cost_per_damage` of `resource` per point. Used by the Qi Coatings, so the coated body takes hits
     * with its qi.
     */
    public record QiShield(
            ScaledValue share,
            ScaledValue costPerDamage,
            Identifier resource,
            BarrierDefinition.DamageFilter filter
    ) implements PassiveModifier {
        public static final MapCodec<QiShield> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ScaledValue.COMPACT_CODEC.fieldOf("share").forGetter(QiShield::share),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("cost_per_damage", ScaledValue.constant(1.0D)).forGetter(QiShield::costPerDamage),
                Identifier.CODEC.optionalFieldOf("resource", AscensionCraft.prefix("qi")).forGetter(QiShield::resource),
                BarrierDefinition.DamageFilter.CODEC.optionalFieldOf("filter", BarrierDefinition.DamageFilter.EMPTY).forGetter(QiShield::filter)
        ).apply(instance, QiShield::new));

        public QiShield {
            costPerDamage = costPerDamage == null ? ScaledValue.constant(1.0D) : costPerDamage;
            filter = filter == null ? BarrierDefinition.DamageFilter.EMPTY : filter;
        }

        @Override
        public CodecType<PassiveModifier> getType() {
            return QI_SHIELD.get();
        }
    }

    public record Resources(List<ResourceModifiers.Definition> modifiers) implements PassiveModifier {
        public static final MapCodec<Resources> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ResourceModifiers.Definition.CODEC.codec().listOf().optionalFieldOf("modifiers", List.of()).forGetter(Resources::modifiers)
        ).apply(instance, Resources::new));

        public Resources {
            modifiers = modifiers == null ? List.of() : List.copyOf(modifiers);
        }

        @Override
        public CodecType<PassiveModifier> getType() {
            return RESOURCES.get();
        }
    }

    public record Projectiles(List<NormalProjectileDefinition> profiles) implements PassiveModifier {
        public static final MapCodec<Projectiles> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                NormalProjectileDefinition.CODEC.listOf().optionalFieldOf("profiles", List.of()).forGetter(Projectiles::profiles)
        ).apply(instance, Projectiles::new));

        public Projectiles {
            profiles = profiles == null ? List.of() : List.copyOf(profiles);
        }

        @Override
        public CodecType<PassiveModifier> getType() {
            return PROJECTILES.get();
        }
    }

    /**
     * @param movementSpeedMultiplier walking speed multiplier, applied like the Speed effect (1.6 matches Speed III)
     */
    public record Movement(boolean allowFlight, double flightSpeedMultiplier, boolean noFallDamage, double movementSpeedMultiplier)
            implements PassiveModifier {
        public static final MapCodec<Movement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                com.mojang.serialization.Codec.BOOL.optionalFieldOf("allow_flight", false).forGetter(Movement::allowFlight),
                com.mojang.serialization.Codec.doubleRange(0.05D, 20.0D).optionalFieldOf("flight_speed_multiplier", 1.0D).forGetter(Movement::flightSpeedMultiplier),
                com.mojang.serialization.Codec.BOOL.optionalFieldOf("no_fall_damage", false).forGetter(Movement::noFallDamage),
                com.mojang.serialization.Codec.doubleRange(0.05D, 20.0D).optionalFieldOf("movement_speed_multiplier", 1.0D).forGetter(Movement::movementSpeedMultiplier)
        ).apply(instance, Movement::new));

        @Override
        public CodecType<PassiveModifier> getType() {
            return MOVEMENT.get();
        }

        @Override
        public void apply(OriginSource source, Identifier skillId) {
            source.getAttachedEntities().forEach(entity -> applyToEntity(entity, skillId));
        }

        @Override
        public void remove(OriginSource source, Identifier skillId) {
            source.getAttachedEntities().forEach(entity -> removeFromEntity(entity, skillId));
        }

        @Override
        public void applyToEntity(LivingEntity entity, Identifier skillId) {
            if (allowFlight) {
                applyModifier(entity.getAttribute(NeoForgeMod.CREATIVE_FLIGHT), modifierId(skillId, "flight"), 1.0D, AttributeModifier.Operation.ADD_VALUE);
            }
            if (flightSpeedMultiplier != 1.0D) {
                applyModifier(entity.getAttribute(Attributes.FLYING_SPEED), modifierId(skillId, "flight_speed"), flightSpeedMultiplier - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            }
            if (noFallDamage) {
                applyModifier(entity.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER), modifierId(skillId, "fall_damage"), -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            }
            if (movementSpeedMultiplier != 1.0D) {
                applyModifier(entity.getAttribute(Attributes.MOVEMENT_SPEED), modifierId(skillId, "movement_speed"), movementSpeedMultiplier - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            }
        }

        @Override
        public void removeFromEntity(LivingEntity entity, Identifier skillId) {
            removeModifier(entity.getAttribute(NeoForgeMod.CREATIVE_FLIGHT), modifierId(skillId, "flight"));
            removeModifier(entity.getAttribute(Attributes.FLYING_SPEED), modifierId(skillId, "flight_speed"));
            removeModifier(entity.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER), modifierId(skillId, "fall_damage"));
            removeModifier(entity.getAttribute(Attributes.MOVEMENT_SPEED), modifierId(skillId, "movement_speed"));
        }

        private static void applyModifier(AttributeInstance instance, Identifier id, double value, AttributeModifier.Operation operation) {
            if (instance != null) {
                instance.addOrUpdateTransientModifier(new AttributeModifier(id, value, operation));
            }
        }

        private static void removeModifier(AttributeInstance instance, Identifier id) {
            if (instance != null) {
                instance.removeModifier(id);
            }
        }

        private static Identifier modifierId(Identifier skillId, String suffix) {
            return Identifier.fromNamespaceAndPath(skillId.getNamespace(), "skill/" + skillId.getPath() + "/movement/" + suffix);
        }
    }

    /**
     * {@code ascension:attributes}: plain attribute modifiers on the entity while the passive is active, for attributes no
     * other modifier covers (the regen rates, jump strength). Each entry gets its own modifier id from the skill id and its
     * index, so several entries may name the same attribute. Meditation uses it to double qi and health regen and to stop
     * the player moving.
     *
     * @param modifiers the attribute modifiers
     */
    public record AttributeModifiers(List<Entry> modifiers) implements PassiveModifier {
        public static final MapCodec<AttributeModifiers> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Entry.CODEC.listOf().optionalFieldOf("modifiers", List.of()).forGetter(AttributeModifiers::modifiers)
        ).apply(instance, AttributeModifiers::new));

        public AttributeModifiers {
            modifiers = modifiers == null ? List.of() : List.copyOf(modifiers);
        }

        @Override
        public CodecType<PassiveModifier> getType() {
            return ATTRIBUTES.get();
        }

        @Override
        public void apply(OriginSource source, Identifier skillId) {
            for (LivingEntity entity : source.getAttachedEntities()) {
                applyToEntity(entity, skillId);
            }
        }

        @Override
        public void remove(OriginSource source, Identifier skillId) {
            for (LivingEntity entity : source.getAttachedEntities()) {
                removeFromEntity(entity, skillId);
            }
        }

        @Override
        public void applyToEntity(LivingEntity entity, Identifier skillId) {
            for (int i = 0; i < modifiers.size(); i++) {
                Entry entry = modifiers.get(i);
                AttributeInstance instance = entity.getAttribute(entry.attribute());
                if (instance != null) {
                    instance.addOrUpdateTransientModifier(new AttributeModifier(modifierId(skillId, i), entry.amount(), entry.operation()));
                }
            }
        }

        @Override
        public void removeFromEntity(LivingEntity entity, Identifier skillId) {
            for (int i = 0; i < modifiers.size(); i++) {
                AttributeInstance instance = entity.getAttribute(modifiers.get(i).attribute());
                if (instance != null) {
                    instance.removeModifier(modifierId(skillId, i));
                }
            }
        }

        private static Identifier modifierId(Identifier skillId, int index) {
            return Identifier.fromNamespaceAndPath(skillId.getNamespace(), "skill/" + skillId.getPath() + "/attribute/" + index);
        }

        /**
         * One attribute modifier.
         *
         * @param attribute the attribute, e.g. {@code ascension:qi_regen_rate} or {@code minecraft:movement_speed}
         * @param operation {@code add_value} (default), {@code add_multiplied_base} or {@code add_multiplied_total}, where 1.0
         *                  doubles the value and -1.0 brings it to zero
         * @param amount    the modifier's amount
         */
        public record Entry(Holder<Attribute> attribute, AttributeModifier.Operation operation, double amount) {
            public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Attribute.CODEC.fieldOf("attribute").forGetter(Entry::attribute),
                    AttributeModifier.Operation.CODEC.optionalFieldOf("operation", AttributeModifier.Operation.ADD_VALUE).forGetter(Entry::operation),
                    Codec.DOUBLE.fieldOf("amount").forGetter(Entry::amount)
            ).apply(instance, Entry::new));
        }
    }

    /**
     * Qi Steps: qi plates form under the player's steps in mid-air, so they can run on through the air (QiStepService on
     * the server, QiStepClient on the player's own client). Each plate costs qi; jumping up off one costs more, and standing
     * still on one costs most and only lasts hoverTicks. Strain caps how long one trip through the air lasts whatever qi is
     * left: steps add 1, jumps and hovering more, and at maxStrain no plates form until the player touches ground again.
     *
     * @param stepCost     qi per plate stepped on while running
     * @param jumpCost     qi to jump up off a plate
     * @param hoverCost    qi per QiStepService.HOVER_CHARGE_TICKS standing still on a plate
     * @param hoverTicks   ticks the player can stand still in the air per trip
     * @param maxStrain    strain at which plates stop forming until the player lands
     * @param jumpStrain   strain one jump adds
     * @param hoverStrain  strain each hover charge adds
     * @param stepDistance blocks run per plate
     * @param stepCosts    what a plate stepped on costs, in the skill cost format (any resources, stat-scaled); empty for just
     *                     stepCost in qi
     * @param jumpCosts    the same for a jump, falling back to jumpCost in qi
     * @param hoverCosts   the same for a hover charge, falling back to hoverCost in qi
     * @param pausesStaminaRegen whether stamina stops regenerating while the player is in the air on a trip (from their first
     *                     plate until they land), even standing still on a plate; its usual delay starts once they land
     */
    public record QiStep(double stepCost, double jumpCost, double hoverCost, int hoverTicks, double maxStrain, double jumpStrain,
                            double hoverStrain, double stepDistance, List<ActiveSkillCostDefinition> stepCosts,
                            List<ActiveSkillCostDefinition> jumpCosts, List<ActiveSkillCostDefinition> hoverCosts,
                            boolean pausesStaminaRegen)
            implements PassiveModifier {
        public static final MapCodec<QiStep> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.doubleRange(0.0D, 1000.0D).optionalFieldOf("step_cost", 1.0D).forGetter(QiStep::stepCost),
                Codec.doubleRange(0.0D, 1000.0D).optionalFieldOf("jump_cost", 6.0D).forGetter(QiStep::jumpCost),
                Codec.doubleRange(0.0D, 1000.0D).optionalFieldOf("hover_cost", 2.0D).forGetter(QiStep::hoverCost),
                Codec.intRange(0, 1200).optionalFieldOf("hover_ticks", 30).forGetter(QiStep::hoverTicks),
                Codec.doubleRange(1.0D, 1000.0D).optionalFieldOf("max_strain", 12.0D).forGetter(QiStep::maxStrain),
                Codec.doubleRange(0.0D, 1000.0D).optionalFieldOf("jump_strain", 4.0D).forGetter(QiStep::jumpStrain),
                Codec.doubleRange(0.0D, 1000.0D).optionalFieldOf("hover_strain", 1.0D).forGetter(QiStep::hoverStrain),
                Codec.doubleRange(0.2D, 10.0D).optionalFieldOf("step_distance", 0.8D).forGetter(QiStep::stepDistance),
                ActiveSkillCostDefinition.LIST_CODEC.optionalFieldOf("step_costs", List.of()).forGetter(QiStep::stepCosts),
                ActiveSkillCostDefinition.LIST_CODEC.optionalFieldOf("jump_costs", List.of()).forGetter(QiStep::jumpCosts),
                ActiveSkillCostDefinition.LIST_CODEC.optionalFieldOf("hover_costs", List.of()).forGetter(QiStep::hoverCosts),
                Codec.BOOL.optionalFieldOf("pauses_stamina_regen", true).forGetter(QiStep::pausesStaminaRegen)
        ).apply(instance, QiStep::new));

        @Override
        public CodecType<PassiveModifier> getType() {
            return QI_STEP.get();
        }

        @Override
        public void apply(OriginSource source, Identifier skillId) {
            source.getAttachedEntities().forEach(entity -> applyToEntity(entity, skillId));
        }

        @Override
        public void remove(OriginSource source, Identifier skillId) {
            source.getAttachedEntities().forEach(entity -> removeFromEntity(entity, skillId));
        }

        @Override
        public void applyToEntity(LivingEntity entity, Identifier skillId) {
            QiStepService.enable(entity, this, skillId);
        }

        @Override
        public void removeFromEntity(LivingEntity entity, Identifier skillId) {
            QiStepService.disable(entity);
        }
    }

    public record WeaponDamage(
            Optional<Identifier> weaponTag,
            Match match,
            ScaledValue multiplier
    ) implements PassiveModifier {
        public static final MapCodec<WeaponDamage> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.optionalFieldOf("weapon_tag").forGetter(WeaponDamage::weaponTag),
                Match.CODEC.optionalFieldOf("match", Match.HELD_WEAPON).forGetter(WeaponDamage::match),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("multiplier", ScaledValue.constant(1.0D)).forGetter(WeaponDamage::multiplier)
        ).apply(instance, WeaponDamage::new));

        public WeaponDamage {
            weaponTag = weaponTag == null ? Optional.empty() : weaponTag;
            match = match == null ? Match.HELD_WEAPON : match;
            multiplier = multiplier == null ? ScaledValue.constant(1.0D) : multiplier;
        }

        @Override
        public CodecType<PassiveModifier> getType() {
            return WEAPON_DAMAGE.get();
        }

        @NullMarked
        public enum Match implements StringRepresentable {
            HELD_WEAPON("held_weapon"),
            EMPTY_HAND_OR_TAG("empty_hand_or_tag"),
            ARROW("arrow"),
            TRIDENT("trident");

            public static final com.mojang.serialization.Codec<Match> CODEC = StringRepresentable.fromEnum(Match::values);
            private final String name;

            Match(String name) {
                this.name = name;
            }

            @Override
            public String getSerializedName() {
                return name;
            }
        }
    }

    public record DualWield(List<Weapon> weapons) implements PassiveModifier {
        public static final MapCodec<DualWield> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Weapon.CODEC.listOf().fieldOf("weapons").forGetter(DualWield::weapons)
        ).apply(instance, DualWield::new));

        public record Weapon(Optional<Identifier> tag, boolean emptyHand, Optional<Identifier> path) {
            public static final Codec<Weapon> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Identifier.CODEC.optionalFieldOf("tag").forGetter(Weapon::tag),
                    Codec.BOOL.optionalFieldOf("empty_hand", false).forGetter(Weapon::emptyHand),
                    Identifier.CODEC.optionalFieldOf("path").forGetter(Weapon::path)
            ).apply(instance, Weapon::new));
        }

        @Override
        public CodecType<PassiveModifier> getType() {
            return DUAL_WIELD.get();
        }
    }
}
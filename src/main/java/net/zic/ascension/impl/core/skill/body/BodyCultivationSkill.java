package net.zic.ascension.impl.core.skill.body;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.zic.ascension.AscensionCraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.zic.ascension.api.ascension.core.resource.ResourceTransactionRequest;
import net.zic.ascension.api.ascension.core.skill.SkillData;
import net.zic.ascension.api.ascension.core.skill.SkillInstance;
import net.zic.ascension.api.ascension.core.skill.castable.CastData;
import net.zic.ascension.api.ascension.core.skill.castable.CastableSkill;
import net.zic.ascension.api.ascension.core.skill.castable.CastingSkillInstance;
import net.zic.ascension.api.ascension.core.skill.castable.EquipSkillData;
import net.zic.ascension.api.ascension.core.skill.castable.data.CastResult;
import net.zic.ascension.api.ascension.core.skill.castable.data.CastStatus;
import net.zic.ascension.api.ascension.core.skill.mode.ManualDefinition;
import net.zic.ascension.api.ascension.core.skill.mode.ManualSkill;
import net.zic.ascension.api.ascension.core.skill.toggleable.ToggleableSkill;
import net.zic.ascension.api.ascension.datapack.skill.SkillType;
import net.zic.ascension.api.ascension.value.ScaledValue;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SerializerHandler;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SyncHandler;
import net.zic.ascension.impl.core.skill.mode.ManualModeService;
import net.zic.ascension.impl.core.skill.passive.PassiveSkillService;
import net.zic.ascension.impl.datapack.skill.AscensionSkillTypes;
import net.zic.zenithlib.common.ZenithAttachments;

import java.util.List;
import java.util.Optional;

/**
 * A body cultivation manual: turns stimuli (damage taken, attacking, moving) into tempering and tempering into path progress
 * while enabled (BodyCultivationSkillService runs it). It is also a cultivation manual, so it sits in a hotbar slot with an
 * always-on {@code effect} and a mode wheel; pressing it with the Tempering mode picked (its body mode set) toggles tempering on and off.
 */
public final class BodyCultivationSkill implements ToggleableSkill<BodyCultivationSkill.Data>,
        CastableSkill<BodyCultivationSkill.Data, BodyCultivationSkill.CastState, EquipSkillData.Empty>, ManualSkill {
    private static final SyncHandler<Data> SYNC_HANDLER = new DataSyncHandler();
    //a short cooldown so a held key doesn't flip tempering every tick
    private static final int TOGGLE_COOLDOWN_TICKS = 10;
    private static final Identifier BODY_MODE_SET = AscensionCraft.prefix("body");

    private final Component name;
    private final Component description;
    private final List<Identifier> paths;
    private final int priority;
    private final boolean enabledByDefault;
    private final SerializerHandler<Data> serializerHandler;
    private final List<Stimulus> stimuli;
    private final ScaledValue maximumTempering;
    private final Conversion conversion;
    private final List<Multiplier> multipliers;
    private final ManualDefinition manual;

    public BodyCultivationSkill(
            Component name,
            Component description,
            List<Identifier> paths,
            int priority,
            boolean enabledByDefault,
            List<Stimulus> stimuli,
            ScaledValue maximumTempering,
            Conversion conversion,
            List<Multiplier> multipliers,
            ManualDefinition manual
    ) {
        this.name = name;
        this.description = description;
        this.paths = paths.stream().distinct().toList();
        this.priority = priority;
        this.enabledByDefault = enabledByDefault;
        this.serializerHandler = new DataSerializerHandler(enabledByDefault);
        this.stimuli = stimuli == null ? List.of() : List.copyOf(stimuli);
        this.maximumTempering = maximumTempering == null
                ? ScaledValue.constant(100.0D)
                : maximumTempering;
        this.conversion = conversion == null ? Conversion.DEFAULT : conversion;
        this.multipliers = multipliers == null ? List.of() : List.copyOf(multipliers);
        this.manual = manual == null ? ManualDefinition.EMPTY : manual;
    }

    @Override
    public Identifier defaultModeSet() {
        return BODY_MODE_SET;
    }

    @Override
    public ManualDefinition manual() {
        return manual;
    }

    @Override
    public Optional<Identifier> manualPath() {
        //the mode wheel and slot redirect follow one path, the first listed
        return Optional.of(path());
    }

    public BodyCultivationSkill(Component name, Component description, Identifier path, int priority,
                                boolean enabledByDefault, List<Stimulus> stimuli, ScaledValue maximumTempering,
                                Conversion conversion, List<Multiplier> multipliers) {
        this(name, description, List.of(path), priority, enabledByDefault, stimuli, maximumTempering, conversion, multipliers,
                ManualDefinition.EMPTY);
    }

    public Identifier path() {
        return paths.getFirst();
    }

    public List<Identifier> paths() {
        return paths;
    }

    public int priority() {
        return priority;
    }

    public boolean enabledByDefault() {
        return enabledByDefault;
    }

    public List<Stimulus> stimuli() {
        return stimuli;
    }

    public ScaledValue maximumTempering() {
        return maximumTempering;
    }

    public Conversion conversion() {
        return conversion;
    }

    public List<Multiplier> multipliers() {
        return multipliers;
    }

    @Override
    public SkillType getType() {
        return AscensionSkillTypes.BODY_CULTIVATION_SKILL_TYPE.get();
    }

    @Override
    public Component getName() {
        return name;
    }

    @Override
    public Component getDescription() {
        return description;
    }

    @Override
    public void onAdded(OriginSource source, SkillInstance<Data> instance) {
        ManualModeService.onManualAdded(source, instance.getSkillId(), this);
    }

    @Override
    public void onRemoved(OriginSource source, SkillInstance<Data> instance) {
        ManualModeService.onManualRemoved(source, instance.getSkillId(), this);
    }

    @Override
    public void applyToEntity(LivingEntity entity, SkillInstance<Data> instance) {
        manual.applyEffectToEntity(entity, instance.getSkillId());
    }

    @Override
    public void removeFromEntity(LivingEntity entity, SkillInstance<Data> instance) {
        manual.removeEffectFromEntity(entity, instance.getSkillId());
    }

    //the effect is always on, so switching tempering on or off must not add or take it away
    @Override
    public void applyEnabledToEntity(LivingEntity entity, SkillInstance<Data> instance) {
    }

    @Override
    public void removeEnabledFromEntity(LivingEntity entity, SkillInstance<Data> instance) {
    }

    //──Hotbar────────────────────────────────────────────────────────

    @Override
    public EquipSkillData.Empty newEquipData(RegistryAccess access) {
        return EquipSkillData.Empty.INSTANCE;
    }

    @Override
    public SerializerHandler<EquipSkillData.Empty> equipSerializerHandler() {
        return EquipSkillData.Empty.SERIALIZER_HANDLER;
    }

    @Override
    public SyncHandler<EquipSkillData.Empty> equipSyncHandler() {
        return EquipSkillData.Empty.SYNC_HANDLER;
    }

    @Override
    public CastState newCastData(RegistryAccess access) {
        return CastState.INSTANCE;
    }

    @Override
    public SyncHandler<CastState> castSyncHandler() {
        return CastState.SYNC_HANDLER;
    }

    @Override
    public CastResult tryCast(CastingSkillInstance<Data, CastState, EquipSkillData.Empty> instance) {
        return instance.getCaster().getData(ZenithAttachments.COOLDOWN_HANDLER).isOnCooldown(instance.getSkillId())
                ? CastResult.fail()
                : CastResult.success();
    }

    //the Cultivation mode of a body manual: one press switches tempering on or off
    @Override
    public void startCast(CastingSkillInstance<Data, CastState, EquipSkillData.Empty> instance) {
        LivingEntity caster = instance.getCaster();
        if (caster.level() instanceof ServerLevel) {
            PassiveSkillService.setEnabled(caster, instance.getSkillId(), null);
            caster.getData(ZenithAttachments.COOLDOWN_HANDLER).addCooldown(instance.getSkillId(), TOGGLE_COOLDOWN_TICKS);
        }
        instance.end(CastStatus.Reason.COMPLETED);
    }

    @Override
    public void tickCast(CastingSkillInstance<Data, CastState, EquipSkillData.Empty> instance) {
    }

    @Override
    public void endCast(CastingSkillInstance<Data, CastState, EquipSkillData.Empty> instance) {
    }

    @Override
    public boolean isEnabled(Data data) {
        return data != null && data.enabled();
    }

    @Override
    public void setEnabled(Data data, boolean enabled) {
        data.setEnabled(enabled);
    }

    @Override
    public void onEnabled(OriginSource source, SkillInstance<Data> instance) {
    }

    @Override
    public void onDisabled(OriginSource source, SkillInstance<Data> instance) {
    }

    @Override
    public Data newData(RegistryAccess access) {
        return new Data(0.0D, enabledByDefault);
    }

    @Override
    public SerializerHandler<Data> serializerHandler() {
        return serializerHandler;
    }

    @Override
    public SyncHandler<Data> syncHandler() {
        return SYNC_HANDLER;
    }

    //a body manual's cast is a single press, it keeps no state
    public static final class CastState implements CastData {
        public static final CastState INSTANCE = new CastState();
        public static final SyncHandler<CastState> SYNC_HANDLER = new SyncHandler.UnitSyncHandler<>();

        private CastState() {
        }
    }

    public record Stimulus(
            ResourceTransactionRequest.SourceSelector source,
            ScaledValue gain
    ) {
        public static final Codec<Stimulus> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceTransactionRequest.SourceSelector.CODEC.codec().optionalFieldOf("source", ResourceTransactionRequest.SourceSelector.any()).forGetter(Stimulus::source),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("gain", ScaledValue.constant(1.0D)).forGetter(Stimulus::gain)
        ).apply(instance, Stimulus::new));

        public Stimulus {
            source = source == null ? ResourceTransactionRequest.SourceSelector.any() : source;
            gain = gain == null ? ScaledValue.constant(1.0D) : gain;
        }
    }

    public record Multiplier(
            ResourceTransactionRequest.SourceSelector source,
            StateCondition condition,
            ScaledValue multiplier
    ) {
        public static final Codec<Multiplier> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceTransactionRequest.SourceSelector.CODEC.codec().optionalFieldOf("source", ResourceTransactionRequest.SourceSelector.any()).forGetter(Multiplier::source),
                StateCondition.CODEC.optionalFieldOf("condition", StateCondition.ANY).forGetter(Multiplier::condition),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("multiplier", ScaledValue.constant(1.0D)).forGetter(Multiplier::multiplier)
        ).apply(instance, Multiplier::new));

        public Multiplier {
            source = source == null ? ResourceTransactionRequest.SourceSelector.any() : source;
            condition = condition == null ? StateCondition.ANY : condition;
            multiplier = multiplier == null ? ScaledValue.constant(1.0D) : multiplier;
        }
    }

    public record StateCondition(
            boolean unarmored,
            Optional<Integer> minimumArmorPieces,
            Optional<Integer> maximumArmorPieces,
            Optional<Identifier> effect,
            int minimumEffectAmplifier,
            Optional<Double> minimumHealthFraction,
            Optional<Double> maximumHealthFraction,
            Optional<Boolean> onFire,
            Optional<Boolean> inWater,
            Optional<Boolean> sprinting,
            Optional<Boolean> swimming,
            boolean negate
    ) {
        public static final StateCondition ANY = new StateCondition(
                false,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                0,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                false
        );

        public static final Codec<StateCondition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.BOOL.optionalFieldOf("unarmored", false).forGetter(StateCondition::unarmored),
                Codec.intRange(0, 4).optionalFieldOf("minimum_armor_pieces").forGetter(StateCondition::minimumArmorPieces),
                Codec.intRange(0, 4).optionalFieldOf("maximum_armor_pieces").forGetter(StateCondition::maximumArmorPieces),
                Identifier.CODEC.optionalFieldOf("effect").forGetter(StateCondition::effect),
                Codec.intRange(0, 255).optionalFieldOf("minimum_effect_amplifier", 0).forGetter(StateCondition::minimumEffectAmplifier),
                Codec.doubleRange(0.0D, 1.0D).optionalFieldOf("minimum_health_fraction").forGetter(StateCondition::minimumHealthFraction),
                Codec.doubleRange(0.0D, 1.0D).optionalFieldOf("maximum_health_fraction").forGetter(StateCondition::maximumHealthFraction),
                Codec.BOOL.optionalFieldOf("on_fire").forGetter(StateCondition::onFire),
                Codec.BOOL.optionalFieldOf("in_water").forGetter(StateCondition::inWater),
                Codec.BOOL.optionalFieldOf("sprinting").forGetter(StateCondition::sprinting),
                Codec.BOOL.optionalFieldOf("swimming").forGetter(StateCondition::swimming),
                Codec.BOOL.optionalFieldOf("negate", false).forGetter(StateCondition::negate)
        ).apply(instance, StateCondition::new));

        public StateCondition {
            minimumArmorPieces = minimumArmorPieces == null ? Optional.empty() : minimumArmorPieces;
            maximumArmorPieces = maximumArmorPieces == null ? Optional.empty() : maximumArmorPieces;
            effect = effect == null ? Optional.empty() : effect;
            minimumEffectAmplifier = Math.max(0, minimumEffectAmplifier);
            minimumHealthFraction = minimumHealthFraction == null ? Optional.empty() : minimumHealthFraction;
            maximumHealthFraction = maximumHealthFraction == null ? Optional.empty() : maximumHealthFraction;
            onFire = onFire == null ? Optional.empty() : onFire;
            inWater = inWater == null ? Optional.empty() : inWater;
            sprinting = sprinting == null ? Optional.empty() : sprinting;
            swimming = swimming == null ? Optional.empty() : swimming;
        }

        public boolean matches(LivingEntity entity) {
            if (entity == null) {
                return false;
            }

            final int armorPieces = countArmorPieces(entity);

            boolean result = (!unarmored || armorPieces == 0)
                    && minimumArmorPieces
                    .map(minimum -> armorPieces >= minimum)
                    .orElse(true)
                    && maximumArmorPieces
                    .map(maximum -> armorPieces <= maximum)
                    .orElse(true)
                    && matchesEffect(entity)
                    && matchesHealth(entity)
                    && onFire
                    .map(expected -> entity.isOnFire() == expected)
                    .orElse(true)
                    && inWater
                    .map(expected -> entity.isInWater() == expected)
                    .orElse(true)
                    && sprinting
                    .map(expected -> entity.isSprinting() == expected)
                    .orElse(true)
                    && swimming
                    .map(expected -> entity.isSwimming() == expected)
                    .orElse(true);

            return negate ? !result : result;
        }

        private static int countArmorPieces(LivingEntity entity) {
            int count = 0;

            if (!entity.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                count++;
            }

            if (!entity.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
                count++;
            }

            if (!entity.getItemBySlot(EquipmentSlot.LEGS).isEmpty()) {
                count++;
            }

            if (!entity.getItemBySlot(EquipmentSlot.FEET).isEmpty()) {
                count++;
            }

            return count;
        }

        private boolean matchesEffect(LivingEntity entity) {
            if (effect.isEmpty()) {
                return true;
            }

            Identifier expected = effect.get();

            for (MobEffectInstance instance : entity.getActiveEffects()) {
                boolean matches = instance.getEffect()
                        .unwrapKey()
                        .map(key -> expected.equals(key.identifier()))
                        .orElse(false);

                if (matches && instance.getAmplifier() >= minimumEffectAmplifier) {
                    return true;
                }
            }

            return false;
        }

        private boolean matchesHealth(LivingEntity entity) {
            double maximum = Math.max(
                    1.0E-9D,
                    entity.getMaxHealth()
            );

            double fraction = Math.clamp(
                    entity.getHealth() / maximum,
                    0.0D,
                    1.0D
            );

            return minimumHealthFraction
                    .map(minimum -> fraction >= minimum)
                    .orElse(true)
                    && maximumHealthFraction
                    .map(maximumFraction -> fraction <= maximumFraction)
                    .orElse(true);
        }
    }

    public record Conversion(
            ScaledValue rate,
            ScaledValue progressPerTempering,
            int interval,
            List<ResourceCost> costs
    ) {
        public static final Conversion DEFAULT = new Conversion(
                ScaledValue.constant(1.0D),
                ScaledValue.constant(1.0D),
                1,
                List.of()
        );

        public static final Codec<Conversion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ScaledValue.COMPACT_CODEC.optionalFieldOf("rate", ScaledValue.constant(1.0D)).forGetter(Conversion::rate),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("progress_per_tempering", ScaledValue.constant(1.0D)).forGetter(Conversion::progressPerTempering),
                Codec.intRange(1, 1200).optionalFieldOf("interval", 1).forGetter(Conversion::interval),
                ResourceCost.CODEC.listOf().fieldOf("costs").forGetter(Conversion::costs)
        ).apply(instance, Conversion::new));

        public Conversion {
            rate = rate == null ? ScaledValue.constant(1.0D) : rate;
            progressPerTempering = progressPerTempering == null ? ScaledValue.constant(1.0D) : progressPerTempering;
            interval = Math.max(1, interval);
            costs = costs == null ? List.of() : List.copyOf(costs);
        }
    }

    /**
     * One resource charged per tempering converted.
     *
     * @param resource          the resource to consume
     * @param amount            how much is consumed per point of tempering converted
     * @param pausesRegeneration whether paying it restarts the resource's regen delay (as sprinting does). Off by
     *                          default, since conversion pays every few ticks and would otherwise stop regen entirely
     */
    public record ResourceCost(Identifier resource, ScaledValue amount, boolean pausesRegeneration) {
        public static final Codec<ResourceCost> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("resource").forGetter(ResourceCost::resource),
                ScaledValue.COMPACT_CODEC.fieldOf("amount").forGetter(ResourceCost::amount),
                Codec.BOOL.optionalFieldOf("pauses_regeneration", false).forGetter(ResourceCost::pausesRegeneration)
        ).apply(instance, ResourceCost::new));

        public ResourceCost {
            amount = amount == null ? ScaledValue.constant(0.0D) : amount;
        }
    }

    public static final class Data implements SkillData {
        private double tempering;
        private boolean enabled;
        private boolean dirty;

        public Data(double tempering, boolean enabled) {
            this.tempering = sanitize(tempering);
            this.enabled = enabled;
        }

        public boolean enabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            if (this.enabled == enabled) {
                return;
            }
            this.enabled = enabled;
            this.dirty = true;
        }

        public double tempering() {
            return tempering;
        }

        public void setTempering(double tempering) {
            double resolved = sanitize(tempering);

            if (Math.abs(this.tempering - resolved) <= 1.0E-9D) {
                return;
            }

            this.tempering = resolved;
            this.dirty = true;
        }

        public boolean consumeDirty() {
            boolean value = dirty;
            dirty = false;
            return value;
        }

        private static double sanitize(double value) {
            return Double.isFinite(value) ? Math.max(0.0D, value) : 0.0D;
        }
    }

    private record DataSerializerHandler(boolean defaultEnabled) implements SerializerHandler<Data> {
        @Override
        public Data read(ValueInput input, RegistryAccess access) {
            return new Data(input.getDoubleOr("tempering", 0.0D), input.getBooleanOr("enabled", defaultEnabled));
        }

        @Override
        public void write(Data data, ValueOutput output, RegistryAccess access) {
            output.putDouble("tempering", data.tempering);
            output.putBoolean("enabled", data.enabled);
        }
    }

    private static final class DataSyncHandler implements SyncHandler<Data> {
        @Override
        public void decode(Data data, ByteBuf buf, RegistryAccess access) {
            data.tempering = Data.sanitize(buf.readDouble());
            data.enabled = buf.readBoolean();
        }

        @Override
        public void encode(Data data, ByteBuf buf, RegistryAccess access) {
            buf.writeDouble(data.tempering);
            buf.writeBoolean(data.enabled);
        }
    }
}

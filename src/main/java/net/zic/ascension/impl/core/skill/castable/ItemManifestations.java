package net.zic.ascension.impl.core.skill.castable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.skill.castable.SkillCondition;
import net.zic.ascension.api.ascension.core.skill.castable.action.ActionSubject;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.api.ascension.value.ScaledValue;
import net.zic.ascension.impl.datapack.skill.AscensionSkillActionTypes;
import net.zic.ascension.impl.datapack.skill.AscensionSkillConditionTypes;
import net.zic.ascension.impl.value.source.AscensionScaledValueSourceTypes;
import net.zic.ascension.impl.value.source.ScaledValueSources;

import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class ItemManifestations {
    private static final String KEY = "ascension_manifestation";
    private static final String OWNER = "ascension_manifestation_owner";
    private static final String EXPIRY = "ascension_manifestation_expiry";
    private static final String PATH = "ascension_manifestation_path";
    private static final String PROJECTILE_BONUS = "ascension_manifestation_projectile_bonus";

    private ItemManifestations() {
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    private static boolean marked(ItemStack stack) {
        return !data(stack).getStringOr(KEY, "").isEmpty();
    }

    private static long now(ServerPlayer player) {
        return player.level().getServer().overworld().getGameTime();
    }

    private static boolean valid(ServerPlayer player, ItemStack stack) {
        CompoundTag tag = data(stack);
        return player.isAlive() && tag.getStringOr(OWNER, "").equals(player.getUUID().toString())
                && tag.getLongOr(EXPIRY, 0L) > now(player);
    }

    private static boolean matches(ServerPlayer player, ItemStack stack, Identifier id) {
        return data(stack).getStringOr(KEY, "").equals(id.toString()) && valid(player, stack);
    }

    public static double projectileBonus(ServerPlayer player, ItemStack weapon) {
        if (weapon == null || !marked(weapon)) return 0.0D;
        CompoundTag tag = data(weapon);
        if (!tag.getStringOr(OWNER, "").equals(player.getUUID().toString())) return 0.0D;
        double bonus = tag.getDoubleOr(PROJECTILE_BONUS, 0.0D);
        return Double.isFinite(bonus) ? Math.max(0.0D, bonus) : 0.0D;
    }

    public record HeldPathRealmMultiplier(Identifier id, Optional<Identifier> fallbackPath,
                                          double bonusPerMajorRealm, double bonusPerMinorRealm, double maximumBonus) implements ScaledValue.Source {
        public static final MapCodec<HeldPathRealmMultiplier> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(HeldPathRealmMultiplier::id),
                Identifier.CODEC.optionalFieldOf("fallback_path").forGetter(HeldPathRealmMultiplier::fallbackPath),
                Codec.DOUBLE.optionalFieldOf("bonus_per_major_realm", 0.0D).forGetter(HeldPathRealmMultiplier::bonusPerMajorRealm),
                Codec.DOUBLE.optionalFieldOf("bonus_per_minor_realm", 0.0D).forGetter(HeldPathRealmMultiplier::bonusPerMinorRealm),
                Codec.DOUBLE.optionalFieldOf("maximum_bonus", Double.MAX_VALUE).forGetter(HeldPathRealmMultiplier::maximumBonus)
        ).apply(i, HeldPathRealmMultiplier::new));

        @Override
        public CodecType<ScaledValue.Source> getType() { return AscensionScaledValueSourceTypes.HELD_MANIFESTATION_PATH_REALM_MULTIPLIER.get(); }

        @Override
        public double resolve(ScaledValue.Context context) {
            if (!(context.sourceEntity() instanceof ServerPlayer player) || !matches(player, player.getMainHandItem(), id)) return 1.0D;
            String storedPath = data(player.getMainHandItem()).getStringOr(PATH, "");
            Identifier path = storedPath.isEmpty() ? fallbackPath.orElse(null) : Identifier.tryParse(storedPath);
            return path == null ? 1.0D : new ScaledValueSources.PathRealmMultiplier(path, 0.0D,
                    bonusPerMajorRealm, bonusPerMinorRealm, maximumBonus).resolve(context);
        }
    }

    public record ScaledModifier(Identifier attribute, Identifier id, ScaledValue amount) {
        public static final MapCodec<ScaledModifier> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Identifier.CODEC.fieldOf("attribute").forGetter(ScaledModifier::attribute),
                Identifier.CODEC.fieldOf("id").forGetter(ScaledModifier::id),
                ScaledValue.COMPACT_CODEC.fieldOf("amount").forGetter(ScaledModifier::amount)
        ).apply(i, ScaledModifier::new));

        public void apply(ItemStack stack, SkillActionContext context) {
            var attributeHolder = BuiltInRegistries.ATTRIBUTE.get(attribute).orElse(null);
            if (attributeHolder == null) return;
            double value = amount.resolve(context.scaledValueContext());
            if (!Double.isFinite(value) || value == 0.0D) return;
            var builder = ItemAttributeModifiers.builder();
            for (var entry : stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
                if (entry.attribute().equals(attributeHolder) && entry.modifier().id().equals(id)) continue;
                builder.add(entry.attribute(), entry.modifier(), entry.slot());
            }
            builder.add(attributeHolder, new AttributeModifier(id, value, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
        }
    }

    public record ScaledEnchantment(Identifier enchantment, ScaledValue level) {
        public static final MapCodec<ScaledEnchantment> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Identifier.CODEC.fieldOf("enchantment").forGetter(ScaledEnchantment::enchantment),
                ScaledValue.COMPACT_CODEC.fieldOf("level").forGetter(ScaledEnchantment::level)
        ).apply(i, ScaledEnchantment::new));

        public void apply(ItemStack stack, SkillActionContext context) {
            var holder = context.level().registryAccess().lookup(Registries.ENCHANTMENT)
                    .flatMap(registry -> registry.get(ResourceKey.create(Registries.ENCHANTMENT, enchantment)))
                    .orElse(null);
            if (holder == null) return;
            int value = (int) Math.clamp(Math.round(level.resolve(context.scaledValueContext())), 0L, 255L);
            EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(holder, value));
        }
    }

    public record Variant(SkillCondition condition, ItemStackTemplate item, List<ScaledModifier> modifiers,
                          List<ScaledEnchantment> enchantments, Optional<Identifier> path, ScaledValue projectileBonus) {
        public static final MapCodec<Variant> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                SkillCondition.CODEC.fieldOf("condition").forGetter(Variant::condition),
                ItemStackTemplate.CODEC.fieldOf("item").forGetter(Variant::item),
                ScaledModifier.CODEC.codec().listOf().optionalFieldOf("modifiers", List.of()).forGetter(Variant::modifiers),
                ScaledEnchantment.CODEC.codec().listOf().optionalFieldOf("enchantments", List.of()).forGetter(Variant::enchantments),
                Identifier.CODEC.optionalFieldOf("path").forGetter(Variant::path),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("projectile_bonus", ScaledValue.constant(0.0D)).forGetter(Variant::projectileBonus)
        ).apply(i, Variant::new));
    }

    public record Manifest(Identifier id, ItemStackTemplate item, Optional<ScaledValue> duration, List<Variant> variants,
                           List<ScaledModifier> modifiers, List<ScaledEnchantment> enchantments,
                           Optional<Identifier> path, ScaledValue projectileBonus) implements SkillAction {
        public static final MapCodec<Manifest> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Manifest::id),
                ItemStackTemplate.CODEC.fieldOf("item").forGetter(Manifest::item),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("duration").forGetter(Manifest::duration),
                Variant.CODEC.codec().listOf().optionalFieldOf("variants", List.of()).forGetter(Manifest::variants),
                ScaledModifier.CODEC.codec().listOf().optionalFieldOf("modifiers", List.of()).forGetter(Manifest::modifiers),
                ScaledEnchantment.CODEC.codec().listOf().optionalFieldOf("enchantments", List.of()).forGetter(Manifest::enchantments),
                Identifier.CODEC.optionalFieldOf("path").forGetter(Manifest::path),
                ScaledValue.COMPACT_CODEC.optionalFieldOf("projectile_bonus", ScaledValue.constant(0.0D)).forGetter(Manifest::projectileBonus)
        ).apply(i, Manifest::new));

        @Override
        public CodecType<SkillAction> getType() { return AscensionSkillActionTypes.MANIFEST_ITEM.get(); }

        @Override
        public ActionSubject subject() { return ActionSubject.CASTER; }

        @Override
        public void apply(SkillActionContext context) {
            if (!(context.caster() instanceof ServerPlayer player) || !player.getMainHandItem().isEmpty()) return;
            Variant variant = variants.stream().filter(entry -> entry.condition().test(context)).findFirst().orElse(null);
            ItemStack stack = (variant == null ? item : variant.item()).create();
            if (stack.isEmpty()) return;
            stack.setCount(1);
            for (ScaledModifier modifier : variant == null ? modifiers : variant.modifiers()) modifier.apply(stack, context);
            for (ScaledEnchantment enchantment : variant == null ? enchantments : variant.enchantments()) enchantment.apply(stack, context);
            CompoundTag tag = data(stack);
            tag.putString(KEY, id.toString());
            tag.putString(OWNER, player.getUUID().toString());
            tag.putLong(EXPIRY, duration.map(value -> now(player) + Math.clamp(Math.round(value.resolve(context.scaledValueContext())), 1L, 72000L)).orElse(Long.MAX_VALUE));
            (variant == null ? path : variant.path().or(() -> path)).ifPresent(value -> tag.putString(PATH, value.toString()));
            double bonus = (variant == null ? projectileBonus : variant.projectileBonus()).resolve(context.scaledValueContext());
            if (Double.isFinite(bonus) && bonus > 0.0D) tag.putDouble(PROJECTILE_BONUS, bonus);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        }
    }

    public record Remove(Identifier id) implements SkillAction {
        public static final MapCodec<Remove> CODEC = Identifier.CODEC.fieldOf("id").xmap(Remove::new, Remove::id);

        @Override
        public CodecType<SkillAction> getType() { return AscensionSkillActionTypes.REMOVE_MANIFESTED_ITEM.get(); }

        @Override
        public ActionSubject subject() { return ActionSubject.CASTER; }

        @Override
        public void apply(SkillActionContext context) {
            if (!(context.caster() instanceof ServerPlayer player)) return;
            if (matches(player, player.getMainHandItem(), id)) player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    public record Holding(Identifier id) implements SkillCondition {
        public static final MapCodec<Holding> CODEC = Identifier.CODEC.fieldOf("id").xmap(Holding::new, Holding::id);

        @Override
        public CodecType<SkillCondition> getType() { return AscensionSkillConditionTypes.HOLDING_MANIFESTED_ITEM.get(); }

        @Override
        public boolean test(SkillActionContext context) {
            return context.caster() instanceof ServerPlayer player && matches(player, player.getMainHandItem(), id);
        }
    }

    public record EmptyHand() implements SkillCondition {
        public static final MapCodec<EmptyHand> CODEC = MapCodec.unit(new EmptyHand());

        @Override
        public CodecType<SkillCondition> getType() { return AscensionSkillConditionTypes.EMPTY_MAIN_HAND.get(); }

        @Override
        public boolean test(SkillActionContext context) {
            return context.caster() instanceof ServerPlayer player && player.getMainHandItem().isEmpty();
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (marked(stack) && (i != inventory.getSelectedSlot() || !valid(player, stack))) inventory.setItem(i, ItemStack.EMPTY);
        }
        var menu = player.containerMenu;
        if (marked(menu.getCarried())) menu.setCarried(ItemStack.EMPTY);
        for (var slot : menu.slots) {
            if (slot.container != inventory && marked(slot.getItem())) slot.set(ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (marked(event.getEntity().getItem())) event.getEntity().discard();
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        event.getDrops().removeIf(entity -> marked(entity.getItem()));
    }
}

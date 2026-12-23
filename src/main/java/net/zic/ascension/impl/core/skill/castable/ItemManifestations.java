package net.zic.ascension.impl.core.skill.castable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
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

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class ItemManifestations {
    private static final String KEY = "ascension_manifestation";
    private static final String OWNER = "ascension_manifestation_owner";
    private static final String EXPIRY = "ascension_manifestation_expiry";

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

    public record Manifest(Identifier id, ItemStack item, ScaledValue duration) implements SkillAction {
        public static final MapCodec<Manifest> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Manifest::id),
                ItemStack.CODEC.fieldOf("item").forGetter(Manifest::item),
                ScaledValue.CODEC.fieldOf("duration").forGetter(Manifest::duration)
        ).apply(i, Manifest::new));

        @Override
        public CodecType<SkillAction> getType() { return AscensionSkillActionTypes.MANIFEST_ITEM.get(); }

        @Override
        public ActionSubject subject() { return ActionSubject.CASTER; }

        @Override
        public void apply(SkillActionContext context) {
            if (!(context.caster() instanceof ServerPlayer player) || !player.getMainHandItem().isEmpty()) return;
            ItemStack stack = item.copy();
            stack.setCount(1);
            CompoundTag tag = data(stack);
            tag.putString(KEY, id.toString());
            tag.putString(OWNER, player.getUUID().toString());
            tag.putLong(EXPIRY, now(player) + Math.clamp(Math.round(duration.resolve(context.scaledValueContext())), 1L, 72000L));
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

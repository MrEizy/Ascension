package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.zic.ascension.api.ascension.core.skill.castable.SkillCondition;
import net.zic.ascension.api.ascension.core.skill.castable.action.ActionSubject;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.impl.datapack.skill.AscensionSkillConditionTypes;

import java.util.List;
import java.util.Optional;

/** New runtime conditions. */
public final class FxConditions {
    private FxConditions() {
    }

    public enum Hand implements FxEnum {
        MAIN_HAND, OFF_HAND, EITHER;
        public static final Codec<Hand> CODEC = FxEnum.codec(Hand.class);
    }

    /**
     * Whether the subject holds a matching item: any item in an item tag ({@code "tag": "minecraft:swords"}), or one of a list
     * of item IDs, in the main hand, the off hand, or either. With both a tag and a list, either match counts.
     */
    public record HoldingItem(ActionSubject subject, Hand hand, Optional<Identifier> tag, List<Identifier> items) implements SkillCondition {
        public static final MapCodec<HoldingItem> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.CASTER).forGetter(HoldingItem::subject),
                Hand.CODEC.optionalFieldOf("hand", Hand.MAIN_HAND).forGetter(HoldingItem::hand),
                Identifier.CODEC.optionalFieldOf("tag").forGetter(HoldingItem::tag),
                Identifier.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(HoldingItem::items)
        ).apply(i, HoldingItem::new));

        public HoldingItem {
            items = items == null ? List.of() : List.copyOf(items);
        }

        @Override
        public CodecType<SkillCondition> getType() {
            return AscensionSkillConditionTypes.HOLDING_ITEM.get();
        }

        @Override
        public boolean test(SkillActionContext context) {
            LivingEntity entity = context == null ? null : context.entity(subject);
            if (entity == null) return false;
            return switch (hand) {
                case MAIN_HAND -> matches(entity.getMainHandItem());
                case OFF_HAND -> matches(entity.getOffhandItem());
                case EITHER -> matches(entity.getMainHandItem()) || matches(entity.getOffhandItem());
            };
        }

        private boolean matches(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (tag.isPresent() && stack.is(TagKey.create(Registries.ITEM, tag.get()))) return true;
            return items.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        }
    }
}
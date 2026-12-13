package net.zic.ascension.common.item.artifacts.base_templates;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.zic.ascension.api.ascension.capabilities.CoreCapabilities;
import net.zic.ascension.api.ascension.capabilities.EntityQiProvider;

import java.util.function.Consumer;

/**
 * Base for every talisman. Talismans are permanent: using one drains Qi (its "recharge")
 * and puts it on a cooldown. Nothing is ever consumed.
 */
public abstract class BaseTalisman extends Item {

    protected BaseTalisman(Properties properties) {
        super(properties.stacksTo(1));
    }

    public abstract double getQiCost();
    public abstract int getCooldownTicks();

    public static double getQi(LivingEntity entity) {
        EntityQiProvider provider = entity.getCapability(CoreCapabilities.ASCENSION_ENTITY_QI_PROVIDER);
        return provider == null ? 0.0D : provider.getQi();
    }

    public static boolean tryDrainQi(LivingEntity entity, double amount) {
        EntityQiProvider provider = entity.getCapability(CoreCapabilities.ASCENSION_ENTITY_QI_PROVIDER);
        if (provider == null || provider.getQi() < amount) {
            return false;
        }
        provider.setQi(provider.getQi() - amount);
        return true;
    }

    public static void refundQi(LivingEntity entity, double amount) {
        EntityQiProvider provider = entity.getCapability(CoreCapabilities.ASCENSION_ENTITY_QI_PROVIDER);
        if (provider != null) {
            provider.setQi(Math.min(provider.getMaxQi(), provider.getQi() + amount));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        builder.accept(Component.translatable("ascension.talisman.tooltip.qi_cost", (int) getQiCost())
                .withStyle(ChatFormatting.AQUA));
        builder.accept(Component.translatable("ascension.talisman.tooltip.cooldown", formatDuration(getCooldownTicks()))
                .withStyle(ChatFormatting.GRAY));
    }

    protected static String formatDuration(int ticks) {
        int seconds = ticks / 20;
        if (seconds >= 3600 && seconds % 3600 == 0) return (seconds / 3600) + "h";
        if (seconds >= 60 && seconds % 60 == 0) return (seconds / 60) + "m";
        if (seconds >= 60) return (seconds / 60) + "m " + (seconds % 60) + "s";
        return seconds + "s";
    }
}

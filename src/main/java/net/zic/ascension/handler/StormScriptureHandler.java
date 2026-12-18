package net.zic.ascension.handler;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.item.ModItems;

/**
 * TODO: TURN INTO A HANDLER FOR DIFFERENT TECHNIQUE AQUSITION METHODS
 * IDK WHAT I'M SAYING TBH, JUST KINDA TYPING NONSENCE RN
 */

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class StormScriptureHandler {
    private static final String ENLIGHTENED = "ascension:storm_scripture_enlightened";
    private static final int LIGHTNING_DROP_CHANCE = 3;

    private StormScriptureHandler() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLightningStrike(EntityStruckByLightningEvent event) {
        var golem = event.getEntity();
        if (event.isCanceled() || golem.getType() != EntityType.COPPER_GOLEM
                || !(golem.level() instanceof ServerLevel level) || !golem.isAlive()
                || golem.entityTags().contains(ENLIGHTENED)) return;

        golem.addTag(ENLIGHTENED);

        if (level.getRandom().nextInt(LIGHTNING_DROP_CHANCE) != 0) return;

        ItemEntity fragment = new ItemEntity(level, golem.getX(), golem.getY() + 1.0D, golem.getZ(),
                new ItemStack(ModItems.STORM_LIGHTNING_SCRIPTURE.get()));
        fragment.setDefaultPickUpDelay();
        level.addFreshEntity(fragment);
    }
}

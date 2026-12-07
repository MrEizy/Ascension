package net.zic.ascension.util;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.capabilities.AscensionEntityDataProvider;
import net.zic.ascension.api.ascension.capabilities.CoreCapabilities;
import net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalImpurities;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.common.data_attachements.AscensionAttachments;
import net.zic.ascension.impl.core.path.dao_foundation.DaoFoundationService;

public class CultivationUtil {
    public static final Identifier CULTIVATION_CATEGORY = AscensionCraft.prefix("cultivation");
    public static final Identifier FOUNDATION_CATEGORY = AscensionCraft.prefix("foundation");
    private static final double SECONDARY_AFFINITY_WEIGHT = 0.25D;

    /**

     * TODO update canBreakthrough to tryBreakthrough, that way you can safely assume it is safe to trigger things like tribulations from it
     * TODO update to use effect Value
     * @param caster
     * @param source
     * @param pathInstance
     * @param secondaryPath the path used to cultivate
     * @param baseRate
     */
    public static void cultivate(LivingEntity caster, OriginSource source,Identifier path, PathInstance<?> pathInstance, Identifier secondaryPath, double baseRate){



        double cultivationAmount = baseRate*(1+PathInteractionUtil.getEffectiveAffinity(caster,path));

        if(!path.equals(secondaryPath) && secondaryPath != null)cultivationAmount += baseRate*(1+PathInteractionUtil.getEffectiveAffinity(caster,secondaryPath));


        //while suppressed (the Foundation mode) the qi builds the foundation; if the foundation is full or blocked it is lost,
        //never sent to the parent, so the toggle can't make anyone break through by accident
        PathInstance<?> receiver = receiver(caster, source, path, pathInstance);
        receiver.progressPath(cultivationAmount * MedicinalImpurities.efficiency(caster),source,caster);

        AscensionOriginSourceHelper.markPathDirty(source,receiver.getPathId());
    }

    /**
     * The path cultivation of {@code path} actually fills: its foundation while the caster's cultivation is suppressed and they
     * have one, the path itself otherwise. Progress sources check {@code canProgress} on this, not on the path.
     */
    public static PathInstance<?> receiver(LivingEntity caster, OriginSource source, Identifier path, PathInstance<?> pathInstance){
        if(!isCultivationSuppressed(caster)) return pathInstance;
        PathInstance<?> foundation = DaoFoundationService.daoFoundationOf(source, path);
        return foundation == null ? pathInstance : foundation;
    }

    //whether the entity's cultivation is suppressed (the Foundation mode is on)
    public static boolean isCultivationSuppressed(LivingEntity entity){
        AscensionEntityDataProvider holder = entity.getCapability(CoreCapabilities.ASCENSION_ENTITY_DATA_PROVIDER_CAPABILITY);
        return holder != null && holder.getData() != null && holder.getData().isCultivationSuppressed();
    }

    /**
     * Switches the player's cultivation suppression and syncs it, only when it actually changes. Used by the Foundation
     * mode's action and by the one-time foundation migration.
     */
    public static void setCultivationSuppressed(ServerPlayer player, boolean suppressed){
        AscensionEntityDataProvider holder = player.getCapability(CoreCapabilities.ASCENSION_ENTITY_DATA_PROVIDER_CAPABILITY);
        if(holder == null || holder.getData() == null || holder.getData().isCultivationSuppressed() == suppressed) return;
        holder.getData().setCultivationSuppressed(suppressed);
        player.syncData(AscensionAttachments.SIMPLE_ENTITY_DATA);
    }

}

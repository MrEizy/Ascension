package net.zic.ascension.worldgen.dimension.inheritance;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.rpg_engine.source.OriginSource;

import java.util.Collection;

public final class InheritanceRealm {
    private InheritanceRealm() {
    }

    public static int highestMajorRealm(LivingEntity entity) {
        OriginSource source = AscensionOriginSourceHelper.getEntitySource(entity);
        if (source == null) {
            return 0;
        }
        Collection<Identifier> paths = AscensionOriginSourceHelper.getPaths(source);
        int highest = 0;
        for (Identifier path : paths) {
            PathInstance<?> instance = AscensionOriginSourceHelper.getPathInstance(source, path);
            if (instance == null) {
                continue;
            }
            highest = Math.max(highest, instance.getCurrentMajorRealm());
        }
        return highest;
    }
}

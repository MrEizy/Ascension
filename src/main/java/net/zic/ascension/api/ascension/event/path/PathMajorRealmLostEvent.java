package net.zic.ascension.api.ascension.event.path;

import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.rpg_engine.source.OriginSource;

/**
 * Posted when a path genuinely drops to a lower major realm through PathInstance.handleRealmChange (an admin command today,
 * reincarnation later). Simulations and reloads never post it, so listeners can treat the loss as real: DaoFoundationService
 * discards the foundations of the major realms that were lost.
 */
public class PathMajorRealmLostEvent extends PathEvent {
    private final int previousMajorRealm;

    public PathMajorRealmLostEvent(Identifier path, PathInstance<?> data, OriginSource source, int previousMajorRealm) {
        super(path, data, source);
        this.previousMajorRealm = previousMajorRealm;
    }

    public int getPreviousMajorRealm() {
        return previousMajorRealm;
    }
}

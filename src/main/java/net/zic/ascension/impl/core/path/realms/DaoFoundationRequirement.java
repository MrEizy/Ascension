package net.zic.ascension.impl.core.path.realms;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.jspecify.annotations.NullMarked;

import java.util.Optional;

/**
 * What must hold to break through into a foundation tier ({@code requires} on a minor realm of a foundation path). Checked by
 * DaoFoundationPath when the tier below is full; until it passes, progress stays full and the player is told why. Checked only
 * when breaking through, never again afterwards, so a tier once reached is kept.
 *
 * @param parentMinorRealmBelow the parent path's current minor realm must be lower than this ({@code 1} means still at low)
 * @param maxImpurities         the player's medicinal impurities must be at most this ({@code 0} means none)
 */
@NullMarked
public record DaoFoundationRequirement(Optional<Integer> parentMinorRealmBelow, Optional<Double> maxImpurities) {
    public static final Codec<DaoFoundationRequirement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("parent_minor_realm_below").forGetter(DaoFoundationRequirement::parentMinorRealmBelow),
            Codec.DOUBLE.optionalFieldOf("max_impurities").forGetter(DaoFoundationRequirement::maxImpurities)
    ).apply(instance, DaoFoundationRequirement::new));
}

package net.zic.ascension.configuration.cultivation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * The authority curve ({@code config/realm_effectiveness}), read by CultivationAuthority.
 *
 * @param multipliers           the authority at the low stage of each major realm, strictly increasing
 * @param mortalAuthority       the authority of a channel with no realm ({@code mortal_authority}, default 0.1)
 * @param terminalGrowth        how much the last major realm grows to its end ({@code terminal_growth}, default 2)
 * @param existentialProtection defence floor as a share of the highest channel ({@code existential_protection}, default 0.25)
 * @param authoritySoftCap      bonus stages (Dao Foundation, techniques, physiques, bloodlines) count fully up to this
 *                              ({@code authority_soft_cap}, default 3)
 * @param authorityCeiling      the most bonus stages can ever reach: above the soft cap they ease toward it
 *                              ({@code authority_ceiling}, default 3.75)
 * @param authorityEfficiency   per major realm, how much of a minor realm one positive bonus stage is worth after the cap
 *                              ({@code authority_efficiency}, one number or a list, the last entry reused; default 1). Lower
 *                              values make a realm harder to bridge with a good build
 * @param authoritySurplus      in combat, the share of the bonus-stage gap that counts once it no longer closes a realm gap:
 *                              between the same realm, after a lower realm has caught up, or when it widens the gap
 *                              ({@code authority_surplus}, 0 to 1, default 1 = always counts fully). Builds close realm gaps
 *                              at full value but only widen them at this share
 */
public record RealmEffectivenessDefinition(List<Double> multipliers, double mortalAuthority, double terminalGrowth,
                             double existentialProtection, double authoritySoftCap, double authorityCeiling,
                             List<Double> authorityEfficiency, double authoritySurplus) {
    public static final double DEFAULT_EXISTENTIAL_PROTECTION = 0.25D;
    public static final double DEFAULT_AUTHORITY_SOFT_CAP = 3.0D;
    public static final double DEFAULT_AUTHORITY_CEILING = 3.75D;
    public static final List<Double> DEFAULT_AUTHORITY_EFFICIENCY = List.of(1.0D);
    public static final double DEFAULT_AUTHORITY_SURPLUS = 1.0D;

    public RealmEffectivenessDefinition(List<Double> multipliers, double mortalAuthority, double terminalGrowth,
                                        double existentialProtection, double authoritySoftCap, double authorityCeiling,
                                        List<Double> authorityEfficiency) {
        this(multipliers, mortalAuthority, terminalGrowth, existentialProtection, authoritySoftCap, authorityCeiling,
                authorityEfficiency, DEFAULT_AUTHORITY_SURPLUS);
    }

    public RealmEffectivenessDefinition(List<Double> multipliers, double mortalAuthority, double terminalGrowth,
                                        double existentialProtection, double authoritySoftCap, double authorityCeiling) {
        this(multipliers, mortalAuthority, terminalGrowth, existentialProtection, authoritySoftCap, authorityCeiling,
                DEFAULT_AUTHORITY_EFFICIENCY);
    }

    public RealmEffectivenessDefinition(List<Double> multipliers, double mortalAuthority, double terminalGrowth) {
        this(multipliers, mortalAuthority, terminalGrowth, DEFAULT_EXISTENTIAL_PROTECTION);
    }

    public RealmEffectivenessDefinition(List<Double> multipliers, double mortalAuthority, double terminalGrowth,
                                        double existentialProtection) {
        this(multipliers, mortalAuthority, terminalGrowth, existentialProtection, DEFAULT_AUTHORITY_SOFT_CAP,
                DEFAULT_AUTHORITY_CEILING);
    }

    public RealmEffectivenessDefinition {
        multipliers = List.copyOf(multipliers);
        if (multipliers.isEmpty() || !Double.isFinite(mortalAuthority) || mortalAuthority <= 0.0D
                || !Double.isFinite(terminalGrowth) || terminalGrowth <= 1.0D) {
            throw new IllegalArgumentException("Authority requires positive mortal authority, major anchors and terminal growth > 1");
        }
        if (!Double.isFinite(existentialProtection) || existentialProtection < 0.0D || existentialProtection > 1.0D) {
            throw new IllegalArgumentException("Existential protection must be between 0 and 1");
        }
        if (!Double.isFinite(authoritySoftCap) || authoritySoftCap < 0.0D
                || !Double.isFinite(authorityCeiling) || authorityCeiling < authoritySoftCap) {
            throw new IllegalArgumentException("Authority soft cap must be at least 0 and the ceiling at least the soft cap");
        }
        authorityEfficiency = List.copyOf(authorityEfficiency);
        if (authorityEfficiency.isEmpty()) {
            throw new IllegalArgumentException("Authority efficiency needs at least one entry");
        }
        for (double efficiency : authorityEfficiency) {
            if (!Double.isFinite(efficiency) || efficiency <= 0.0D) {
                throw new IllegalArgumentException("Authority efficiency must be finite and above 0");
            }
        }
        if (!Double.isFinite(authoritySurplus) || authoritySurplus < 0.0D || authoritySurplus > 1.0D) {
            throw new IllegalArgumentException("Authority surplus must be between 0 and 1");
        }
        double previous = mortalAuthority;
        for (double anchor : multipliers) {
            if (!Double.isFinite(anchor) || anchor <= previous) {
                throw new IllegalArgumentException("Authority anchors must be finite and strictly increasing above mortal authority");
            }
            previous = anchor;
        }
        if (!Double.isFinite(previous * terminalGrowth)) {
            throw new IllegalArgumentException("Terminal authority overflows double");
        }
    }

    public double at(int major, int minor, int maxMinor) {
        if (major == -1) return mortalAuthority;
        if (major < 0 || major >= multipliers.size() || minor < 0 || maxMinor < 0) {
            throw new IllegalArgumentException("Unsupported realm: " + major + "/" + minor + " (max minor " + maxMinor + ")");
        }
        double low = multipliers.get(major);
        if (minor == 0) return low;
        double high = major + 1 < multipliers.size()
                ? multipliers.get(major + 1) : low * terminalGrowth;
        double fraction = minor <= maxMinor
                ? minor / (maxMinor + 1.0D)
                : 1.0D - 1.0D / ((maxMinor + 1.0D) * (minor - (double) maxMinor + 1.0D));
        double value = Math.exp(Math.log(low) + fraction * (Math.log(high) - Math.log(low)));
        return Math.max(low, Math.min(Math.nextDown(high), value));
    }

    /**
     * The natural log of one authority stage in a major realm: the step from one minor realm to the next, so a stage of
     * bonus is worth exactly one minor realm there. Mortals (major -1) use the first major realm's step.
     */
    public double stageLog(int major, int maxMinor) {
        int realm = Math.clamp(major, 0, multipliers.size() - 1);
        double low = multipliers.get(realm);
        double high = realm + 1 < multipliers.size() ? multipliers.get(realm + 1) : low * terminalGrowth;
        return (Math.log(high) - Math.log(low)) / (Math.max(0, maxMinor) + 1.0D);
    }

    /**
     * Bonus stages after the soft cap: they count fully up to {@code authority_soft_cap}, then ease toward
     * {@code authority_ceiling} without reaching it. Negative stages (a weak foundation) are never capped.
     */
    public double capStages(double stages) {
        double room = authorityCeiling - authoritySoftCap;
        if (stages <= authoritySoftCap || room <= 0.0D) {
            return Math.min(stages, authorityCeiling);
        }
        return authoritySoftCap + room * (1.0D - Math.exp(-(stages - authoritySoftCap) / room));
    }

    /**
     * The bonus stages that count in a major realm: capped, then positive stages scaled by that realm's
     * {@code authority_efficiency}. Negative stages (a weak foundation) always count fully. Mortals use the first entry.
     */
    public double effectiveStages(double stages, int major) {
        double capped = capStages(stages);
        if (capped <= 0.0D) {
            return capped;
        }
        int index = Math.clamp(major, 0, authorityEfficiency.size() - 1);
        return capped * authorityEfficiency.get(index);
    }

    private record Raw(List<Double> multipliers, double mortalAuthority, double terminalGrowth, double existentialProtection,
                       double authoritySoftCap, double authorityCeiling, List<Double> authorityEfficiency,
                       double authoritySurplus) {
        private static final Codec<Raw> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.DOUBLE.listOf().fieldOf("multipliers").forGetter(Raw::multipliers),
                Codec.DOUBLE.optionalFieldOf("mortal_authority", 0.1D).forGetter(Raw::mortalAuthority),
                Codec.DOUBLE.optionalFieldOf("terminal_growth", 2.0D).forGetter(Raw::terminalGrowth),
                Codec.DOUBLE.optionalFieldOf("existential_protection", RealmEffectivenessDefinition.DEFAULT_EXISTENTIAL_PROTECTION)
                        .forGetter(Raw::existentialProtection),
                Codec.DOUBLE.optionalFieldOf("authority_soft_cap", RealmEffectivenessDefinition.DEFAULT_AUTHORITY_SOFT_CAP)
                        .forGetter(Raw::authoritySoftCap),
                Codec.DOUBLE.optionalFieldOf("authority_ceiling", RealmEffectivenessDefinition.DEFAULT_AUTHORITY_CEILING)
                        .forGetter(Raw::authorityCeiling),
                ExtraCodecs.compactListCodec(Codec.DOUBLE).optionalFieldOf("authority_efficiency",
                        RealmEffectivenessDefinition.DEFAULT_AUTHORITY_EFFICIENCY).forGetter(Raw::authorityEfficiency),
                Codec.DOUBLE.optionalFieldOf("authority_surplus", RealmEffectivenessDefinition.DEFAULT_AUTHORITY_SURPLUS)
                        .forGetter(Raw::authoritySurplus)
        ).apply(instance, Raw::new));
    }

    public static final Codec<RealmEffectivenessDefinition> CODEC = Raw.CODEC.comapFlatMap(raw -> {
        try {
            return DataResult.success(new RealmEffectivenessDefinition(raw.multipliers(), raw.mortalAuthority(), raw.terminalGrowth(), raw.existentialProtection(),
                    raw.authoritySoftCap(), raw.authorityCeiling(), raw.authorityEfficiency(), raw.authoritySurplus()));
        } catch (IllegalArgumentException exception) {
            return DataResult.error(exception::getMessage);
        }
    }, curve -> new Raw(curve.multipliers(), curve.mortalAuthority(), curve.terminalGrowth(), curve.existentialProtection(),
            curve.authoritySoftCap(), curve.authorityCeiling(), curve.authorityEfficiency(), curve.authoritySurplus()));
}

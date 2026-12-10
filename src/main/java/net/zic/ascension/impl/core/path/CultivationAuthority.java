package net.zic.ascension.impl.core.path;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.CoreAttachments;
import net.zic.ascension.api.ascension.core.CoreDataSources;
import net.zic.ascension.api.ascension.core.path.PathHolder;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.path.bonus.EntityPathBonusHolder;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.configuration.ConfigurationRegistries;
import net.zic.ascension.configuration.cultivation.RealmEffectivenessDefinition;
import net.zic.ascension.impl.core.path.dao_foundation.DaoFoundationService;
import net.zic.zenithlib.value_containers.typed.Modifier;
import net.zic.zenithlib.value_containers.typed.ValueContainer;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * Each channel's (body, essence, soul) authority: Maben's realm curve ({@code config/realm_effectiveness}) for the base
 * path's realm, moved up or down by bonus stages, where one stage is worth one minor realm of that major realm. The stages
 * come from the Dao Foundation tier held in the current major realm, the {@code ascension:authority} path bonus
 * (techniques, physiques, skills: summed) and the {@code ascension:bloodline_authority} path bonus (bloodlines, already
 * scaled by purity: the strongest counts fully and each next one half as much), then pass the curve's soft cap and the
 * major realm's {@code authority_efficiency}. The snapshot keeps the realm-only value too, for the curve's
 * {@code authority_surplus} in combat. Read by AuthorityCombat on every hit and by {@code /authority}.
 */
public final class CultivationAuthority {
    public static final Identifier BODY = AscensionCraft.prefix("foundation/body");
    public static final Identifier ESSENCE = AscensionCraft.prefix("foundation/essence");
    public static final Identifier SOUL = AscensionCraft.prefix("foundation/soul");
    public static final Identifier AUTHORITY_CATEGORY = AscensionCraft.prefix("authority");
    public static final Identifier BLOODLINE_AUTHORITY_CATEGORY = AscensionCraft.prefix("bloodline_authority");
    private static final Identifier DEFAULT = AscensionCraft.prefix("default");
    //a mortal channel has no realm to count minor realms in, so its stages use the first major realm split in three
    private static final int MORTAL_MAX_MINOR = 2;

    private CultivationAuthority() {}

    /**
     * One entity's authority per channel. {@code body}/{@code essence}/{@code soul} include the bonus stages; the
     * {@code realm*} values are the realm curve alone, so combat can tell how much of a gap comes from realm and how much
     * from builds. {@code surplus} is the curve's {@code authority_surplus}.
     */
    public record Snapshot(double body, double essence, double soul, double existentialProtection,
                           double realmBody, double realmEssence, double realmSoul, double surplus) {
        public Snapshot(double body, double essence, double soul) {
            this(body, essence, soul, RealmEffectivenessDefinition.DEFAULT_EXISTENTIAL_PROTECTION);
        }

        //no stage split known: the realm values are the totals
        public Snapshot(double body, double essence, double soul, double existentialProtection) {
            this(body, essence, soul, existentialProtection, body, essence, soul,
                    RealmEffectivenessDefinition.DEFAULT_AUTHORITY_SURPLUS);
        }

        public double[] offensiveAuthorities() {
            return new double[]{body, essence, soul};
        }

        public double[] defensiveAuthorities() {
            return CultivationAuthority.defensiveAuthorities(offensiveAuthorities(), existentialProtection);
        }

        public double[] offensiveRealmAuthorities() {
            return new double[]{realmBody, realmEssence, realmSoul};
        }

        public double[] defensiveRealmAuthorities() {
            return CultivationAuthority.defensiveAuthorities(offensiveRealmAuthorities(), existentialProtection);
        }
    }

    public static Snapshot read(LivingEntity entity) {
        RealmEffectivenessDefinition curve = curve(entity);
        OriginSource source = AscensionOriginSourceHelper.getEntitySource(entity);
        PathHolder holder = source.getDataSource(CoreDataSources.PATH_DATA_SOURCE.get());
        EntityPathBonusHolder bonuses = bonuses(entity);
        double[] totals = new double[3];
        double[] realms = new double[3];
        read(source, holder, bonuses, BODY, curve, totals, realms, 0);
        read(source, holder, bonuses, ESSENCE, curve, totals, realms, 1);
        read(source, holder, bonuses, SOUL, curve, totals, realms, 2);
        return new Snapshot(totals[0], totals[1], totals[2], curve.existentialProtection(),
                realms[0], realms[1], realms[2], curve.authoritySurplus());
    }

    /**
     * The bonus stages of each channel (body, essence, soul) after the soft cap and the realm's efficiency, for {@code /authority}.
     */
    public static double[] stages(LivingEntity entity) {
        RealmEffectivenessDefinition curve = curve(entity);
        OriginSource source = AscensionOriginSourceHelper.getEntitySource(entity);
        PathHolder holder = source.getDataSource(CoreDataSources.PATH_DATA_SOURCE.get());
        EntityPathBonusHolder bonuses = bonuses(entity);
        return new double[]{
                effectiveStages(source, bonuses, BODY, currentMajor(holder, BODY), curve),
                effectiveStages(source, bonuses, ESSENCE, currentMajor(holder, ESSENCE), curve),
                effectiveStages(source, bonuses, SOUL, currentMajor(holder, SOUL), curve)
        };
    }

    private static RealmEffectivenessDefinition curve(LivingEntity entity) {
        Registry<RealmEffectivenessDefinition> registry = entity.registryAccess()
                .lookup(ConfigurationRegistries.REALM_EFFECTIVENESS_REGISTRY.key()).orElse(null);
        RealmEffectivenessDefinition curve = registry == null ? null : registry.getValue(DEFAULT);
        if (curve == null) {
            throw new IllegalStateException("Missing realm effectiveness configuration: " + DEFAULT);
        }
        return curve;
    }

    //no holder yet means no bonuses; don't create one on a mob just to read it
    private static @Nullable EntityPathBonusHolder bonuses(LivingEntity entity) {
        return entity.hasData(CoreAttachments.PATH_BONUS_HOLDER) ? entity.getData(CoreAttachments.PATH_BONUS_HOLDER) : null;
    }

    private static int currentMajor(@Nullable PathHolder holder, Identifier id) {
        PathInstance<?> path = holder == null ? null : holder.getPath(id);
        return path == null ? -1 : path.getCurrentMajorRealm();
    }

    //writes the channel's authority with stages to totals[index] and without them to realms[index]
    private static void read(OriginSource source, @Nullable PathHolder holder, @Nullable EntityPathBonusHolder bonuses,
                             Identifier id, RealmEffectivenessDefinition curve, double[] totals, double[] realms, int index) {
        PathInstance<?> path = holder == null ? null : holder.getPath(id);
        int major = path == null ? -1 : path.getCurrentMajorRealm();
        int maxMinor = major == -1 ? MORTAL_MAX_MINOR : path.getMaxMinorRealm(major);
        double base = major == -1 ? curve.mortalAuthority() : curve.at(major, path.getCurrentMinorRealm(), maxMinor);
        double stages = effectiveStages(source, bonuses, id, major, curve);
        realms[index] = base;
        totals[index] = stages == 0.0D ? base : base * Math.exp(stages * curve.stageLog(major, maxMinor));
    }

    private static double effectiveStages(OriginSource source, @Nullable EntityPathBonusHolder bonuses, Identifier id,
                                          int major, RealmEffectivenessDefinition curve) {
        return curve.effectiveStages(stages(source, bonuses, id, major), major);
    }

    //before the soft cap
    private static double stages(OriginSource source, @Nullable EntityPathBonusHolder bonuses, Identifier id, int major) {
        double stages = major < 0 ? 0.0D : DaoFoundationService.authority(DaoFoundationService.daoFoundationOf(source, id), major);
        if (bonuses != null) {
            stages += bonuses.getPathBonus(AUTHORITY_CATEGORY, id);
            stages += bloodlineStages(bonuses.getPathBonusContainer(BLOODLINE_AUTHORITY_CATEGORY, id));
        }
        return stages;
    }

    //the strongest bloodline counts fully, each next one half as much; drawbacks (negative entries) always count fully
    private static double bloodlineStages(@Nullable ValueContainer<Double> container) {
        if (container == null) {
            return 0.0D;
        }
        List<Modifier<Double>> entries = container.getFlatModifiers();
        double[] boons = new double[entries.size()];
        int count = 0;
        double total = 0.0D;
        for (int i = 0; i < entries.size(); i++) {
            double value = entries.get(i).value();
            if (value > 0.0D) {
                boons[count++] = value;
            } else {
                total += value;
            }
        }
        Arrays.sort(boons, 0, count);
        double weight = 1.0D;
        for (int i = count - 1; i >= 0; i--) {
            total += boons[i] * weight;
            weight *= 0.5D;
        }
        return total;
    }

    private static double[] defensiveAuthorities(double[] authority, double protection) {
        if (authority.length != 3 || !Double.isFinite(protection)
                || protection < 0.0D || protection > 1.0D) {
            throw new IllegalArgumentException("Invalid existential protection or foundation values");
        }
        double highest = 0.0D;
        for (double value : authority) {
            if (!Double.isFinite(value) || value <= 0.0D) {
                throw new IllegalArgumentException("Combat authority must be positive and finite");
            }
            highest = Math.max(highest, value);
        }
        double floor = highest * protection;
        double[] result = authority.clone();
        for (int i = 0; i < result.length; i++) result[i] = Math.max(result[i], floor);
        return result;
    }
}

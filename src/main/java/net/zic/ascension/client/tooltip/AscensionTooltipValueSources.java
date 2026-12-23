package net.zic.ascension.client.tooltip;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.bloodline.Bloodline;
import net.zic.ascension.api.ascension.core.path.Path;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.path.realm.Realm;
import net.zic.ascension.impl.core.path.simple.SimplePath;
import net.zic.ascension.impl.core.technique.RealmRefinementTechnique;
import net.zic.ascension.api.ascension.core.path.bonus.PathBonus;
import net.zic.ascension.api.ascension.core.progression.ProgressAction;
import net.zic.ascension.api.ascension.core.progression.ProgressActionDescription;
import net.zic.ascension.api.ascension.core.progression.ProgressActionCondition;
import net.zic.ascension.api.ascension.core.progression.ProgressActionConditionReference;
import net.zic.ascension.api.ascension.core.progression.ProgressActionHolder;
import net.zic.ascension.api.ascension.core.progression.ProgressActionReference;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.common.herbs.HerbDefinition;
import net.zic.ascension.common.item.components.AscensionComponents;
import net.zic.ascension.common.item.ModItems;
import net.zic.ascension.common.item.herbs.HerbItem;
import net.zic.ascension.common.item.artifacts.pills.ProceduralPillItem;
import net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalProfile;
import net.zic.ascension.api.ascension.core.alchemy.AlchemyMaterials;
import net.zic.ascension.api.ascension.core.alchemy.AlchemyContext;
import net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalCultivationGain;
import net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalConsumptionService;
import net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalDecay;
import net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalEffectDefinition;
import net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalRegistries;
import net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalImpurities;
import net.zic.ascension.client.tooltip.providers.AscensionHerbRelatedTooltipProvider;
import net.zic.ascension.impl.core.bloodline.SimpleBloodline;
import net.zic.ascension.impl.core.physique.SimplePhysique;
import net.zic.ascension.impl.core.technique.SimpleTechnique;
import net.zic.ascension.impl.core.technique.TechniqueRealmStatBonus;
import net.zic.ascension.impl.core.technique.TechniqueRealmStatRate;
import net.zic.ascension.impl.core.technique.AlchemyTechnique;

import net.zic.zenithlib.common.ZenithRegistries;
import net.zic.zenithlib.stats.Stat;
import net.zic.zenithlib.tooltip.api.ZenithTooltipColor;
import net.zic.zenithlib.tooltip.api.ZenithTooltipText;
import net.zic.zenithlib.tooltip.api.context.ZenithTooltipContext;
import net.zic.zenithlib.tooltip.api.element.BadgeElement;
import net.zic.zenithlib.tooltip.api.element.BadgeRowElement;
import net.zic.zenithlib.tooltip.api.element.RowElement;
import net.zic.zenithlib.tooltip.api.element.ZenithTooltipElement;
import net.zic.zenithlib.tooltip.api.value.ZenithTooltipSources;
import net.zic.zenithlib.tooltip.api.value.ZenithTooltipValue;
import net.zic.zenithlib.value_containers.typed.Modifier;
import net.zic.zenithlib.value_containers.typed.ModifierHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.TreeMap;

/**
 * Registers Ascension-owned runtime values referenced by registry item tooltips.
 */
public final class AscensionTooltipValueSources {
    public static final Identifier PHYSIQUE_PATHS = AscensionCraft.prefix("physique_paths");
    public static final Identifier PHYSIQUE_STATS = AscensionCraft.prefix("physique_stats");
    public static final Identifier PHYSIQUE_AFFINITIES = AscensionCraft.prefix("physique_affinities");

    public static final Identifier TECHNIQUE_PROGRESSION_GAINS = AscensionCraft.prefix("technique_progression_gains");
    public static final Identifier TECHNIQUE_METADATA = AscensionCraft.prefix("technique_metadata");
    public static final Identifier TECHNIQUE_PATH_BADGES = AscensionCraft.prefix("technique_path_badges");
    public static final Identifier TECHNIQUE_REFINEMENTS = AscensionCraft.prefix("technique_refinements");
    public static final Identifier TECHNIQUE_MAX_REALM = AscensionCraft.prefix("technique_max_realm");
    public static final Identifier ALCHEMY_TECHNIQUE_REFINEMENT = AscensionCraft.prefix("alchemy_technique_refinement");

    public static final Identifier BLOODLINE_PURITY = AscensionCraft.prefix("bloodline_purity");
    public static final Identifier BLOODLINE_PURITY_GAINS = AscensionCraft.prefix("bloodline_purity_gains");

    public static final Identifier HERB_AGE = AscensionCraft.prefix("herb_age");
    public static final Identifier HERB_QUALITY = AscensionCraft.prefix("herb_quality");
    public static final Identifier HERB_QUALITY_BADGE = AscensionCraft.prefix("herb_quality_badge");
    public static final Identifier HERB_EFFECT = AscensionCraft.prefix("herb_effect");
    public static final Identifier HERB_ALCHEMY_DETAILS = AscensionCraft.prefix("herb_alchemy_details");
    public static final Identifier HERB_ORIGIN = AscensionCraft.prefix("herb_origin");
    public static final Identifier HERB_RELATED_TYPE_BADGE = AscensionCraft.prefix("herb_related_type_badge");
    public static final Identifier HERB_RELATED_TARGET_ROW = AscensionCraft.prefix("herb_related_target_row");

    public static final Identifier PILL_GRADE = AscensionCraft.prefix("pill_grade");
    public static final Identifier PILL_EFFECT = AscensionCraft.prefix("pill_effect");
    public static final Identifier PILL_DECAY = AscensionCraft.prefix("pill_decay");
    public static final Identifier PILL_IMPURITIES = AscensionCraft.prefix("pill_impurities");
    public static final Identifier PILL_BADGES = AscensionCraft.prefix("pill_badges");
    public static final Identifier JADE_BOTTLE_CONTENTS = AscensionCraft.prefix("jade_bottle_contents");
    public static final Identifier JADE_BOTTLE_EXPIRATION = AscensionCraft.prefix("jade_bottle_expiration");

    private static boolean registered;

    private AscensionTooltipValueSources() {}

    public static void register() {
        if (registered) {
            return;
        }

        registered = true;

        ZenithTooltipSources.registerValue(PHYSIQUE_PATHS, AscensionTooltipValueSources::physiquePaths);
        ZenithTooltipSources.registerValue(TECHNIQUE_PATH_BADGES, AscensionTooltipValueSources::techniquePaths);
        ZenithTooltipSources.registerValue(PHYSIQUE_STATS, AscensionTooltipValueSources::physiqueStats);
        ZenithTooltipSources.registerValue(PHYSIQUE_AFFINITIES, AscensionTooltipValueSources::physiqueAffinities);

        ZenithTooltipSources.registerValue(BLOODLINE_PURITY, AscensionTooltipValueSources::bloodlinePurity);

        ZenithTooltipSources.registerValue(HERB_AGE, AscensionTooltipValueSources::herbAge);
        ZenithTooltipSources.registerValue(HERB_QUALITY, AscensionTooltipValueSources::herbQuality);
        ZenithTooltipSources.registerValue(HERB_ORIGIN, AscensionTooltipValueSources::herbOrigin);
        ZenithTooltipSources.registerValue(HERB_EFFECT, AscensionTooltipValueSources::herbEffect);

        ZenithTooltipSources.registerValue(PILL_GRADE, AscensionTooltipValueSources::pillGrade);
        ZenithTooltipSources.registerValue(PILL_EFFECT, AscensionTooltipValueSources::pillEffect);
        ZenithTooltipSources.registerValue(PILL_DECAY, AscensionTooltipValueSources::pillDecay);
        ZenithTooltipSources.registerValue(PILL_IMPURITIES, AscensionTooltipValueSources::pillImpurities);
        ZenithTooltipSources.registerValue(JADE_BOTTLE_CONTENTS, AscensionTooltipValueSources::jadeBottleContents);
        ZenithTooltipSources.registerValue(JADE_BOTTLE_EXPIRATION, AscensionTooltipValueSources::jadeBottleExpiration);

        ZenithTooltipSources.registerElement(PHYSIQUE_PATHS, context -> badges(PHYSIQUE_PATHS, context, ZenithTooltipColor.ACCENT));
        ZenithTooltipSources.registerElement(PHYSIQUE_STATS, context -> rows(PHYSIQUE_STATS, context));
        ZenithTooltipSources.registerElement(PHYSIQUE_AFFINITIES, context -> rows(PHYSIQUE_AFFINITIES, context));
        ZenithTooltipSources.registerElement(TECHNIQUE_PROGRESSION_GAINS, AscensionTooltipValueSources::techniqueProgressionElements);
        ZenithTooltipSources.registerElement(TECHNIQUE_METADATA, AscensionTooltipValueSources::techniqueMetadataElements);
        ZenithTooltipSources.registerElement(TECHNIQUE_PATH_BADGES, context -> badges(TECHNIQUE_PATH_BADGES, context, ZenithTooltipColor.ACCENT));
        ZenithTooltipSources.registerElement(TECHNIQUE_REFINEMENTS, AscensionTooltipValueSources::techniqueRefinementElements);
        ZenithTooltipSources.registerElement(TECHNIQUE_MAX_REALM, AscensionTooltipValueSources::techniqueMaximumRealmElements);
        ZenithTooltipSources.registerElement(ALCHEMY_TECHNIQUE_REFINEMENT, AscensionTooltipValueSources::alchemyTechniqueElements);
        ZenithTooltipSources.registerElement(BLOODLINE_PURITY_GAINS, AscensionTooltipValueSources::bloodlinePurityElements);
        ZenithTooltipSources.registerElement(HERB_QUALITY_BADGE, AscensionTooltipValueSources::herbQualityBadge);
        ZenithTooltipSources.registerElement(HERB_ALCHEMY_DETAILS, AscensionTooltipValueSources::herbAlchemyDetails);
        ZenithTooltipSources.registerElement(HERB_RELATED_TYPE_BADGE, AscensionTooltipValueSources::herbRelatedTypeBadge);
        ZenithTooltipSources.registerElement(HERB_RELATED_TARGET_ROW, AscensionTooltipValueSources::herbRelatedTargetRow);
        ZenithTooltipSources.registerElement(PILL_BADGES, AscensionTooltipValueSources::pillBadges);
    }

    private static List<ZenithTooltipElement> badges(
            Identifier source,
            ZenithTooltipContext context,
            ZenithTooltipColor color
    ) {
        List<BadgeElement> badges = ZenithTooltipSources.resolveValue(source, context, ZenithTooltipValue.TextList.class)
                .stream()
                .flatMap(value -> value.entries().stream())
                .map(component -> new BadgeElement(
                        ZenithTooltipText.resolved(component),
                        color,
                        ZenithTooltipColor.BACKGROUND,
                        color
                ).withBackgroundGradient(
                        BadgeElement.GradientDirection.HORIZONTAL,
                        ZenithTooltipColor.BACKGROUND,
                        ZenithTooltipColor.BORDER_BOTTOM
                ))
                .toList();

        return badges.isEmpty()
                ? List.of()
                : List.of(new BadgeRowElement(badges));
    }

    private static List<ZenithTooltipElement> rows(
            Identifier source,
            ZenithTooltipContext context
    ) {
        return ZenithTooltipSources.resolveValue(source, context, ZenithTooltipValue.Rows.class)
                .stream()
                .flatMap(value -> value.entries().stream())
                .map(row -> new RowElement(
                        ZenithTooltipText.resolved(row.left()),
                        ZenithTooltipText.resolved(row.right()),
                        ZenithTooltipColor.TEXT,
                        toneColor(row.tone())
                ))
                .map(element -> (ZenithTooltipElement) element)
                .toList();
    }

    private static ZenithTooltipColor toneColor(ZenithTooltipValue.Tone tone) {
        return switch (tone) {
            case POSITIVE -> ZenithTooltipColor.POSITIVE;
            case NEGATIVE -> ZenithTooltipColor.NEGATIVE;
            case SPECIAL -> ZenithTooltipColor.ACCENT;
            case NEUTRAL -> ZenithTooltipColor.MUTED;
        };
    }

    private static ZenithTooltipColor toneColor(ProgressActionDescription.Tone tone) {
        return switch (tone) {
            case POSITIVE -> ZenithTooltipColor.POSITIVE;
            case NEGATIVE -> ZenithTooltipColor.NEGATIVE;
            case SPECIAL -> ZenithTooltipColor.ACCENT;
            case NEUTRAL -> ZenithTooltipColor.MUTED;
        };
    }

    private static Optional<ZenithTooltipValue> physiquePaths(
            ZenithTooltipContext context
    ) {
        Optional<SimplePhysique> physique =
                context.subject(SimplePhysique.class);

        if (physique.isEmpty() || context.registryAccess().isEmpty()) {
            return Optional.empty();
        }

        RegistryAccess access = context.registryAccess().orElseThrow();

        List<Component> paths = physique.orElseThrow()
                .unlockedPaths()
                .stream()
                .map(id -> pathName(id, access))
                .toList();

        return Optional.of(ZenithTooltipValue.textList(paths));
    }

    private static Optional<ZenithTooltipValue> techniquePaths(ZenithTooltipContext context) {
        if (context.registryAccess().isEmpty()) {
            return Optional.empty();
        }
        RegistryAccess access = context.registryAccess().orElseThrow();
        return context.subject(SimpleTechnique.class)
                .filter(technique -> !technique.getCultivationPaths().isEmpty())
                .map(technique -> ZenithTooltipValue.textList(
                        technique.getCultivationPaths().stream()
                                .map(path -> pathName(path, access))
                                .toList()
                ));
    }

    private static Optional<ZenithTooltipValue> physiqueStats(
            ZenithTooltipContext context
    ) {
        return context.subject(SimplePhysique.class).map(physique ->
                ZenithTooltipValue.rows(combinedStatRows(physique.statModifiers()))
        );
    }

    private static Optional<ZenithTooltipValue> physiqueAffinities(
            ZenithTooltipContext context
    ) {
        if (context.registryAccess().isEmpty()) {
            return Optional.empty();
        }

        RegistryAccess access = context.registryAccess().orElseThrow();
        return context.subject(SimplePhysique.class).map(physique ->
                ZenithTooltipValue.rows(combinedAffinityRows(physique.pathBonusModifiers(), access))
        );
    }

    private static Optional<ZenithTooltipValue> bloodlinePurity(
            ZenithTooltipContext context
    ) {
        if (context.subject(Bloodline.class).isEmpty()) {
            return Optional.empty();
        }

        int purity = context.stack().getOrDefault(
                AscensionComponents.PURITY,
                1
        );

        purity = Math.max(1, Math.min(100, purity));

        return Optional.of(
                ZenithTooltipValue.progress(
                        purity,
                        100,
                        Component.translatable(
                                "ascension.tooltip.value.percent",
                                purity
                        )
                )
        );
    }

    private static List<ZenithTooltipValue.Row> combinedStatRows(Map<Identifier, ModifierHolder<Double>> modifiers) {
        Map<Identifier, List<String>> values = new TreeMap<>(Comparator.comparing(Identifier::toString));
        Map<Identifier, Double> tones = new java.util.HashMap<>();

        modifiers.forEach((stat, holder) -> {
            addModifiers(values, tones, stat, holder.flat(), false);
            addModifiers(values, tones, stat, holder.multiplier(), true);
        });

        return values.entrySet().stream()
                .map(entry -> ZenithTooltipValue.row(
                        statName(entry.getKey()),
                        Component.literal(String.join(" · ", entry.getValue())),
                        tone(tones.getOrDefault(entry.getKey(), 0.0))
                ))
                .toList();
    }

    private static List<ZenithTooltipValue.Row> combinedAffinityRows(Map<PathBonus, ModifierHolder<Double>> modifiers, RegistryAccess access) {
        Map<Identifier, List<String>> values = new TreeMap<>(Comparator.comparing(Identifier::toString));
        Map<Identifier, Double> tones = new java.util.HashMap<>();

        modifiers.entrySet().stream()
                .filter(entry -> entry.getKey().category().equals(AscensionOriginSourceHelper.AFFINITY_CATEGORY))
                .sorted(Comparator.comparing(entry -> entry.getKey().path().toString()))
                .forEach(entry -> {
                    Identifier path = entry.getKey().path();
                    ModifierHolder<Double> holder = entry.getValue();
                    addModifiers(values, tones, path, holder.flat(), false);
                    addModifiers(values, tones, path, holder.multiplier(), true);
                });

        return values.entrySet().stream()
                .map(entry -> ZenithTooltipValue.row(
                        pathName(entry.getKey(), access),
                        Component.literal(String.join(" · ", entry.getValue())),
                        tone(tones.getOrDefault(entry.getKey(), 0.0))
                ))
                .toList();
    }

    private static void addModifiers(
            Map<Identifier, List<String>> values,
            Map<Identifier, Double> tones,
            Identifier key,
            Collection<Modifier<Double>> modifiers,
            boolean multiplier
    ) {
        modifiers.stream()
                .sorted(Comparator.comparing(modifier -> modifier.id().toString()))
                .forEach(modifier -> {
                    values.computeIfAbsent(key, ignored -> new ArrayList<>()).add(formatModifier(modifier, multiplier));
                    tones.merge(key, modifier.value(), AscensionTooltipValueSources::mergeTone);
                });
    }

    private static double mergeTone(double current, double next) {
        if (current == 0.0) {
            return next;
        }
        if (next == 0.0) {
            return current;
        }
        return Math.signum(current) == Math.signum(next) ? current : 0.0;
    }

    private static List<ZenithTooltipElement> alchemyTechniqueElements(ZenithTooltipContext context) {
        return context.subject(AlchemyTechnique.class).map(technique -> {
            AlchemyTechnique.Refinement method = technique.refinement();
            List<ZenithTooltipValue.Row> values = new ArrayList<>();
            values.add(ZenithTooltipValue.row(
                    Component.translatable("ascension.alchemy.technique.stage"),
                    Component.literal(switch (method.stage()) {
                        case EXTRACTION -> "Extraction";
                        case HEATING -> "Heating";
                        case STABILIZATION -> "Stabilization";
                        case CONDENSATION -> "Condensation";
                    }), ZenithTooltipValue.Tone.SPECIAL));
            values.add(ZenithTooltipValue.row(
                    Component.translatable("ascension.alchemy.technique.access"),
                    Component.translatable(technique.basic() ? "ascension.alchemy.technique.basic" : "ascension.alchemy.technique.specialized"),
                    ZenithTooltipValue.Tone.NEUTRAL));
            if (!technique.basic()) {
                values.add(ZenithTooltipValue.row(
                        Component.translatable("ascension.alchemy.technique.known_limit"),
                        Component.literal(Integer.toString(AlchemyTechnique.MAX_LEARNED_SPECIALIZED)),
                        ZenithTooltipValue.Tone.NEUTRAL));
            }
            if (method.heat() != 1.0D) alchemyModifier(values, "Heat", method.heat(), true);
            if (method.control() != 2.5D) alchemyModifier(values, "Control", method.control(), true);
            if (method.yield() != 1.0D) alchemyModifier(values, "Pill yield", method.yield(), true);
            if (method.purityDelta() != 0.0D) alchemyModifier(values, "Purity", method.purityDelta(), false);
            if (method.instabilityDelta() != 0.0D) alchemyPenaltyModifier(values, "Instability", method.instabilityDelta());
            if (method.toxicityDelta() != 0.0D) alchemyPenaltyModifier(values, "Toxicity", method.toxicityDelta());
            if (method.safeEnergyBonus() != 0.0D) alchemyFlatModifier(values, "Safe energy", method.safeEnergyBonus());
            if (method.explosionEnergyBonus() != 0.0D) alchemyFlatModifier(values, "Explosion tolerance", method.explosionEnergyBonus());
            if (method.qualityBonus() != 0.0D) alchemyModifier(values, "Quality", method.qualityBonus(), false);
            if (method.focusPrecision() != 0.0D) alchemyModifier(values, "Focus precision", method.focusPrecision(), false);
            return values.stream()
                    .map(row -> (ZenithTooltipElement) new RowElement(
                            ZenithTooltipText.resolved(row.left()), ZenithTooltipText.resolved(row.right()),
                            ZenithTooltipColor.TEXT, toneColor(row.tone())))
                    .toList();
        }).orElseGet(List::of);
    }

    private static void alchemyFlatModifier(List<ZenithTooltipValue.Row> values, String name, double amount) {
        values.add(ZenithTooltipValue.row(Component.literal(name),
                Component.literal(String.format(java.util.Locale.ROOT, "%+.2f", amount)),
                amount > 0.0D ? ZenithTooltipValue.Tone.POSITIVE : ZenithTooltipValue.Tone.NEGATIVE));
    }

    private static void alchemyPenaltyModifier(List<ZenithTooltipValue.Row> values, String name, double amount) {
        values.add(ZenithTooltipValue.row(Component.literal(name),
                Component.literal(String.format(java.util.Locale.ROOT, "%+.1f%%", amount * 100.0D)),
                amount < 0.0D ? ZenithTooltipValue.Tone.POSITIVE : ZenithTooltipValue.Tone.NEGATIVE));
    }

    private static void alchemyModifier(List<ZenithTooltipValue.Row> values, String name, double amount, boolean multiplier) {
        String formatted = multiplier
                ? String.format(java.util.Locale.ROOT, "%.2fx", amount)
                : String.format(java.util.Locale.ROOT, "%+.1f%%", amount * 100.0D);
        values.add(ZenithTooltipValue.row(Component.literal(name), Component.literal(formatted),
                amount > (multiplier ? 1.0D : 0.0D) ? ZenithTooltipValue.Tone.POSITIVE : ZenithTooltipValue.Tone.NEGATIVE));
    }

    private static List<ZenithTooltipElement> techniqueMetadataElements(ZenithTooltipContext context) {
        Optional<SimpleTechnique> technique = context.subject(SimpleTechnique.class);
        if (technique.isEmpty() || technique.get().getCultivationPaths().isEmpty() || context.registryAccess().isEmpty()) {
            return List.of();
        }
        RegistryAccess access = context.registryAccess().orElseThrow();
        SimpleTechnique definition = technique.get();
        MutableComponent paths = Component.empty();
        for (int index = 0; index < definition.getCultivationPaths().size(); index++) {
            Identifier path = definition.getCultivationPaths().get(index);
            if (index > 0) paths.append(", ");
            paths.append(pathName(path, access));
        }
        List<ZenithTooltipElement> result = new ArrayList<>();
        result.add(new RowElement(
                ZenithTooltipText.resolved(Component.translatable("ascension.tooltip.technique.paths")),
                ZenithTooltipText.resolved(paths),
                ZenithTooltipColor.ACCENT, ZenithTooltipColor.TEXT));
        result.addAll(techniqueMaximumRealmElements(context));
        result.addAll(techniqueRefinementElements(context));
        return List.copyOf(result);
    }

    private static List<ZenithTooltipElement> techniqueMaximumRealmElements(ZenithTooltipContext context) {
        Optional<SimpleTechnique> technique = context.subject(SimpleTechnique.class);
        if (technique.isEmpty() || context.registryAccess().isEmpty()) return List.of();
        SimpleTechnique definition = technique.orElseThrow();
        RegistryAccess access = context.registryAccess().orElseThrow();
        List<ZenithTooltipElement> result = new ArrayList<>();
        for (Identifier pathId : definition.getCultivationPaths()) {
            Path<?> path = CoreRegistries.safeAccess(CoreRegistries.PATH_REGISTRY, pathId, access);
            if (path == null) continue;
            Realm limit = definition.getCultivationLimit(pathId, path);
            if (limit == null) continue;
            Component label = Component.translatable("ascension.tooltip.technique.maximum_realm");
            if (definition.getCultivationPaths().size() > 1) {
                label = Component.empty().append(label).append(" (").append(pathName(pathId, access)).append(")");
            }
            result.add(new RowElement(ZenithTooltipText.resolved(label),
                    ZenithTooltipText.resolved(Component.translatable("ascension.tooltip.technique.realm_limit",
                            limit.majorRealm() + 1, limit.minorRealm() + 1)),
                    ZenithTooltipColor.ACCENT, ZenithTooltipColor.TEXT));
        }
        return List.copyOf(result);
    }

    private static List<ZenithTooltipElement> techniqueRefinementElements(ZenithTooltipContext context) {
        Optional<SimpleTechnique> subject = context.subject(SimpleTechnique.class);
        if (subject.isEmpty() || !(subject.get() instanceof RealmRefinementTechnique technique)
                || context.registryAccess().isEmpty()) return List.of();
        RegistryAccess access = context.registryAccess().orElseThrow();
        List<ZenithTooltipElement> rows = new ArrayList<>();
        for (Identifier pathId : technique.getCultivationPaths()) {
            Path<?> path = CoreRegistries.safeAccess(CoreRegistries.PATH_REGISTRY, pathId, access);
            if (!(path instanceof SimplePath)) continue;
            Realm limit = technique.getCultivationLimit(pathId, path);
            technique.refinements().stream()
                    .sorted(Comparator.comparingInt(RealmRefinementTechnique.Refinement::realm))
                    .forEach(refinement -> {
                        int major = refinement.realm();
                        if (major >= path.getMaxMajorRealm() || (limit != null && major > limit.majorRealm())
                                || refinement.minorLimit() <= path.getMaxMinorRealm(major)) return;
                        Component label = path.getMajorRealmName(major);
                        if (technique.getCultivationPaths().size() > 1) {
                            label = Component.empty().append(pathName(pathId, access)).append(": ").append(label);
                        }
                        rows.add(new RowElement(ZenithTooltipText.resolved(label),
                                ZenithTooltipText.resolved(Component.translatable("ascension.tooltip.technique.refinement_stages",
                                        refinement.minorLimit() + 1)),
                                ZenithTooltipColor.TEXT, ZenithTooltipColor.ACCENT));
                    });
        }
        if (rows.isEmpty()) return List.of();
        rows.addFirst(headerRow(Component.translatable("ascension.tooltip.technique.refinements")));
        return List.copyOf(rows);
    }

    private static List<ZenithTooltipElement> techniqueProgressionElements(
            ZenithTooltipContext context
    ) {
        Optional<SimpleTechnique> technique = context.subject(SimpleTechnique.class);
        if (technique.isEmpty() || context.registryAccess().isEmpty()) {
            return List.of();
        }

        List<ProgressActionDescription> descriptions = actionDescriptions(
                technique.orElseThrow().getOnAddedActions().actions(),
                context.registryAccess().orElseThrow()
        );
        List<ZenithTooltipElement> elements = new ArrayList<>();
        if (!descriptions.isEmpty()) {
            elements.add(headerRow(Component.translatable("ascension.tooltip.progression.condition.on_learn")));
            elements.addAll(descriptionRows(descriptions));
        }
        SimpleTechnique definition = technique.orElseThrow();
        List<ZenithTooltipElement> minorRows = new ArrayList<>();
        List<ZenithTooltipElement> majorRows = new ArrayList<>();
        definition.getStatsPerRealm().entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Identifier::toString)))
                .forEach(entry -> {
                    TechniqueRealmStatRate rate = entry.getValue().resolve(context.registryAccess().orElseThrow());
                    Component name = statName(entry.getKey());
                    Identifier path = rate.path().orElseGet(() -> definition.getCultivationPaths().isEmpty()
                            ? null : definition.getCultivationPaths().getFirst());
                    if (path != null && definition.getCultivationPaths().size() > 1) {
                        name = Component.translatable("ascension.tooltip.technique.stat_path",
                                name, pathName(path, context.registryAccess().orElseThrow()));
                    }
                    if (rate.flat() != 0.0D) {
                        minorRows.add(new RowElement(ZenithTooltipText.resolved(name),
                                ZenithTooltipText.resolved(Component.literal(signedNumber(rate.flat()))),
                                ZenithTooltipColor.TEXT, rate.flat() > 0.0D ? ZenithTooltipColor.POSITIVE : ZenithTooltipColor.NEGATIVE));
                    }
                    if (rate.multiplier() != 0.0D) {
                        majorRows.add(new RowElement(ZenithTooltipText.resolved(name),
                                ZenithTooltipText.resolved(Component.literal(signedNumber(rate.multiplier() * 100.0D) + "%")),
                                ZenithTooltipColor.TEXT, rate.multiplier() > 0.0D ? ZenithTooltipColor.POSITIVE : ZenithTooltipColor.NEGATIVE));
                    }
                });
        if (!minorRows.isEmpty()) {
            elements.add(headerRow(Component.translatable("ascension.tooltip.progression.condition.each_minor_realm")));
            elements.addAll(minorRows);
        }
        if (!majorRows.isEmpty()) {
            elements.add(headerRow(Component.translatable("ascension.tooltip.progression.condition.each_major_realm")));
            elements.addAll(majorRows);
        }
        for (TechniqueRealmStatBonus bonus : definition.getRealmStatGrowth()) {
            List<ProgressActionDescription> growthDescriptions = bonus.descriptionAction()
                    .getDescriptions(context.registryAccess().orElseThrow());
            if (growthDescriptions.isEmpty()) continue;
            Path<?> path = CoreRegistries.safeAccess(CoreRegistries.PATH_REGISTRY, bonus.path(),
                    context.registryAccess().orElseThrow());
            Component pathName = path == null ? Component.literal(bonus.path().toString()) : path.getName(null);
            elements.add(headerRow(Component.translatable("ascension.tooltip.progression.condition.technique_realm",
                    pathName, bonus.realm().majorRealm() + 1, bonus.realm().minorRealm() + 1)));
            elements.addAll(descriptionRows(growthDescriptions));
        }
        return List.copyOf(elements);
    }

    private static List<ZenithTooltipElement> bloodlinePurityElements(
            ZenithTooltipContext context
    ) {
        Optional<SimpleBloodline> bloodline = context.subject(SimpleBloodline.class);
        if (bloodline.isEmpty() || context.registryAccess().isEmpty()) {
            return List.of();
        }

        return progressionElements(
                bloodline.orElseThrow().getHolder(),
                context.registryAccess().orElseThrow()
        );
    }

    private static List<ZenithTooltipElement> progressionElements(
            ProgressActionHolder holder,
            RegistryAccess access
    ) {
        List<ZenithTooltipElement> elements = new ArrayList<>();

        for (Pair<ProgressActionConditionReference, List<ProgressActionReference>> listener
                : holder.listeners()) {
            ProgressActionCondition condition = listener.getFirst().resolve(access);
            if (condition == null) {
                continue;
            }

            List<ProgressActionDescription> descriptions = actionDescriptions(listener.getSecond(), access);
            if (descriptions.isEmpty()) {
                continue;
            }

            elements.add(headerRow(condition.getDescription(access)));
            elements.addAll(descriptionRows(descriptions));
        }

        return List.copyOf(elements);
    }

    private static List<ProgressActionDescription> actionDescriptions(
            List<ProgressActionReference> actions,
            RegistryAccess access
    ) {
        List<ProgressActionDescription> descriptions = new ArrayList<>();
        for (ProgressActionReference actionReference : actions) {
            ProgressAction action = actionReference.resolve(access);
            if (action != null) {
                descriptions.addAll(action.getDescriptions(access));
            }
        }
        return descriptions;
    }

    private static ZenithTooltipElement headerRow(Component label) {
        return new RowElement(
                ZenithTooltipText.resolved(label),
                ZenithTooltipText.resolved(Component.empty()),
                ZenithTooltipColor.ACCENT,
                ZenithTooltipColor.MUTED
        );
    }

    private static List<ZenithTooltipElement> descriptionRows(List<ProgressActionDescription> descriptions) {
        List<ZenithTooltipElement> elements = new ArrayList<>();
        for (ProgressActionDescription description : descriptions) {
            elements.add(new RowElement(
                    ZenithTooltipText.resolved(description.label()),
                    ZenithTooltipText.resolved(description.value()),
                    ZenithTooltipColor.TEXT,
                    toneColor(description.tone())
            ));
        }
        return elements;
    }

    private static List<ZenithTooltipElement> herbAlchemyDetails(ZenithTooltipContext context) {
        if (!(context.stack().getItem() instanceof HerbItem)) return List.of();
        return AlchemyMaterials.resolve(context.stack(), AlchemyContext.EMPTY).map(material -> {
            List<ZenithTooltipValue.Row> values = new ArrayList<>();
            values.add(ZenithTooltipValue.row(Component.translatable("ascension.alchemy.herb.purity"),
                    Component.literal(Math.round(material.purity() * 100.0D) + "%"), ZenithTooltipValue.Tone.NEUTRAL));
            values.add(ZenithTooltipValue.row(Component.translatable("ascension.alchemy.herb.instability"),
                    Component.literal(String.format(java.util.Locale.ROOT, "%.2f", material.instability())),
                    ZenithTooltipValue.Tone.NEUTRAL));
            material.essence().properties().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(Comparator.comparing(Identifier::toString)))
                    .forEach(entry -> values.add(ZenithTooltipValue.row(
                            Component.literal(readableProperty(entry.getKey())),
                            Component.literal(String.format(java.util.Locale.ROOT, "%.2f", entry.getValue())),
                            ZenithTooltipValue.Tone.POSITIVE)));
            material.essence().affinities().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(Comparator.comparing(Identifier::toString)))
                    .forEach(entry -> values.add(ZenithTooltipValue.row(
                            Component.literal(readableProperty(entry.getKey()) + " (Qi)"),
                            Component.literal(String.format(java.util.Locale.ROOT, "%.2f", entry.getValue())),
                            ZenithTooltipValue.Tone.SPECIAL)));
            return values.stream().map(row -> (ZenithTooltipElement) new RowElement(
                    ZenithTooltipText.resolved(row.left()), ZenithTooltipText.resolved(row.right()),
                    ZenithTooltipColor.TEXT, toneColor(row.tone()))).toList();
        }).orElseGet(List::of);
    }

    private static String readableProperty(Identifier id) {
        String raw = id.getPath();
        String part = raw.substring(raw.lastIndexOf('/') + 1).replace('_', ' ');
        return part.isEmpty() ? raw : Character.toUpperCase(part.charAt(0)) + part.substring(1);
    }

    private static Optional<ZenithTooltipValue> herbAge(ZenithTooltipContext context) {
        return herbContext(context).map(herb -> ZenithTooltipValue.text(
                Component.translatable(
                        "ascension.herb.tooltip.age_value",
                        herb.definition().ageThreshold(herb.data().ageTier()).years()
                )
        ));
    }

    private static Optional<ZenithTooltipValue> herbQuality(ZenithTooltipContext context) {
        return herbContext(context).map(herb -> {
            HerbDefinition.Quality quality = HerbDefinition.Quality.byTier(herb.data().qualityTier());
            String key = "ascension.herb.quality." + quality.name().toLowerCase(java.util.Locale.ROOT);
            return ZenithTooltipValue.text(Component.translatable(key));
        });
    }

    private static List<ZenithTooltipElement> herbQualityBadge(ZenithTooltipContext context) {
        return herbContext(context)
                .map(herb -> {
                    HerbDefinition.Quality quality = HerbDefinition.Quality.byTier(herb.data().qualityTier());
                    String key = "ascension.herb.quality." + quality.name().toLowerCase(java.util.Locale.ROOT);
                    ZenithTooltipColor color = herbQualityColor(quality);

                    BadgeElement badge = new BadgeElement(
                            ZenithTooltipText.resolved(Component.translatable(key)),
                            color,
                            ZenithTooltipColor.BACKGROUND,
                            color
                    ).withBackgroundGradient(
                            BadgeElement.GradientDirection.HORIZONTAL,
                            ZenithTooltipColor.BACKGROUND,
                            ZenithTooltipColor.BORDER_BOTTOM
                    );

                    return List.<ZenithTooltipElement>of(new BadgeRowElement(List.of(badge)));
                })
                .orElseGet(List::of);
    }

    private static ZenithTooltipColor herbQualityColor(HerbDefinition.Quality quality) {
        return switch (quality) {
            case POOR -> ZenithTooltipColor.MUTED;
            case COMMON -> ZenithTooltipColor.TEXT;
            case GOOD -> ZenithTooltipColor.POSITIVE;
            case SUPERIOR -> ZenithTooltipColor.ACCENT;
            case PERFECT -> ZenithTooltipColor.WARNING;
        };
    }

    private static List<ZenithTooltipElement> herbRelatedTypeBadge(ZenithTooltipContext context) {
        return AscensionHerbRelatedTooltipProvider.resolve(context.stack())
                .map(info -> {
                    BadgeElement badge = new BadgeElement(
                            ZenithTooltipText.resolved(Component.translatable(info.kind().typeKey())),
                            ZenithTooltipColor.ACCENT,
                            ZenithTooltipColor.BACKGROUND,
                            ZenithTooltipColor.ACCENT
                    ).withBackgroundGradient(
                            BadgeElement.GradientDirection.HORIZONTAL,
                            ZenithTooltipColor.BACKGROUND,
                            ZenithTooltipColor.BORDER_BOTTOM
                    );

                    return List.<ZenithTooltipElement>of(new BadgeRowElement(List.of(badge)));
                })
                .orElseGet(List::of);
    }

    private static List<ZenithTooltipElement> herbRelatedTargetRow(ZenithTooltipContext context) {
        return AscensionHerbRelatedTooltipProvider.resolve(context.stack())
                .map(info -> List.<ZenithTooltipElement>of(new RowElement(
                        ZenithTooltipText.resolved(Component.translatable(info.kind().targetLabelKey())),
                        ZenithTooltipText.resolved(new net.minecraft.world.item.ItemStack(info.targetItem()).getHoverName()),
                        ZenithTooltipColor.TEXT,
                        ZenithTooltipColor.ACCENT
                )))
                .orElseGet(List::of);
    }

    private static List<ZenithTooltipElement> pillBadges(ZenithTooltipContext context) {
        return pillData(context)
                .map(data -> {
                    Component rankName = Component.translatable(
                            "zenith." + data.rank().getNamespace() + ".tier." + data.rank().getPath()
                    );

                    BadgeElement rankBadge = new BadgeElement(
                            ZenithTooltipText.resolved(Component.translatable(
                                    "ascension.pill.tooltip.rank_badge",
                                    rankName
                            )),
                            ZenithTooltipColor.ACCENT,
                            ZenithTooltipColor.BACKGROUND,
                            ZenithTooltipColor.ACCENT
                    ).withBackgroundGradient(
                            BadgeElement.GradientDirection.HORIZONTAL,
                            ZenithTooltipColor.BACKGROUND,
                            ZenithTooltipColor.BORDER_BOTTOM
                    );

                    ZenithTooltipColor gradeColor = switch (data.grade()) {
                        case LOW -> ZenithTooltipColor.MUTED;
                        case MID -> ZenithTooltipColor.TEXT;
                        case HIGH -> ZenithTooltipColor.POSITIVE;
                        case PEAK -> ZenithTooltipColor.ACCENT;
                        case SUPREME -> ZenithTooltipColor.WARNING;
                    };

                    BadgeElement gradeBadge = new BadgeElement(
                            ZenithTooltipText.resolved(Component.translatable(data.grade().translationKey())),
                            gradeColor,
                            ZenithTooltipColor.BACKGROUND,
                            gradeColor
                    ).withBackgroundGradient(
                            BadgeElement.GradientDirection.HORIZONTAL,
                            ZenithTooltipColor.BACKGROUND,
                            ZenithTooltipColor.BORDER_BOTTOM
                    );

                    return List.<ZenithTooltipElement>of(new BadgeRowElement(List.of(rankBadge, gradeBadge)));
                })
                .orElseGet(List::of);
    }

    private static Optional<ZenithTooltipValue> pillGrade(ZenithTooltipContext context) {
        return pillData(context).map(data -> ZenithTooltipValue.text(
                Component.translatable(data.grade().translationKey())
        ));
    }

    private static Optional<ZenithTooltipValue> pillEffect(ZenithTooltipContext context) {
        return pillData(context).map(data -> {
            MedicinalProfile profile = context.stack().get(AscensionComponents.MEDICINAL_PILL.get());
            if (profile == null) return ZenithTooltipValue.text(Component.translatable("ascension.alchemy.pill.inert"));
            net.minecraft.network.chat.MutableComponent lines = Component.empty();
            double vitality = MedicinalDecay.vitality(context.stack(), tooltipTime(context));
            RegistryAccess access = context.registryAccess().orElseGet(() -> {
                var level = net.minecraft.client.Minecraft.getInstance().level;
                return level == null ? null : level.registryAccess();
            });
            Registry<MedicinalEffectDefinition> definitions = access == null
                    ? null : MedicinalRegistries.EFFECTS.get(access);
            var viewer = net.minecraft.client.Minecraft.getInstance().player;
            OriginSource source = viewer == null ? null : AscensionOriginSourceHelper.getEntitySource(viewer);
            double absorption = viewer == null
                    ? 0.90D * (0.60D + 0.40D * profile.composition().substance().purity())
                    : MedicinalConsumptionService.absorption(profile, viewer, true);
            int tier = profile.composition().substance().rankTier();
            for (MedicinalProfile.Effect effect : profile.effects()) {
                if (!lines.getSiblings().isEmpty()) lines.append("\n");
                String name = effect.id().getPath().replace('/', '.');
                double potency = effect.potency() * (effect.adverse() ? 1.0D : vitality);
                MedicinalEffectDefinition definition = definitions == null ? null : definitions.getValue(effect.id());
                net.minecraft.network.chat.MutableComponent detail = Component.literal(effect.adverse() ? "− " : "+ ")
                        .append(Component.translatable("ascension.alchemy.effect." + name));
                if (!effect.adverse() && definition != null
                        && definition.application().action().equals("cultivation")) {
                    double base = MedicinalCultivationGain.baseFraction(
                            tier, potency, definition.application().scale(), absorption);
                    double effectiveness = 1.0D;
                    if (source != null && definition.application().path().isPresent()) {
                        PathInstance<?> path = AscensionOriginSourceHelper.getPathInstance(
                                source, definition.application().path().get());
                        if (path != null) effectiveness = MedicinalCultivationGain.realmEffectiveness(
                                tier, path.getCurrentMajorRealm());
                    }
                    detail.append(" " + String.format(java.util.Locale.ROOT, "%.2f%%", base * effectiveness * 100.0D));
                    if (effectiveness < 1.0D) {
                        detail.append(Component.translatable("ascension.alchemy.pill.realm_adjusted",
                                String.format(java.util.Locale.ROOT, "%.2f", base * 100.0D)));
                    }
                } else {
                    detail.append(" " + String.format(java.util.Locale.ROOT, "%.2f", potency)
                            + (effect.durationTicks() > 0 ? " (" + Math.round(effect.durationTicks() * (effect.adverse() ? 1.0D : vitality)) / 20 + "s)" : ""));
                }
                lines.append(detail.withStyle(effect.adverse()
                        ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.GREEN));
            }
            return ZenithTooltipValue.text(lines.getSiblings().isEmpty()
                    ? Component.translatable("ascension.alchemy.pill.inert") : lines);
        });
    }

    private static Optional<ZenithTooltipValue> pillImpurities(ZenithTooltipContext context) {
        MedicinalProfile profile = context.stack().get(AscensionComponents.MEDICINAL_PILL.get());
        if (!(context.stack().getItem() instanceof ProceduralPillItem) || profile == null) {
            return Optional.empty();
        }
        double amount = MedicinalImpurities.contaminants(profile, true);
        amount *= net.zic.ascension.Config.ALCHEMY_SERVER.IMPURITY_GAIN_MULTIPLIER.get();
        return Optional.of(ZenithTooltipValue.text(Component.translatable(
                "ascension.alchemy.pill.impurities",
                String.format(java.util.Locale.ROOT, "%.2f", amount))));
    }

    private static long tooltipTime(ZenithTooltipContext context) {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft.level != null) return MedicinalDecay.now(minecraft.level);
        MedicinalDecay.State state = context.stack().get(AscensionComponents.MEDICINAL_DECAY.get());
        return state == null ? 0L : state.checkedAt();
    }

    private static Optional<ZenithTooltipValue> pillDecay(ZenithTooltipContext context) {
        MedicinalProfile profile = context.stack().get(AscensionComponents.MEDICINAL_PILL.get());
        if (profile == null) return Optional.empty();
        long now = tooltipTime(context);
        MedicinalDecay.State state = context.stack().get(AscensionComponents.MEDICINAL_DECAY.get());
        if (state == null) state = MedicinalDecay.fresh(now);
        double vitality = MedicinalDecay.vitality(profile, state, now);
        if (vitality <= MedicinalDecay.EXPIRE_AT) {
            return Optional.of(ZenithTooltipValue.text(Component.translatable("ascension.alchemy.pill.expired")));
        }
        long remaining = MedicinalDecay.ticksUntilExpiry(profile, state, now);
        Component time = remaining == Long.MAX_VALUE
                ? Component.translatable("ascension.alchemy.pill.preserved")
                : Component.literal(remaining >= 24000L
                        ? String.format(java.util.Locale.ROOT, "~%.1f days", remaining / 24000.0D)
                        : remaining >= 1000L
                        ? String.format(java.util.Locale.ROOT, "~%.1f hours", remaining / 1000.0D)
                        : String.format(java.util.Locale.ROOT, "~%ds", remaining / 20L));
        return Optional.of(ZenithTooltipValue.text(Component.translatable("ascension.alchemy.pill.vitality",
                Math.round(vitality * 100.0D), time)));
    }

    private static Optional<ItemStack> jadeBottlePill(ZenithTooltipContext context) {
        return context.stack().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                .allItemsCopyStream()
                .filter(stack -> !stack.isEmpty())
                .findFirst();
    }

    private static Optional<ZenithTooltipValue> jadeBottleContents(ZenithTooltipContext context) {
        Component contained = jadeBottlePill(context)
                .map(stack -> stack.getCount() > 1
                        ? stack.getHoverName().copy().append(" ×" + stack.getCount())
                        : stack.getHoverName())
                .orElseGet(() -> Component.translatable("ascension.tooltip.jade_bottle.empty"));
        return Optional.of(ZenithTooltipValue.text(contained));
    }

    private static Optional<ZenithTooltipValue> jadeBottleExpiration(ZenithTooltipContext context) {
        Component expiration = jadeBottlePill(context).map(stack -> {
            if (stack.is(ModItems.PILL_RESIDUE.get())) {
                return Component.translatable("ascension.tooltip.jade_bottle.expired");
            }
            MedicinalProfile profile = stack.get(AscensionComponents.MEDICINAL_PILL.get());
            if (profile == null) return Component.translatable("ascension.tooltip.jade_bottle.not_applicable");
            long now = tooltipTime(context);
            MedicinalDecay.State state = stack.get(AscensionComponents.MEDICINAL_DECAY.get());
            if (state == null) state = MedicinalDecay.fresh(now);
            if (MedicinalDecay.vitality(profile, state, now) <= MedicinalDecay.EXPIRE_AT) {
                return Component.translatable("ascension.tooltip.jade_bottle.expired");
            }
            long remaining = MedicinalDecay.ticksUntilExpiry(profile, state, now);
            if (remaining == Long.MAX_VALUE) return Component.translatable("ascension.alchemy.pill.preserved");
            return Component.literal(remaining >= 24000L
                    ? String.format(java.util.Locale.ROOT, "~%.1f days", remaining / 24000.0D)
                    : remaining >= 1000L
                    ? String.format(java.util.Locale.ROOT, "~%.1f hours", remaining / 1000.0D)
                    : String.format(java.util.Locale.ROOT, "~%ds", remaining / 20L));
        }).orElseGet(() -> Component.translatable("ascension.tooltip.jade_bottle.not_applicable"));
        return Optional.of(ZenithTooltipValue.text(expiration));
    }

    private static Optional<AscensionComponents.PillData> pillData(ZenithTooltipContext context) {
        if (!(context.stack().getItem() instanceof ProceduralPillItem)) return Optional.empty();
        return Optional.of(context.stack().getOrDefault(
                AscensionComponents.PILL_DATA.get(), AscensionComponents.PillData.DEFAULT));
    }

    private static Optional<ZenithTooltipValue> herbEffect(ZenithTooltipContext context) {
        if (!(context.stack().getItem() instanceof HerbItem) || context.registryAccess().isEmpty()) {
            return Optional.empty();
        }
        MedicinalProfile profile = net.zic.ascension.api.ascension.core.alchemy.medicinal.MedicinalHerbConsumption
                .profile(context.stack(), context.registryAccess().orElseThrow());
        if (profile.effects().isEmpty()) {
            return Optional.of(ZenithTooltipValue.text(Component.translatable("ascension.alchemy.pill.inert")));
        }
        net.minecraft.network.chat.MutableComponent lines = Component.empty();
        for (MedicinalProfile.Effect effect : profile.effects()) {
            if (!lines.getSiblings().isEmpty()) lines.append("\n");
            lines.append(Component.literal(effect.adverse() ? "− " : "+ ")
                    .append(Component.translatable("ascension.alchemy.effect." + effect.id().getPath().replace('/', '.')))
                    .append(" " + String.format(java.util.Locale.ROOT, "%.2f", effect.potency() * (effect.adverse() ? 1.30D : 0.28D)))
                    .withStyle(effect.adverse() ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.GREEN));
        }
        return Optional.of(ZenithTooltipValue.text(lines));
    }

    private static Optional<ZenithTooltipValue> herbOrigin(ZenithTooltipContext context) {
        return herbContext(context).map(herb -> ZenithTooltipValue.text(
                Component.translatable(herb.data().wild() ? "ascension.herb.origin.wild" : "ascension.herb.origin.cultivated")
        ));
    }

    private static Optional<HerbContext> herbContext(ZenithTooltipContext context) {
        if (!(context.stack().getItem() instanceof HerbItem herbItem)) {
            return Optional.empty();
        }

        return Optional.of(new HerbContext(herbItem.definition(), herbItem.data(context.stack())));
    }

    private static Component statName(Identifier id) {
        Stat stat = ZenithRegistries.STAT_REGISTRY.getValue(id);

        return stat == null
                ? Component.literal(humanName(id.getPath()))
                : stat.getName();
    }

    private static Component pathName(
            Identifier id,
            RegistryAccess access
    ) {
        Path<?> path = CoreRegistries.safeAccess(
                CoreRegistries.PATH_REGISTRY,
                id,
                access
        );

        return path == null
                ? Component.literal(humanName(id.getPath()))
                : path.getName(null);
    }

    private static String formatModifier(Modifier<Double> modifier, boolean multiplier) {
        return multiplier ? signedNumber(modifier.value() * 100.0) + "%" : signedNumber(modifier.value());
    }

    private static String signedNumber(double value) {
        String number = BigDecimal.valueOf(Math.abs(value))
                .stripTrailingZeros()
                .toPlainString();

        if (value > 0) {
            return "+" + number;
        }

        if (value < 0) {
            return "-" + number;
        }

        return number;
    }

    private static ZenithTooltipValue.Tone tone(double value) {
        if (value > 0) {
            return ZenithTooltipValue.Tone.POSITIVE;
        }

        if (value < 0) {
            return ZenithTooltipValue.Tone.NEGATIVE;
        }

        return ZenithTooltipValue.Tone.NEUTRAL;
    }

    private static String humanName(String value) {
        String path = value;
        int slash = path.lastIndexOf('/');

        if (slash >= 0 && slash + 1 < path.length()) {
            path = path.substring(slash + 1);
        }

        String[] words = path.replace('-', '_').split("_");
        StringJoiner result = new StringJoiner(" ");

        for (String word : words) {
            if (word.isBlank()) {
                continue;
            }

            result.add(
                    Character.toUpperCase(word.charAt(0))
                            + word.substring(1)
            );
        }

        return result.toString();
    }


    private record HerbContext(
            HerbDefinition definition,
            AscensionComponents.HerbData data
    ) {}

}

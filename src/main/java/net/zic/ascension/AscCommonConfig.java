package net.zic.ascension;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.zic.ascension.worldgen.dimension.inheritance.InheritanceTier;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AscCommonConfig {
    public static final ModConfigSpec SPEC;

    // ===== Gates / tier config =====
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.DoubleValue SPAWN_INTERVAL_MINUTES;
    private static final ModConfigSpec.IntValue MIN_DISTANCE;
    private static final ModConfigSpec.IntValue MAX_DISTANCE;
    private static final ModConfigSpec.IntValue MIN_PLAYERS_ONLINE;
    private static final ModConfigSpec.ConfigValue<String> SPAWN_DIMENSIONS;
    private static final ModConfigSpec.IntValue MAX_PLAYERS_IN_DIMENSION;
    private static final ModConfigSpec.IntValue WORK_BUDGET_MS;
    private static final Map<InheritanceTier, ModConfigSpec.DoubleValue> OPEN_MINUTES = new EnumMap<>(InheritanceTier.class);
    private static final Map<InheritanceTier, ModConfigSpec.DoubleValue> STAY_OPEN_MINUTES = new EnumMap<>(InheritanceTier.class);
    private static final Map<InheritanceTier, ModConfigSpec.IntValue> WEIGHTS = new EnumMap<>(InheritanceTier.class);
    private static final Map<InheritanceTier, ModConfigSpec.ConfigValue<String>> STRUCTURES = new EnumMap<>(InheritanceTier.class);

    private static final ModConfigSpec.IntValue EXIT_SCATTER_RADIUS;
    private static final ModConfigSpec.IntValue DEATH_COLLAPSE_SECONDS;
    private static final Map<InheritanceTier, ModConfigSpec.IntValue> COLLAPSE_SECONDS = new EnumMap<>(InheritanceTier.class);

    private static final Map<InheritanceTier, ModConfigSpec.IntValue> RECORD_SECONDS = new EnumMap<>(InheritanceTier.class);

    // ===== Merged sections (kept public for direct access) =====
    public static final ModConfigSpec.BooleanValue ARMOR_DURABILITY_LIMIT_ENABLED;
    public static final ModConfigSpec.DoubleValue ARMOR_DURABILITY_MAX_LOSS_PERCENT;
    public static final ModConfigSpec.IntValue ARMOR_DURABILITY_MIN_LOSS;
    public static final ModConfigSpec.BooleanValue WEAPON_PROJECTION_BLOCK_BREAKING;
    public static final ModConfigSpec.IntValue SKILL_HOT_BAR_SLOTS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        // ===== Gates =====
        builder.comment("Inheritance gates: space tears that appear near players and lead into the Inheritance dimension.",
                "Only one gate can exist at a time.").push("gates");
        ENABLED = builder.comment("Turn random gate spawning on or off. /inheritance spawn still works.")
                .define("enabled", true);
        SPAWN_INTERVAL_MINUTES = builder.comment("Minutes between random gate spawns.")
                .defineInRange("spawn_interval_minutes", 60.0D, 0.1D, 100000.0D);
        MIN_DISTANCE = builder.comment("Closest a new gate can appear to the chosen player, in blocks.")
                .defineInRange("min_distance", 32, 4, 1000);
        MAX_DISTANCE = builder.comment("Furthest a new gate can appear from the chosen player, in blocks.")
                .defineInRange("max_distance", 96, 8, 2000);
        MIN_PLAYERS_ONLINE = builder.comment("Gates only spawn while at least this many players are online.")
                .defineInRange("min_players_online", 1, 1, 1000);
        SPAWN_DIMENSIONS = builder.comment("Comma separated dimensions gates may appear in.")
                .define("spawn_dimensions", "minecraft:overworld");
        MAX_PLAYERS_IN_DIMENSION = builder.comment("Most players allowed in the Inheritance dimension at once, across all dungeons.")
                .defineInRange("max_players_in_dimension", 8, 1, 1000);
        builder.pop();

        // ===== Exits =====
        builder.comment("Leaving and collapsing dungeons.").push("exits");
        EXIT_SCATTER_RADIUS = builder.comment("Players leaving a dungeon land at a random safe spot within this many blocks of their return point. 0 = exact point.")
                .defineInRange("scatter_radius", 50, 0, 500);
        DEATH_COLLAPSE_SECONDS = builder.comment("Seconds before everyone else is thrown out after the Completion Mark holder dies inside.")
                .defineInRange("death_collapse_seconds", 20, 0, 3600);
        builder.pop();

        // ===== Performance =====
        builder.comment("Server load limits for dungeon resets.").push("performance");
        WORK_BUDGET_MS = builder.comment("Milliseconds per tick spent clearing and rebuilding dungeons. Lower is smoother, higher is faster.")
                .defineInRange("work_budget_ms", 3, 1, 40);
        builder.pop();

        // ===== Tiers =====
        builder.comment("Per tier: opening time, how long the gate then stays open, how often the tier is picked,",
                        "and the structures that tier may use. Each tier has its own list; a structure only counts for the first tier that lists it.")
                .push("tiers");
        for (InheritanceTier tier : InheritanceTier.values()) {
            builder.push(tier.id);
            OPEN_MINUTES.put(tier, builder.comment("Minutes until a gate of this tier is fully open.")
                    .defineInRange("open_minutes", tier.defaultOpenMinutes, 0.0D, 100000.0D));
            STAY_OPEN_MINUTES.put(tier, builder.comment("Minutes the gate stays open after opening before it collapses. 0 = never.")
                    .defineInRange("stay_open_minutes", 30.0D, 0.0D, 100000.0D));
            WEIGHTS.put(tier, builder.comment("Relative chance of this tier being picked. 0 disables the tier.")
                    .defineInRange("spawn_weight", tier.defaultWeight, 0, 100000));
            STRUCTURES.put(tier, builder.comment("Comma separated structure ids (file names in config/ascension/inheritance/structures) this tier may spawn.")
                    .define("structures", tier == InheritanceTier.ORDINARY ? "example_shrine" : ""));
            COLLAPSE_SECONDS.put(tier, builder.comment("Seconds the other players have left after the Completion Mark holder exits.")
                    .defineInRange("collapse_seconds", tier.defaultCollapseSeconds, 0, 3600));
            RECORD_SECONDS.put(tier, builder.comment("Seconds of holding right click needed to record a stele of this tier.")
                    .defineInRange("record_seconds", 10 + tier.ordinal() * 4, 1, 600));
            builder.pop();
        }
        builder.pop();

        // ===== SpiritStone namespace =====
        // NOTE: The original AscensionCommonConfig never popped "SpiritStone", so the merged
        // sections below live under "SpiritStone.<Section>.<key>" in the config file.
        // That behaviour is kept so existing player configs continue to resolve.
        builder.push("SpiritStone");
        builder.comment("qi capacity of spirit stones");
        // SPIRIT_STONE_CAPACITY = builder.define(...)  -- reserved for future use

        // ----- Armor durability -----
        builder.push("ArmorDurability");
        ARMOR_DURABILITY_LIMIT_ENABLED = builder
                .comment("Enable armor durability loss limiting [Default: true]")
                .define("enabled", true);
        ARMOR_DURABILITY_MAX_LOSS_PERCENT = builder
                .comment(
                        "Maximum percentage of an armor piece's max durability that can be lost from one hit.",
                        "Example: 0.01 = 1% max durability loss per hit.",
                        "Set lower for tougher armor durability. [Default: 0.01]"
                )
                .defineInRange("maxLossPercentPerHit", 0.01D, 0.0D, 1.0D);
        ARMOR_DURABILITY_MIN_LOSS = builder
                .comment(
                        "Minimum armor durability lost when armor is damaged.",
                        "Usually keep this at 1 so armor can still wear down. [Default: 1]"
                )
                .defineInRange("minLossPerHit", 1, 0, Integer.MAX_VALUE);
        builder.pop();

        // ----- Weapon projections -----
        builder.push("WeaponProjections");
        WEAPON_PROJECTION_BLOCK_BREAKING = builder
                .comment(
                        "Allow weapon projections to break blocks when their block_impact mode is 'break'.",
                        "Disable this to keep projection entity damage and collision while preventing terrain damage. [Default: true]"
                )
                .define("blockBreakingEnabled", true);
        builder.pop();

        // ----- Skill casting -----
        builder.push("SkillCasting");
        SKILL_HOT_BAR_SLOTS = builder
                .comment(
                        "Number of slots in the skill hot bar. Read on the server and synced to clients.",
                        "Lowering it drops skills slotted beyond the new size the next time a player loads. [Default: 6]"
                )
                .defineInRange("hotBarSlots", 6, 1, 12);
        builder.pop();

        // NOTE: "SpiritStone" is intentionally NOT popped (legacy behaviour, see above).

        SPEC = builder.build();
    }

    AscCommonConfig(ModConfigSpec.Builder commonBuilder) {
    }

    // ===== Getters =====

    public static boolean enabled() {
        return ENABLED.get();
    }

    public static long spawnIntervalTicks() {
        return Math.max(20L, Math.round(SPAWN_INTERVAL_MINUTES.get() * 1200.0D));
    }

    public static int minDistance() {
        return Math.min(MIN_DISTANCE.get(), MAX_DISTANCE.get());
    }

    public static int maxDistance() {
        return Math.max(MIN_DISTANCE.get(), MAX_DISTANCE.get());
    }

    public static int minPlayersOnline() {
        return MIN_PLAYERS_ONLINE.get();
    }

    public static Set<String> spawnDimensions() {
        return new HashSet<>(split(SPAWN_DIMENSIONS.get()));
    }

    public static int maxPlayersInDimension() {
        return MAX_PLAYERS_IN_DIMENSION.get();
    }

    public static int exitScatterRadius() {
        return EXIT_SCATTER_RADIUS.get();
    }

    public static int deathCollapseSeconds() {
        return DEATH_COLLAPSE_SECONDS.get();
    }

    public static int collapseSeconds(InheritanceTier tier) {
        return COLLAPSE_SECONDS.get(tier).get();
    }

    public static int recordSeconds(InheritanceTier tier) {
        return RECORD_SECONDS.get(tier).get();
    }

    public static long workBudgetNanos() {
        return WORK_BUDGET_MS.get() * 1_000_000L;
    }

    public static double openMinutes(InheritanceTier tier) {
        return OPEN_MINUTES.get(tier).get();
    }

    public static double stayOpenMinutes(InheritanceTier tier) {
        return STAY_OPEN_MINUTES.get(tier).get();
    }

    public static int weight(InheritanceTier tier) {
        return WEIGHTS.get(tier).get();
    }

    public static List<String> structureIds(InheritanceTier tier) {
        return split(STRUCTURES.get(tier).get());
    }

    private static List<String> split(String text) {
        return Arrays.stream(text.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
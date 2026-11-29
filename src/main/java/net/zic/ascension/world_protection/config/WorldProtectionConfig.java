package net.zic.ascension.world_protection.config;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public final class WorldProtectionConfig {
    public static final int DEFAULT_RESTORATION_DELAY_TICKS = 2400;
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.IntValue RESTORATION_DELAY_TICKS;
    public static final ModConfigSpec.BooleanValue ALLOW_CUSTOM_DELAY;
    public static final ModConfigSpec.BooleanValue EXTEND_ON_REPEATED_DAMAGE;
    public static final ModConfigSpec.IntValue MAX_PENDING_SNAPSHOTS;
    public static final ModConfigSpec.IntValue RESTORATION_ATTEMPTS_PER_TICK;
    public static final ModConfigSpec.BooleanValue PROTECT_INVENTORIES;
    public static final ModConfigSpec.BooleanValue PROTECT_UNBREAKABLE;
    public static final ModConfigSpec.BooleanValue PROTECT_FLUIDS;
    public static final ModConfigSpec.BooleanValue WHITELIST_ONLY;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> WHITELIST;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;
    public static final ModConfigSpec.BooleanValue PROTECT_PENDING_BLOCKS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("general");
        ENABLED = builder.define("enabled", true);
        builder.pop();

        builder.push("restoration");
        RESTORATION_DELAY_TICKS = builder.defineInRange("delay_ticks", DEFAULT_RESTORATION_DELAY_TICKS, 1, Integer.MAX_VALUE);
        ALLOW_CUSTOM_DELAY = builder.define("allow_custom_delay", false);
        EXTEND_ON_REPEATED_DAMAGE = builder.define("extend_on_repeated_damage", true);
        builder.pop();

        builder.push("performance");
        MAX_PENDING_SNAPSHOTS = builder.defineInRange("max_pending_snapshots", 100_000, 1, 10_000_000);
        RESTORATION_ATTEMPTS_PER_TICK = builder.defineInRange("restoration_attempts_per_tick", 128, 1, 65_536);
        builder.pop();

        builder.push("protection");
        PROTECT_INVENTORIES = builder.define("protect_inventories", true);
        PROTECT_UNBREAKABLE = builder.define("protect_unbreakable", true);
        PROTECT_FLUIDS = builder.define("protect_fluids", true);
        WHITELIST_ONLY = builder.define("whitelist_only", false);
        WHITELIST = builder.defineListAllowEmpty("whitelist", List.<String>of(), () -> "minecraft:stone", WorldProtectionConfig::validSelector);
        BLACKLIST = builder.defineListAllowEmpty("blacklist", List.of(
                "minecraft:bedrock", "minecraft:barrier", "minecraft:end_portal_frame",
                "minecraft:spawner", "minecraft:command_block", "minecraft:chain_command_block",
                "minecraft:repeating_command_block", "minecraft:end_portal", "minecraft:end_gateway",
                "minecraft:nether_portal", "minecraft:structure_void"
        ), () -> "minecraft:bedrock", WorldProtectionConfig::validSelector);
        builder.pop();

        builder.push("anti_exploit");
        PROTECT_PENDING_BLOCKS = builder.define("protect_pending_blocks", true);
        builder.pop();
        SPEC = builder.build();
    }

    private WorldProtectionConfig() {
    }

    public static long effectiveDelay(long requestedDelayTicks) {
        if (requestedDelayTicks < 1 || requestedDelayTicks > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Restoration delay must be between 1 and Integer.MAX_VALUE ticks");
        }
        return ALLOW_CUSTOM_DELAY.get() ? requestedDelayTicks : RESTORATION_DELAY_TICKS.get();
    }

    private static boolean validSelector(Object value) {
        if (!(value instanceof String selector)) {
            return false;
        }
        String id = selector.startsWith("#") ? selector.substring(1) : selector;
        return !id.isBlank() && Identifier.tryParse(id) != null;
    }
}

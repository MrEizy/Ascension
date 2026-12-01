package net.zic.ascension.world_protection.protection;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ProtectionRules {
    private static final Direction[] DIRECTIONS = Direction.values();
    private static List<? extends String> previousWhitelist;
    private static List<? extends String> previousBlacklist;
    private static Selectors whitelist;
    private static Selectors blacklist;

    private ProtectionRules() {
    }

    public static boolean allows(ServerLevel level, BlockPos pos, BlockState original,
                                 BlockState current, BlockState expected) {
        if (current.hasBlockEntity() || original.hasBlockEntity() || expected.hasBlockEntity()
                || (!current.isAir() && level.getBlockEntity(pos) != null)) {
            return false;
        }
        refreshSelectors();
        if (blacklist.matches(original) || (current != original && blacklist.matches(current))
                || (expected != current && expected != original && blacklist.matches(expected))) {
            return false;
        }
        if (WorldProtectionConfig.WHITELIST_ONLY.get() && !whitelist.matches(original)) {
            return false;
        }
        if (protectedState(level, pos, original) || (current != original && protectedState(level, pos, current))
                || (expected != original && expected != current && protectedState(level, pos, expected))) {
            return false;
        }
        return !WorldProtectionConfig.PROTECT_INVENTORIES.get() || current.isAir() || !hasInventory(level, pos);
    }

    public static boolean allowsAdministrativeReplacement(ServerLevel level, BlockPos position,
                                                          BlockState original, BlockState current) {
        return !original.hasBlockEntity() && !current.hasBlockEntity()
                && level.getBlockEntity(position) == null
                && current.getDestroySpeed(level, position) >= 0.0F
                && (current.isAir() || !hasInventory(level, position));
    }

    private static boolean protectedState(ServerLevel level, BlockPos pos, BlockState state) {
        return (WorldProtectionConfig.PROTECT_FLUIDS.get() && !state.getFluidState().isEmpty())
                || (WorldProtectionConfig.PROTECT_UNBREAKABLE.get() && state.getDestroySpeed(level, pos) < 0.0F);
    }

    private static boolean hasInventory(ServerLevel level, BlockPos pos) {
        if (level.getCapability(Capabilities.Item.BLOCK, pos, null) != null) {
            return true;
        }
        for (Direction direction : DIRECTIONS) {
            if (level.getCapability(Capabilities.Item.BLOCK, pos, direction) != null) {
                return true;
            }
        }
        return false;
    }

    private static void refreshSelectors() {
        List<? extends String> newWhitelist = WorldProtectionConfig.WHITELIST.get();
        if (previousWhitelist != newWhitelist) {
            whitelist = Selectors.parse(newWhitelist);
            previousWhitelist = newWhitelist;
        }
        List<? extends String> newBlacklist = WorldProtectionConfig.BLACKLIST.get();
        if (previousBlacklist != newBlacklist) {
            blacklist = Selectors.parse(newBlacklist);
            previousBlacklist = newBlacklist;
        }
    }

    private record Selectors(Set<Identifier> ids, Set<TagKey<Block>> tags) {
        static Selectors parse(List<? extends String> values) {
            Set<Identifier> ids = new HashSet<>();
            Set<TagKey<Block>> tags = new HashSet<>();
            for (String value : values) {
                if (value.startsWith("#")) {
                    tags.add(TagKey.create(Registries.BLOCK, Identifier.parse(value.substring(1))));
                } else {
                    ids.add(Identifier.parse(value));
                }
            }
            return new Selectors(Set.copyOf(ids), Set.copyOf(tags));
        }

        boolean matches(BlockState state) {
            if (!ids.isEmpty() && ids.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) {
                return true;
            }
            for (TagKey<Block> tag : tags) {
                if (state.is(tag)) {
                    return true;
                }
            }
            return false;
        }
    }
}

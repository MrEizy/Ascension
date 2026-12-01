package net.zic.ascension.impl.core.skill.castable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.zic.ascension.api.ascension.core.skill.SkillMasteryRank;
import net.zic.ascension.api.ascension.value.HexColorCodec;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record BlockHighlights(Map<SkillMasteryRank, List<Entry>> byRank) {
    public static final BlockHighlights EMPTY = new BlockHighlights(Map.of());

    public static final Codec<BlockHighlights> CODEC = Codec.withAlternative(
            Codec.unboundedMap(SkillMasteryRank.CODEC, Entry.CODEC.listOf()).xmap(BlockHighlights::new, BlockHighlights::byRank),
            Entry.CODEC.listOf().xmap(list -> new BlockHighlights(Map.of(SkillMasteryRank.INITIATE, list)),
                    h -> h.byRank().getOrDefault(SkillMasteryRank.INITIATE, List.of())));

    public BlockHighlights {
        byRank = byRank == null ? Map.of() : Map.copyOf(byRank);
    }

    public boolean isEmpty() {
        return byRank.values().stream().allMatch(List::isEmpty);
    }

    /** A block (or block tag) and its outline colour (RGB). */
    public record Entry(Identifier id, boolean tag, int color) {
        private static final Codec<Entry> STRING_CODEC = Codec.STRING.comapFlatMap(Entry::parse, Entry::format);
        private record Raw(Optional<Identifier> block, Optional<Identifier> tag, int color) {
        }

        private static final Codec<Entry> OBJECT_CODEC = RecordCodecBuilder.<Raw>create(i -> i.group(
                Identifier.CODEC.optionalFieldOf("block").forGetter(Raw::block),
                Identifier.CODEC.optionalFieldOf("tag").forGetter(Raw::tag),
                HexColorCodec.CODEC.optionalFieldOf("color", 0xFFFFFF).forGetter(Raw::color)
        ).apply(i, Raw::new)).flatXmap(
                raw -> raw.block().isPresent() ? DataResult.success(new Entry(raw.block().get(), false, raw.color()))
                        : raw.tag().isPresent() ? DataResult.success(new Entry(raw.tag().get(), true, raw.color()))
                          : DataResult.<Entry>error(() -> "block_list entry needs \"block\" or \"tag\""),
                e -> DataResult.success(new Raw(e.tag() ? Optional.empty() : Optional.of(e.id()),
                        e.tag() ? Optional.of(e.id()) : Optional.empty(), e.color())));

        public static final Codec<Entry> CODEC = Codec.withAlternative(STRING_CODEC, OBJECT_CODEC);

        private static DataResult<Entry> parse(String text) {
            String[] parts = text.split(",", 2);
            String name = parts[0].trim();
            boolean tag = name.startsWith("#");
            Identifier id = Identifier.tryParse(tag ? name.substring(1) : name);
            if (id == null) return DataResult.error(() -> "Invalid block id in block_list: " + text);
            int color = 0xFFFFFF;
            if (parts.length > 1) {
                String hex = parts[1].trim();
                if (hex.startsWith("#")) hex = hex.substring(1);
                try {
                    color = Integer.parseInt(hex, 16) & 0xFFFFFF;
                } catch (NumberFormatException e) {
                    return DataResult.error(() -> "Invalid colour in block_list: " + text);
                }
            }
            return DataResult.success(new Entry(id, tag, color));
        }

        private String format() {
            return (tag ? "#" : "") + id + ", #" + String.format("%06X", color & 0xFFFFFF);
        }
    }

    /** Every entry whose rank the given effective progression has reached (Initiate always), lowest rank first. */
    public List<Entry> unlocked(double progression) {
        List<Entry> out = new ArrayList<>();
        for (SkillMasteryRank rank : SkillMasteryRank.values()) {
            if (rank == SkillMasteryRank.INITIATE || progression >= rank.progression()) {
                out.addAll(byRank.getOrDefault(rank, List.of()));
            }
        }
        return out;
    }

    public Matcher matcher(double progression) {
        return new Matcher(unlocked(progression));
    }

    /** Fast block-state to colour lookup for one cast. Direct block entries win over tags; earlier entries win over later ones. */
    public static final class Matcher {
        private final Map<Block, Integer> blocks = new HashMap<>();
        private final List<TagKey<Block>> tags = new ArrayList<>();
        private final List<Integer> tagColors = new ArrayList<>();

        private Matcher(List<Entry> entries) {
            for (Entry e : entries) {
                if (e.tag()) {
                    tags.add(TagKey.create(Registries.BLOCK, e.id()));
                    tagColors.add(e.color());
                } else if (BuiltInRegistries.BLOCK.containsKey(e.id())) {
                    blocks.putIfAbsent(BuiltInRegistries.BLOCK.getValue(e.id()), e.color());
                }
            }
        }

        public boolean isEmpty() {
            return blocks.isEmpty() && tags.isEmpty();
        }

        /** RGB colour, or -1 if the state is not highlighted. */
        public int colorOf(BlockState state) {
            Integer direct = blocks.get(state.getBlock());
            if (direct != null) return direct;
            for (int i = 0; i < tags.size(); i++) {
                if (state.is(tags.get(i))) return tagColors.get(i);
            }
            return -1;
        }

        public boolean matches(BlockState state) {
            return colorOf(state) >= 0;
        }
    }
}
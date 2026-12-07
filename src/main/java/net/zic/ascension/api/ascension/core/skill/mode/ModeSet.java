package net.zic.ascension.api.ascension.core.skill.mode;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;
import org.jspecify.annotations.NullMarked;

import java.util.List;

/**
 * A set of modes loaded from {@code data/<namespace>/ascension/skill_system/cultivation_modes/}. The set
 * {@code ascension:default} is what every cultivation manual gets unless it sets {@code use_default_modes} to false.
 * Read by ManualModeService.
 *
 * @param modes the modes, in wheel order
 */
@NullMarked
public record ModeSet(List<ModeEntry> modes) {
    public static final Codec<ModeSet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.compactListCodec(ModeEntry.CODEC).fieldOf("modes").forGetter(ModeSet::modes)
    ).apply(instance, ModeSet::new));
}
